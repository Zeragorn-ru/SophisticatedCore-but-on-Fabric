package net.p3pp3rf1y.sophisticatedcore.network;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemResourceHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public record TransferItemsPayload(boolean transferToInventory, boolean filterByContents) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<TransferItemsPayload> TYPE = new CustomPacketPayload.Type<>(SophisticatedCore.getIdentifier("transfer_items"));
	public static final StreamCodec<ByteBuf, TransferItemsPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL,
			TransferItemsPayload::transferToInventory, ByteBufCodecs.BOOL, TransferItemsPayload::filterByContents, TransferItemsPayload::new);

	public static void handlePayload(TransferItemsPayload payload, ServerPlayNetworking.Context context) {
		Player player = context.player();

		if (!(player.containerMenu instanceof StorageContainerMenuBase<?> storageMenu)) {
			return;
		}
		IStorageWrapper storageWrapper = storageMenu.getStorageWrapper();
		if (payload.transferToInventory) {
			if (payload.filterByContents) {
				mergeToPlayersInventoryFiltered(player, storageWrapper);
			} else {
				mergeToPlayersInventory(storageWrapper, player);
			}
		} else {
			try (Transaction tx = Transaction.openOuter()) {
				FilteredStorageItemHandler filteredStorage = new FilteredStorageItemHandler(storageWrapper, payload.filterByContents);
				InventoryHelper.iteratePlayerInventory(player, (slot, stack) -> {
					if (slot < 9 || stack.isEmpty()) {
						return;
					}
					long moved = filteredStorage.insert(ItemVariant.of(stack), stack.getCount(), tx);
					if (moved > 0) {
						player.getInventory().setItem(slot, stack.getCount() == moved ? ItemStack.EMPTY : stack.copyWithCount((int) (stack.getCount() - moved)));
					}
				});
				tx.commit();
			}
		}
	}

	private static void mergeToPlayersInventory(IStorageWrapper storageWrapper, Player player) {
		InventoryHelper.iterate(storageWrapper.getInventoryHandler(), (slot, stack) -> {
			if (stack.isEmpty() || !storageWrapper.getInventoryHandler().isSlotAccessible(slot)) {
				return;
			}

			int moved = InventoryHelper.mergeIntoPlayerInventory(player, stack, 9);
			if (moved > 0) {
				storageWrapper.getInventoryHandler().setStackInSlot(slot,
						stack.getCount() == moved ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved));
			}
		}, () -> false, false);
	}

	private static void mergeToPlayersInventoryFiltered(Player player, IStorageWrapper storageWrapper) {
		Set<ItemStackKey> uniqueStacks = new HashSet<>();
		// TODO(port): NeoForge PlayerInventoryWrapper.getMainSlots() was slots 0-35; using the raw inventory loop until a Fabric main-slots view is wired up
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				uniqueStacks.add(ItemStackKey.of(stack));
			}
		}
		InventoryHelper.iterate(storageWrapper.getInventoryHandler(), (slot, stack) -> {
			if (stack.isEmpty() || !storageWrapper.getInventoryHandler().isSlotAccessible(slot) || !uniqueStacks.contains(ItemStackKey.of(stack))) {
				return;
			}
			int moved = InventoryHelper.mergeIntoPlayerInventory(player, stack, 0);
			if (moved > 0) {
				storageWrapper.getInventoryHandler().setStackInSlot(slot,
						stack.getCount() == moved ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved));
			}
		}, () -> false, false);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private static class FilteredStorageItemHandler implements Storage<ItemVariant> {
		protected final boolean matchContents;
		private final Set<ItemStackKey> uniqueStacks;
		private final IStorageWrapper storageWrapper;

		public FilteredStorageItemHandler(IStorageWrapper storageWrapper, boolean matchContents) {
			this.storageWrapper = storageWrapper;
			this.matchContents = matchContents;
			uniqueStacks = getUniqueStacks(storageWrapper.getInventoryHandler());
		}

		protected Set<ItemStackKey> getUniqueStacks(ITrackedContentsItemResourceHandler itemHandler) {
			return itemHandler.getTrackedStacks();
		}

		protected boolean matchesFilter(ItemVariant resource) {
			return uniqueStacks.contains(ItemStackKey.of(resource)) || storageWrapper.getSettingsHandler().getTypeCategory(MemorySettingsCategory.class)
					.matchesFilter(resource.getItem(), resource.getComponents());
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			if (!matchContents || matchesFilter(resource)) {
				return storageWrapper.getInventoryHandler().insert(resource, maxAmount, transaction);
			} else {
				return 0;
			}
		}

		@Override
		public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return storageWrapper.getInventoryHandler().extract(resource, maxAmount, transaction);
		}

		@Override
		public Iterator<StorageView<ItemVariant>> iterator() {
			return storageWrapper.getInventoryHandler().iterator();
		}
	}
}

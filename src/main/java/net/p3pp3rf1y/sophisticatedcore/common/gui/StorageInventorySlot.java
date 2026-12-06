package net.p3pp3rf1y.sophisticatedcore.common.gui;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.p3pp3rf1y.sophisticatedcore.api.ISlotChangeResponseUpgrade;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

public class StorageInventorySlot extends SlotSuppliedHandler {
	private final IStorageWrapper storageWrapper;
	private final int slotIndex;
	private final Player player;

	public StorageInventorySlot(IStorageWrapper storageWrapper, int slotIndex, Player player) {
		super(storageWrapper::getInventoryHandler, slotIndex, 0, 0);
		this.storageWrapper = storageWrapper;
		this.slotIndex = slotIndex;
		this.player = player;
	}

	@Override
	public void set(ItemStack stack) {
		super.set(stack);
		if (!player.level().isClientSide()) {
			processSlotChangeResponse(slotIndex, storageWrapper.getInventoryHandler(), storageWrapper);
		}
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		boolean result = storageWrapper.getInventoryHandler().isItemValid(slotIndex, stack, player);
		net.p3pp3rf1y.sophisticatedcore.util.DebugLog.log("slot", () -> (player.level().isClientSide() ? "CLIENT" : "SERVER") + " mayPlace storage slot " + slotIndex + " "
				+ stack + " -> " + result);
		return result;
	}

	@Override
	public boolean mayPickup(Player player) {
		boolean result = storageWrapper.getInventoryHandler().isSlotAccessible(slotIndex);
		net.p3pp3rf1y.sophisticatedcore.util.DebugLog.log("slot", () -> (player.level().isClientSide() ? "CLIENT" : "SERVER") + " mayPickup storage slot " + slotIndex + " "
				+ getItem() + " -> " + result);
		return result;
	}

	private static void processSlotChangeResponse(int slot, InventoryHandler handler, IStorageWrapper storageWrapper) {
		storageWrapper.getUpgradeHandler().getWrappersThatImplementFromMainStorage(ISlotChangeResponseUpgrade.class)
				.forEach(u -> u.onSlotChange(handler, slot));
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return storageWrapper.getInventoryHandler().getCapacityAsInt(slotIndex, ItemVariant.of(stack));
	}

	@Override
	public ItemStack safeInsert(ItemStack stack, int maxCount) {
		if (!stack.isEmpty() && mayPlace(stack)) {
			ItemStack itemstack = getItem();
			int i = Math.min(Math.min(maxCount, stack.getCount()), getMaxStackSize(stack) - itemstack.getCount());
			if (itemstack.isEmpty()) {
				set(stack.split(i));
			} else if (ItemStack.isSameItemSameComponents(itemstack, stack)) {
				stack.shrink(i);
				ItemStack copy = itemstack.copy();
				copy.grow(i);
				set(copy);
			}

			return stack;
		} else {
			return stack;
		}
	}
}

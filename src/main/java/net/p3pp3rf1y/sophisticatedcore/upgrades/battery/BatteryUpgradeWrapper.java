package net.p3pp3rf1y.sophisticatedcore.upgrades.battery;

import net.p3pp3rf1y.sophisticatedcore.upgrades.IStackableUpgradeWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import team.reborn.energy.api.EnergyStorage;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IRenderedBatteryUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IStackableContentsUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStacksResourceHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public class BatteryUpgradeWrapper extends UpgradeWrapperBase<BatteryUpgradeWrapper, BatteryUpgradeItem>
		implements
			IRenderedBatteryUpgrade,
			EnergyStorage,
			ITickableUpgrade,
			IStackableContentsUpgrade,
			IStackableUpgradeWrapper {
	private int stackCount = 1;

	@Override
	public void setStackCount(int count) {
		stackCount = Math.max(1, count);
	}

	@Override
	public int getStackCount() {
		return stackCount;
	}

	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;
	private Consumer<RenderData.BatteryRenderData> updateBatteryRenderDataCallback;
	private final BatteryComponentItemHandler inventory;
	private int energyStored;
	private final EnergyJournal energyJournal;

	protected BatteryUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		energyJournal = new EnergyJournal();
		if (upgrade.has(DataComponents.CONTAINER)) {
			upgrade.set(ModCoreDataComponents.LENIENT_CONTAINER.get(), upgrade.get(DataComponents.CONTAINER));
		}
		upgrade.remove(DataComponents.CONTAINER);
		inventory = new BatteryComponentItemHandler(upgrade);
		energyStored = getEnergyStored(upgrade);
		energyJournal.serializedEnergy = energyStored;
	}

	public static int getEnergyStored(ItemStack upgrade) {
		return upgrade.getOrDefault(ModCoreDataComponents.ENERGY_STORED.get(), 0);
	}

	@Override
	public long insert(long maxAmount, TransactionContext tx) {
		return innerReceiveEnergy(maxAmount, tx);
	}

	private long innerReceiveEnergy(long maxReceive, TransactionContext tx) {
		long ret = Math.min(getCapacityAsLong() - energyStored, Math.min(getMaxInOut(), maxReceive));
		if (ret <= 0) {
			return 0;
		}
		energyJournal.updateSnapshots(tx);
		energyStored += (int) ret;
		forceUpdateBatteryRenderData();
		return ret;
	}

	private void serializeEnergyStored() {
		upgrade.set(ModCoreDataComponents.ENERGY_STORED.get(), energyStored);
		save();
		forceUpdateBatteryRenderData();
	}

	@Override
	public long extract(long maxAmount, TransactionContext tx) {
		return innerExtractEnergy(maxAmount, tx);
	}

	private long innerExtractEnergy(long maxExtract, TransactionContext tx) {
		long ret = Math.min(energyStored, Math.min(getMaxInOut(), maxExtract));
		if (ret <= 0) {
			return 0;
		}
		energyJournal.updateSnapshots(tx);
		energyStored -= (int) ret;
		forceUpdateBatteryRenderData();
		return ret;
	}

	@Override
	public long getAmount() {
		return energyStored;
	}

	@Override
	public long getCapacity() {
		return getCapacityAsLong();
	}

	public long getAmountAsLong() {
		return energyStored;
	}

	public int getAmountAsInt() {
		return energyStored;
	}

	public long getCapacityAsLong() {
		return (long) upgradeItem.getMaxEnergyStored(storageWrapper) * stackCount;
	}

	public int getCapacityAsInt() {
		return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong());
	}

	private int getMaxInOut() {
		double stackMultiplier = upgradeItem.getAdjustedStackMultiplier(storageWrapper);
		int baseInOut = upgradeItem.getBatteryUpgradeConfig().maxInputOutput.get() * storageWrapper.getNumberOfSlotRows();
		double total = baseInOut * stackMultiplier * stackCount;
		return total > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
	}

	@Override
	public void setBatteryRenderDataUpdateCallback(Consumer<RenderData.BatteryRenderData> updateBatteryRenderDataCallback) {
		this.updateBatteryRenderDataCallback = updateBatteryRenderDataCallback;
	}

	@Override
	public void forceUpdateBatteryRenderData() {
		RenderData.BatteryRenderData batteryRenderData = new RenderData.BatteryRenderData(Mth.clamp((float) energyStored / getCapacityAsLong(), 0, 1));
		if (updateBatteryRenderDataCallback != null) {
			updateBatteryRenderDataCallback.accept(batteryRenderData);
		}
	}

	@Override
	public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
		if (energyStored < getCapacityAsLong()) {
			ItemStack energyContainer = inventory.getStackInSlot(INPUT_SLOT);
			if (!energyContainer.isEmpty()) {
				EnergyStorage energyStorage = EnergyStorage.ITEM.find(energyContainer, ContainerItemContext.ofSingleSlot(inventory.getSlot(INPUT_SLOT)));
				if (energyStorage != null) {
					receiveFromStorage(energyStorage);
				}
			}
		}

		if (energyStored > 0) {
			ItemStack energyContainer = inventory.getStackInSlot(OUTPUT_SLOT);
			if (!energyContainer.isEmpty()) {
				EnergyStorage energyStorage = EnergyStorage.ITEM.find(energyContainer, ContainerItemContext.ofSingleSlot(inventory.getSlot(OUTPUT_SLOT)));
				if (energyStorage != null) {
					extractToStorage(energyStorage);
				}
			}
		}
	}

	private void extractToStorage(EnergyStorage energyStorage) {
		try (Transaction tx = Transaction.openOuter()) {
			long maxToInsert = Math.min(energyStored, getMaxInOut());
			long inserted = energyStorage.insert(maxToInsert, tx);
			if (inserted > 0 && extract(inserted, tx) == inserted) {
				tx.commit();
			}
		}
	}

	private void receiveFromStorage(EnergyStorage energyStorage) {
		try (Transaction tx = Transaction.openOuter()) {
			long toReceive = Math.min(getCapacityAsLong() - energyStored, getMaxInOut());
			long received = energyStorage.extract(toReceive, tx);
			if (received > 0 && innerReceiveEnergy(received, tx) == received) {
				tx.commit();
			}
		}
	}

	public SlottedStorage<ItemVariant> getInventory() {
		return inventory;
	}

	@Override
	public int getMinimumMultiplierRequired() {
		return (int) Math.ceil((float) energyStored / upgradeItem.getMaxEnergyBase(storageWrapper));
	}

	@Override
	public boolean canBeDisabled() {
		return false;
	}

	// TODO(port): was ItemAccessItemHandler over the upgrade's LENIENT_CONTAINER component; ported as a plain
	// ItemStacksResourceHandler that is loaded from and saved to that component.
	private class BatteryComponentItemHandler extends ItemStacksResourceHandler {
		private final ItemStack upgrade;

		public BatteryComponentItemHandler(ItemStack upgrade) {
			super(2);
			this.upgrade = upgrade;
			ItemContainerContents contents = upgrade.getOrDefault(ModCoreDataComponents.LENIENT_CONTAINER.get(), ItemContainerContents.EMPTY);
			contents.copyInto(stacks);
		}

		@Override
		protected void onContentsChanged(int slot, ItemStack previousContents) {
			super.onContentsChanged(slot, previousContents);
			upgrade.set(ModCoreDataComponents.LENIENT_CONTAINER.get(), ItemContainerContents.fromItems(stacks));
			save();
		}

		@Override
		public boolean isValid(int slot, ItemVariant resource) {
			return !resource.isBlank() && EnergyStorage.ITEM.find(resource.toStack(), ContainerItemContext.withConstant(resource.toStack())) != null;
		}

		@Override
		protected int getCapacity(int index, ItemVariant resource) {
			return 1;
		}
	}

	private class EnergyJournal extends SnapshotParticipant<Integer> {
		private int serializedEnergy;

		@Override
		protected Integer createSnapshot() {
			return BatteryUpgradeWrapper.this.energyStored;
		}

		@Override
		protected void readSnapshot(Integer snapshot) {
			BatteryUpgradeWrapper.this.energyStored = snapshot;
			BatteryUpgradeWrapper.this.forceUpdateBatteryRenderData();
		}

		@Override
		protected void onFinalCommit() {
			// Persist only once the outermost transaction committed and the amount really differs from the stored one.
			if (BatteryUpgradeWrapper.this.energyStored != serializedEnergy) {
				serializedEnergy = BatteryUpgradeWrapper.this.energyStored;
				BatteryUpgradeWrapper.this.serializeEnergyStored();
			}
		}
	}
}

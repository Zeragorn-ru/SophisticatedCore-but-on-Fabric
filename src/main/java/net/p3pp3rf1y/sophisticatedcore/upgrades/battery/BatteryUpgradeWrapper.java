package net.p3pp3rf1y.sophisticatedcore.upgrades.battery;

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
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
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
			ITickableUpgrade,
			IStackableContentsUpgrade {
	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;
	private Consumer<RenderData.BatteryRenderData> updateBatteryRenderDataCallback;
	private final BatteryComponentItemHandler inventory;
	private int energyStored;
	private final EnergyJournal energyJournal; // TODO(port): energy - was EnergyHandler, kept as Fabric snapshot participant

	protected BatteryUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		energyJournal = new EnergyJournal();
		if (upgrade.has(DataComponents.CONTAINER)) {
			upgrade.set(ModCoreDataComponents.LENIENT_CONTAINER.get(), upgrade.get(DataComponents.CONTAINER));
		}
		upgrade.remove(DataComponents.CONTAINER);
		inventory = new BatteryComponentItemHandler(upgrade);
		energyStored = getEnergyStored(upgrade);
	}

	public static int getEnergyStored(ItemStack upgrade) {
		return upgrade.getOrDefault(ModCoreDataComponents.ENERGY_STORED.get(), 0);
	}

	public int insert(int amount, TransactionContext tx) {
		return innerReceiveEnergy(amount, tx);
	}

	private int innerReceiveEnergy(int maxReceive, TransactionContext tx) {
		int ret = (int) Math.min(getCapacityAsLong() - energyStored, Math.min(getMaxInOut(), maxReceive));
		energyJournal.updateSnapshots(tx);
		energyStored += ret;
		return ret;
	}

	private void serializeEnergyStored() {
		upgrade.set(ModCoreDataComponents.ENERGY_STORED.get(), energyStored);
		save();
		forceUpdateBatteryRenderData();
	}

	public int extract(int amount, TransactionContext tx) {
		return innerExtractEnergy(amount, tx);
	}

	private int innerExtractEnergy(int maxExtract, TransactionContext tx) {
		int ret = Math.min(energyStored, Math.min(getMaxInOut(), maxExtract));
		energyJournal.updateSnapshots(tx);
		energyStored -= ret;
		return ret;
	}

	public long getAmountAsLong() {
		return energyStored;
	}

	public int getAmountAsInt() {
		return energyStored;
	}

	public long getCapacityAsLong() {
		return upgradeItem.getMaxEnergyStored(storageWrapper);
	}

	public int getCapacityAsInt() {
		return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong());
	}

	private int getMaxInOut() {
		double stackMultiplier = upgradeItem.getAdjustedStackMultiplier(storageWrapper);
		int baseInOut = upgradeItem.getBatteryUpgradeConfig().maxInputOutput.get() * storageWrapper.getNumberOfSlotRows();
		return stackMultiplier > (double) Integer.MAX_VALUE / baseInOut ? Integer.MAX_VALUE : (int) (baseInOut * stackMultiplier);
	}

	@Override
	public void setBatteryRenderDataUpdateCallback(Consumer<RenderData.BatteryRenderData> updateBatteryRenderDataCallback) {
		this.updateBatteryRenderDataCallback = updateBatteryRenderDataCallback;
	}

	@Override
	public void forceUpdateBatteryRenderData() {
		RenderData.BatteryRenderData batteryRenderData = new RenderData.BatteryRenderData(Mth.clamp((float) energyStored / getCapacityAsLong(), 0, 1));
		updateBatteryRenderDataCallback.accept(batteryRenderData);
	}

	@Override
	public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
		// TODO(port): energy - moving FE between the battery and item energy containers needs Fabric energy
		// capabilities (team.reborn.energy is not available); transfers are disabled until then.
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
			// TODO(port): energy - only energy items are valid here once item energy capabilities exist
			return false;
		}

		@Override
		protected int getCapacity(int index, ItemVariant resource) {
			return 1;
		}
	}

	private class EnergyJournal extends SnapshotParticipant<Integer> {
		@Override
		protected Integer createSnapshot() {
			return BatteryUpgradeWrapper.this.energyStored;
		}

		@Override
		protected void readSnapshot(Integer snapshot) {
			BatteryUpgradeWrapper.this.energyStored = snapshot;
		}

		@Override
		protected void releaseSnapshot(Integer originalState) {
			// Called once the transaction closes; only persist when the committed amount differs from the snapshot.
			if (BatteryUpgradeWrapper.this.energyStored != originalState) {
				BatteryUpgradeWrapper.this.serializeEnergyStored();
			}
		}
	}
}

package net.p3pp3rf1y.sophisticatedcore.upgrades.battery;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import team.reborn.energy.api.EnergyStorage;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.client.gui.INameableEmptySlot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.TranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SlotSuppliedHandler;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeWrapper;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

public class BatteryUpgradeContainer extends UpgradeContainerBase<BatteryUpgradeWrapper, BatteryUpgradeContainer> {
	public static final Identifier EMPTY_BATTERY_INPUT_SLOT_BACKGROUND = SophisticatedCore.getIdentifier("container/slot/battery_input");
	public static final Identifier EMPTY_BATTERY_OUTPUT_SLOT_BACKGROUND = SophisticatedCore.getIdentifier("container/slot/battery_output");

	public BatteryUpgradeContainer(Player player, int upgradeContainerId, BatteryUpgradeWrapper upgradeWrapper,
			UpgradeContainerType<BatteryUpgradeWrapper, BatteryUpgradeContainer> type) {
		super(player, upgradeContainerId, upgradeWrapper, type);
		slots.add(new BatteryIOSlot(supplyFromWrapper(BatteryUpgradeWrapper::getInventory), TankUpgradeWrapper.INPUT_SLOT, -100, -100,
				TranslationHelper.INSTANCE.translUpgradeSlotTooltip("battery_input")) {
			@Override
			public int getMaxStackSize(ItemStack stack) {
				return 1;
			}

			@Override
			public @Nullable Identifier getNoItemIcon() {
				return EMPTY_BATTERY_INPUT_SLOT_BACKGROUND;
			}
		});
		slots.add(new BatteryIOSlot(supplyFromWrapper(BatteryUpgradeWrapper::getInventory), TankUpgradeWrapper.OUTPUT_SLOT, -100, -100,
				TranslationHelper.INSTANCE.translUpgradeSlotTooltip("battery_output")) {
			@Override
			public int getMaxStackSize(ItemStack stack) {
				return 1;
			}

			@Override
			public @Nullable Identifier getNoItemIcon() {
				return EMPTY_BATTERY_OUTPUT_SLOT_BACKGROUND;
			}
		});
	}

	@Override
	public void handlePacket(CompoundTag data) {
		// noop
	}

	public int getEnergyStored() {
		return upgradeWrapper.getAmountAsInt();
	}

	public int getMaxEnergyStored() {
		return upgradeWrapper.getCapacityAsInt();
	}

	private static class BatteryIOSlot extends SlotSuppliedHandler implements INameableEmptySlot {
		private final Component emptyTooltip;
		private final int slot;

		public BatteryIOSlot(Supplier<SlottedStorage<ItemVariant>> itemHandlerSupplier, int slot, int xPosition, int yPosition, Component emptyTooltip) {
			super(itemHandlerSupplier, slot, xPosition, yPosition);
			this.emptyTooltip = emptyTooltip;
			this.slot = slot;
		}

		@Override
		public boolean hasEmptyTooltip() {
			return true;
		}

		@Override
		public Component getEmptyTooltip() {
			return emptyTooltip;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return super.mayPlace(stack) && isValidEnergyItem(stack, slot == BatteryUpgradeWrapper.OUTPUT_SLOT);
		}

		private boolean isValidEnergyItem(ItemStack stack, boolean isOutput) {
			EnergyStorage energyStorage = EnergyStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
			if (energyStorage == null) {
				return false;
			}

			if (isOutput) {
				return canReceive(energyStorage);
			}
			return canExtract(energyStorage) && energyStorage.getAmount() > 0;
		}

		private boolean canReceive(EnergyStorage energyStorage) {
			try (Transaction tx = Transaction.openOuter()) {
				return energyStorage.insert(1, tx) > 0;
			}
		}

		private boolean canExtract(EnergyStorage energyStorage) {
			try (Transaction tx = Transaction.openOuter()) {
				return energyStorage.extract(1, tx) > 0;
			}
		}
	}
}

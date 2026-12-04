package net.p3pp3rf1y.sophisticatedcore.upgrades.pump;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.p3pp3rf1y.sophisticatedcore.common.gui.IServerUpdater;
import net.p3pp3rf1y.sophisticatedcore.util.NBTHelper;

import java.util.Iterator;
import java.util.function.Supplier;

public class FluidFilterContainer {
	private final Player player;
	private final IServerUpdater serverUpdater;
	private final Supplier<FluidFilterLogic> fluidFilterLogic;
	private static final String DATA_FLUID = "setFluid";

	public FluidFilterContainer(Player player, IServerUpdater serverUpdater, Supplier<FluidFilterLogic> fluidFilterLogic) {
		this.player = player;
		this.serverUpdater = serverUpdater;
		this.fluidFilterLogic = fluidFilterLogic;
	}

	public ResourceAmount<FluidVariant> getFluid(int index) {
		return fluidFilterLogic.get().getFluid(index);
	}

	public void setFluid(int index, ResourceAmount<FluidVariant> fluid) {
		fluidFilterLogic.get().setFluid(index, fluid);
		serverUpdater.sendDataToServer(() -> serializeSetFluidData(index, fluid));
	}

	private CompoundTag serializeSetFluidData(int index, ResourceAmount<FluidVariant> fluid) {
		CompoundTag ret = new CompoundTag();
		CompoundTag fluidNbt = new CompoundTag();
		fluidNbt.putInt("index", index);
		fluidNbt.put("fluid", NBTHelper.serializeFluidToTag(fluid).orElse(new CompoundTag()));
		ret.put(DATA_FLUID, fluidNbt);
		return ret;
	}

	public boolean handlePacket(CompoundTag data) {
		if (data.contains(DATA_FLUID)) {
			data.getCompound(DATA_FLUID).ifPresent(fluidData -> {
				ResourceAmount<FluidVariant> fluid = NBTHelper.deserializeFluidFromTag(fluidData.getCompoundOrEmpty("fluid"))
						.orElse(new ResourceAmount<>(FluidVariant.blank(), 0));
				setFluid(fluidData.getIntOr("index", 0), fluid);
			});
			return true;
		}
		return false;
	}

	public int getNumberOfFluidFilters() {
		return fluidFilterLogic.get().getNumberOfFluidFilters();
	}

	public boolean slotClick(int index) {
		ItemStack carried = player.containerMenu.getCarried();
		if (carried.isEmpty()) {
			setFluid(index, new ResourceAmount<>(FluidVariant.blank(), 0));
			return true;
		}

		FluidVariant containedFluid = getContainedFluid(carried);
		if (containedFluid.isBlank()) {
			return false;
		}

		setFluid(index, new ResourceAmount<>(containedFluid, FluidConstants.BUCKET));
		return true;
	}

	public static FluidVariant getContainedFluid(ItemStack stack) {
		if (stack.isEmpty()) {
			return FluidVariant.blank();
		}

		Storage<FluidVariant> itemFluidHandler = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
		if (itemFluidHandler == null) {
			return FluidVariant.blank();
		}
		Iterator<StorageView<FluidVariant>> tanks = itemFluidHandler.iterator();
		return tanks.hasNext() ? tanks.next().getResource() : FluidVariant.blank();
	}
}

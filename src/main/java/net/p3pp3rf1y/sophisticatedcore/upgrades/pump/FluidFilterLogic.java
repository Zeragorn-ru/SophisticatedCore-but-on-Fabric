package net.p3pp3rf1y.sophisticatedcore.upgrades.pump;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class FluidFilterLogic {
	private final List<ResourceAmount<FluidVariant>> fluidFilters;
	private final ItemStack upgrade;
	private final Consumer<ItemStack> saveHandler;
	private final boolean noFilterMatchesEverything;
	private boolean noFilter = true;

	public FluidFilterLogic(int filterSlots, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
		this(filterSlots, upgrade, saveHandler, true);
	}

	public FluidFilterLogic(int filterSlots, ItemStack upgrade, Consumer<ItemStack> saveHandler, boolean noFilterMatchesEverything) {
		fluidFilters = NonNullList.withSize(filterSlots, new ResourceAmount<>(FluidVariant.blank(), 0));
		this.upgrade = upgrade;
		this.saveHandler = saveHandler;
		this.noFilterMatchesEverything = noFilterMatchesEverything;
		deserializeFluidFilters();
		updateNoFilter();
	}

	private void deserializeFluidFilters() {
		List<ResourceAmount<FluidVariant>> deserializedFilters = upgrade.getOrDefault(ModCoreDataComponents.FLUID_FILTERS.get(), Collections.emptyList());
		for (int i = 0; i < deserializedFilters.size() && i < fluidFilters.size(); i++) {
			fluidFilters.set(i, deserializedFilters.get(i));
		}
	}

	private void updateNoFilter() {
		noFilter = true;
		for (ResourceAmount<FluidVariant> fluidFilter : fluidFilters) {
			if (!fluidFilter.resource().isBlank()) {
				noFilter = false;
				return;
			}
		}
	}

	public boolean fluidMatches(FluidVariant resource) {
		return noFilter ? noFilterMatchesEverything : matchesFluidFilter(resource);
	}

	private boolean matchesFluidFilter(FluidVariant resource) {
		for (ResourceAmount<FluidVariant> fluidFilter : fluidFilters) {
			if (resource.equals(fluidFilter.resource())) {
				return true;
			}
		}
		return false;
	}

	public boolean fluidMatches(ResourceAmount<FluidVariant> fluid) {
		return fluidMatches(fluid.resource());
	}

	private void save() {
		saveHandler.accept(upgrade);
	}

	public void setFluid(int index, ResourceAmount<FluidVariant> fluid) {
		fluidFilters.set(index, fluid);
		serializeFluidFilters();
		updateNoFilter();
		save();
	}

	public ResourceAmount<FluidVariant> getFluid(int index) {
		return fluidFilters.get(index);
	}

	public int getNumberOfFluidFilters() {
		return fluidFilters.size();
	}

	private void serializeFluidFilters() {
		upgrade.set(ModCoreDataComponents.FLUID_FILTERS.get(), List.copyOf(fluidFilters));
	}
}

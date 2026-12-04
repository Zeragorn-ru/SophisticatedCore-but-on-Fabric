package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;

public interface IOverflowResponseUpgrade {

	FilterLogic getFilterLogic();

	boolean worksInGui();

	ItemStack onSlotOverflow(ItemStack stack);

	int onSlotOverflow(ItemVariant resource, int amount);

	int onStorageOverflow(ItemVariant resource, int amount);

	boolean stackMatchesFilter(ItemStack stack);

	boolean matchesFilter(ItemVariant resource);

	default boolean hasSlotOverflowMatch(InventoryHandler inventoryHandler, ItemStack stack) {
		return inventoryHandler.getSlotTracker().getFullStacks().contains(ItemStackKey.of(stack));
	}

	default boolean hasSlotOverflowMatch(InventoryHandler inventoryHandler, ItemVariant resource) {
		return inventoryHandler.getSlotTracker().getFullStacks().contains(ItemStackKey.of(resource));
	}
}

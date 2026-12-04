package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

public interface IExtractResponseUpgrade {
	void onAfterExtract(InventoryHandler inventoryHandler, int slot, ItemVariant originalResource);
}

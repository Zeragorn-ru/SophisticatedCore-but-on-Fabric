package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

public interface IInsertResponseUpgrade {
	default int onBeforeInsert(InventoryHandler inventoryHandler, ItemVariant resource, int amount) {
		return 0;
	}

	default int onBeforeInsert(InventoryHandler inventoryHandler, int slot, ItemVariant resource, int amount) {
		return 0;
	}

	default void onAfterInsert(InventoryHandler inventoryHandler, int slot, TransactionContext tx) {
		// noop by default
	}
}

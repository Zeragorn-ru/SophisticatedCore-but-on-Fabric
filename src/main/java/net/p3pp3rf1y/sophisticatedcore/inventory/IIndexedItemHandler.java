package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/**
 * Index-based view over a slotted item storage. This is the slot model used by menus and slots:
 * the equivalent of NeoForge's ResourceHandler + IndexModifier on top of Fabric's {@link SlottedStorage}.
 */
public interface IIndexedItemHandler extends SlottedStorage<ItemVariant> {
	default int size() {
		return getSlotCount();
	}

	ItemVariant getResource(int index);

	long getAmountAsLong(int index);

	default int getAmountAsInt(int index) {
		return (int) getAmountAsLong(index);
	}

	long getCapacityAsLong(int index, ItemVariant resource);

	default int getCapacityAsInt(int index, ItemVariant resource) {
		return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong(index, resource));
	}

	boolean isValid(int index, ItemVariant resource);

	long insert(int index, ItemVariant resource, long amount, TransactionContext transaction);

	long extract(int index, ItemVariant resource, long amount, TransactionContext transaction);

	void set(int index, ItemVariant resource, int amount);
}

package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.Set;
import java.util.function.Consumer;

public interface ITrackedContentsItemResourceHandler extends SlottedStorage<ItemVariant>, ISlotStackAccessor, IInsertBlockOverride {

	/**
	 * Slot-level API kept from the NeoForge {@code ResourceHandler} shape so existing call sites stay the same.
	 */
	default int size() {
		return getSlotCount();
	}

	ItemVariant getResource(int index);

	long getAmountAsLong(int index);

	default int getAmountAsInt(int index) {
		return (int) getAmountAsLong(index);
	}

	long getCapacityAsLong(int index, ItemVariant resource);

	boolean isValid(int index, ItemVariant resource);

	long insert(int index, ItemVariant resource, long amount, TransactionContext transaction);

	long extract(int index, ItemVariant resource, long amount, TransactionContext transaction);

	void set(int index, ItemVariant resource, int amount);

	Set<ItemStackKey> getTrackedStacks();

	void registerTrackingListeners(Consumer<ItemStackKey> onAddStackKey, Consumer<ItemStackKey> onRemoveStackKey, Runnable onAddFirstEmptySlot,
			Runnable onRemoveLastEmptySlot);

	void unregisterStackKeyListeners();

	boolean hasEmptySlots();

	int getInternalSlotLimit(int slot);
}

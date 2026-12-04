package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class FilteredItemHandler<T extends ITrackedContentsItemResourceHandler> implements SlottedStorage<ItemVariant> {
	protected final T inventoryHandler;
	protected final List<FilterLogic> inputFilters;
	protected final List<FilterLogic> outputFilters;

	public FilteredItemHandler(T inventoryHandler, List<FilterLogic> inputFilters, List<FilterLogic> outputFilters) {
		this.inventoryHandler = inventoryHandler;
		this.inputFilters = inputFilters;
		this.outputFilters = outputFilters;
	}

	public int size() {
		return inventoryHandler.size();
	}

	@Override
	public int getSlotCount() {
		return size();
	}

	@Override
	public SingleSlotStorage<ItemVariant> getSlot(int slot) {
		return new FilteredSlot(slot);
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		List<StorageView<ItemVariant>> views = new ArrayList<>(size());
		for (int slot = 0; slot < size(); slot++) {
			views.add(getSlot(slot));
		}
		return views.iterator();
	}

	public ItemVariant getResource(int i) {
		return inventoryHandler.getResource(i);
	}

	public long getAmountAsLong(int i) {
		return inventoryHandler.getAmountAsLong(i);
	}

	public int getAmountAsInt(int i) {
		return (int) getAmountAsLong(i);
	}

	public long insert(int index, ItemVariant resource, long amount, TransactionContext transactionContext) {
		if (matchesFilters(resource, inputFilters)) {
			return inventoryHandler.insert(index, resource, amount, transactionContext);
		}
		return 0;
	}

	@Override
	public long insert(ItemVariant resource, long amount, TransactionContext transaction) {
		if (matchesFilters(resource, inputFilters)) {
			return inventoryHandler.insert(resource, amount, transaction);
		}
		return 0;
	}

	@Override
	public long extract(ItemVariant resource, long amount, TransactionContext transaction) {
		if (matchesFilters(resource, outputFilters)) {
			return inventoryHandler.extract(resource, amount, transaction);
		}
		return 0;
	}

	public long extract(int index, ItemVariant resource, long amount, TransactionContext transactionContext) {
		if (matchesFilters(resource, outputFilters)) {
			return inventoryHandler.extract(index, resource, amount, transactionContext);
		}
		return 0;
	}

	public void set(int index, ItemVariant resource, int amount) {
		inventoryHandler.set(index, resource, amount);
	}

	protected boolean matchesFilters(ItemVariant resource, List<FilterLogic> filters) {
		if (filters.isEmpty()) {
			return true;
		}

		boolean matchAll = shouldMatchAllFilters(filters);

		for (FilterLogic filter : filters) {
			if (matchAll && !filter.matchesFilter(resource)) {
				return false;
			} else if (!matchAll && filter.matchesFilter(resource)) {
				return true;
			}
		}
		return matchAll;
	}

	protected boolean shouldMatchAllFilters(List<FilterLogic> filters) {
		if (filters.size() < 2) {
			return false;
		}

		for (FilterLogic filter : filters) {
			if (!filter.isAllowList()) {
				return true;
			}
		}
		return false;
	}

	public long getCapacityAsLong(int i, ItemVariant resource) {
		return inventoryHandler.getCapacityAsLong(i, resource);
	}

	public boolean isValid(int i, ItemVariant resource) {
		if (matchesFilters(resource, inputFilters)) {
			return inventoryHandler.isValid(i, resource);
		}
		return false;
	}

	private class FilteredSlot implements SingleSlotStorage<ItemVariant> {
		private final int slot;

		private FilteredSlot(int slot) {
			this.slot = slot;
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return FilteredItemHandler.this.insert(slot, resource, maxAmount, transaction);
		}

		@Override
		public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return FilteredItemHandler.this.extract(slot, resource, maxAmount, transaction);
		}

		@Override
		public boolean isResourceBlank() {
			return getResource().isBlank();
		}

		@Override
		public ItemVariant getResource() {
			return FilteredItemHandler.this.getResource(slot);
		}

		@Override
		public long getAmount() {
			return getAmountAsLong(slot);
		}

		@Override
		public long getCapacity() {
			return getCapacityAsLong(slot, getResource());
		}
	}

	public static class Modifiable extends FilteredItemHandler<ITrackedContentsItemResourceHandler> implements ITrackedContentsItemResourceHandler {
		public Modifiable(ITrackedContentsItemResourceHandler inventoryHandler, List<FilterLogic> inputFilters, List<FilterLogic> outputFilters) {
			super(inventoryHandler, inputFilters, outputFilters);
		}

		@Override
		public void setStackInSlot(int slot, ItemStack stack) {
			inventoryHandler.setStackInSlot(slot, stack);
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return inventoryHandler.getStackInSlot(slot);
		}

		protected boolean matchesFilters(ItemStack stack, List<FilterLogic> filters) {
			if (filters.isEmpty()) {
				return true;
			}

			boolean matchAll = shouldMatchAllFilters(filters);

			for (FilterLogic filter : filters) {
				if (matchAll && !filter.matchesFilter(stack)) {
					return false;
				} else if (!matchAll && filter.matchesFilter(stack)) {
					return true;
				}
			}
			return matchAll;
		}

		@Override
		public Set<ItemStackKey> getTrackedStacks() {
			Set<ItemStackKey> ret = new HashSet<>();

			inventoryHandler.getTrackedStacks().forEach(ts -> {
				if (matchesFilters(ts.stack(), inputFilters)) {
					ret.add(ts);
				}
			});

			return ret;
		}

		@Override
		public void registerTrackingListeners(Consumer<ItemStackKey> onAddStackKey, Consumer<ItemStackKey> onRemoveStackKey, Runnable onAddFirstEmptySlot,
				Runnable onRemoveLastEmptySlot) {
			inventoryHandler.registerTrackingListeners(isk -> {
				if (matchesFilters(isk.stack(), inputFilters)) {
					onAddStackKey.accept(isk);
				}
			}, isk -> {
				if (matchesFilters(isk.stack(), inputFilters)) {
					onRemoveStackKey.accept(isk);
				}
			}, onAddFirstEmptySlot, onRemoveLastEmptySlot);
		}

		@Override
		public void unregisterStackKeyListeners() {
			inventoryHandler.unregisterStackKeyListeners();
		}

		@Override
		public boolean hasEmptySlots() {
			return inventoryHandler.hasEmptySlots();
		}

		@Override
		public int getInternalSlotLimit(int slot) {
			return inventoryHandler.getInternalSlotLimit(slot);
		}

		@Override
		public boolean isInsertBlocked() {
			return inventoryHandler.isInsertBlocked();
		}
	}
}

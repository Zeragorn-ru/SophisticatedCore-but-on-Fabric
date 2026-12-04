package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fabric-side replacement for NeoForge's {@code ItemStacksResourceHandler}: a fixed-size list of item stacks exposed as a
 * slotted {@link SlottedStorage} of {@link ItemVariant}. Slot-level methods keep the NeoForge names/shapes so call sites stay the same;
 * amounts are {@code long} as in Fabric. Changes are journaled through {@link TransactionContext}, and
 * {@link #onContentsChanged(int, ItemStack)} is raised for each changed slot when the outermost transaction commits
 * (or immediately for {@link #set(int, ItemVariant, int)}).
 */
public class ItemStacksResourceHandler implements SlottedStorage<ItemVariant> {
	protected NonNullList<ItemStack> stacks;
	private final Map<Integer, ItemStack> pendingChangedSlots = new LinkedHashMap<>();
	private final StacksJournal journal = new StacksJournal();

	public ItemStacksResourceHandler(int size) {
		stacks = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	public int size() {
		return stacks.size();
	}

	@Override
	public int getSlotCount() {
		return size();
	}

	@Override
	public SingleSlotStorage<ItemVariant> getSlot(int slot) {
		return new SlotView(slot);
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		List<StorageView<ItemVariant>> views = new ArrayList<>(size());
		for (int slot = 0; slot < size(); slot++) {
			views.add(getSlot(slot));
		}
		return views.iterator();
	}

	/**
	 * Mirrors the NeoForge default: reads the slot-indexed "Items" list, ignoring entries outside the handler's size.
	 */
	public void deserialize(ValueInput input) {
		input.listOrEmpty("Items", ItemStackWithSlot.CODEC).forEach(slot -> {
			if (slot.isValidInContainer(stacks.size())) {
				stacks.set(slot.slot(), slot.stack());
			}
		});
	}

	public ItemStack getStackInSlot(int slot) {
		return stacks.get(slot);
	}

	public void setStackInSlot(int slot, ItemStack stack) {
		ItemStack previous = stacks.get(slot).copy();
		stacks.set(slot, stack);
		onContentsChanged(slot, previous);
	}

	public ItemVariant getResource(int index) {
		ItemStack stack = stacks.get(index);
		return stack.isEmpty() ? ItemVariant.blank() : ItemVariant.of(stack);
	}

	public long getAmountAsLong(int index) {
		return stacks.get(index).getCount();
	}

	public int getAmountAsInt(int index) {
		return stacks.get(index).getCount();
	}

	public long getCapacityAsLong(int index, ItemVariant resource) {
		return getCapacity(index, resource);
	}

	protected int getCapacity(int index, ItemVariant resource) {
		int slotLimit = getSlotLimit(index);
		return resource.isBlank() ? slotLimit : Math.min(slotLimit, resource.toStack().getMaxStackSize());
	}

	protected int getSlotLimit(int index) {
		return 64;
	}

	public boolean isValid(int index, ItemVariant resource) {
		return true;
	}

	public void set(int index, ItemVariant resource, int amount) {
		ItemStack previous = stacks.get(index).copy();
		stacks.set(index, resource.isBlank() || amount <= 0 ? ItemStack.EMPTY : resource.toStack(amount));
		onContentsChanged(index, previous);
	}

	public long insert(int index, ItemVariant resource, long amount, TransactionContext transaction) {
		ItemStack current = stacks.get(index);
		if (amount <= 0 || resource.isBlank() || !isValid(index, resource) || !current.isEmpty() && !resource.matches(current)) {
			return 0;
		}
		long inserted = Math.min(amount, getCapacityAsLong(index, resource) - current.getCount());
		if (inserted <= 0) {
			return 0;
		}
		journal.updateSnapshots(transaction);
		markChanged(index, current);
		stacks.set(index, resource.toStack((int) (current.getCount() + inserted)));
		return inserted;
	}

	public long extract(int index, ItemVariant resource, long amount, TransactionContext transaction) {
		ItemStack current = stacks.get(index);
		if (amount <= 0 || current.isEmpty() || !resource.matches(current)) {
			return 0;
		}
		long extracted = Math.min(amount, current.getCount());
		journal.updateSnapshots(transaction);
		markChanged(index, current);
		int remaining = current.getCount() - (int) extracted;
		stacks.set(index, remaining <= 0 ? ItemStack.EMPTY : current.copyWithCount(remaining));
		return extracted;
	}

	@Override
	public long insert(ItemVariant resource, long amount, TransactionContext transaction) {
		long moved = 0;
		for (int slot = 0; slot < size() && moved < amount; slot++) {
			moved += insert(slot, resource, amount - moved, transaction);
		}
		return moved;
	}

	@Override
	public long extract(ItemVariant resource, long amount, TransactionContext transaction) {
		long moved = 0;
		for (int slot = 0; slot < size() && moved < amount; slot++) {
			moved += extract(slot, resource, amount - moved, transaction);
		}
		return moved;
	}

	protected void onContentsChanged(int slot, ItemStack previousContents) {
		// noop
	}

	private void markChanged(int slot, ItemStack current) {
		pendingChangedSlots.putIfAbsent(slot, current.copy());
	}

	private class StacksJournal extends SnapshotJournal<NonNullList<ItemStack>> {
		@Override
		protected NonNullList<ItemStack> createSnapshot() {
			NonNullList<ItemStack> snapshot = NonNullList.withSize(stacks.size(), ItemStack.EMPTY);
			for (int slot = 0; slot < stacks.size(); slot++) {
				snapshot.set(slot, stacks.get(slot).copy());
			}
			return snapshot;
		}

		@Override
		protected void revertToSnapshot(NonNullList<ItemStack> snapshot) {
			for (int slot = 0; slot < snapshot.size(); slot++) {
				stacks.set(slot, snapshot.get(slot));
			}
		}

		@Override
		protected void onRootCommit() {
			Map<Integer, ItemStack> changed = new LinkedHashMap<>(pendingChangedSlots);
			pendingChangedSlots.clear();
			changed.forEach((slot, previous) -> {
				if (!ItemStack.isSameItemSameComponents(previous, stacks.get(slot)) || previous.getCount() != stacks.get(slot).getCount()) {
					onContentsChanged(slot, previous);
				}
			});
		}
	}

	private class SlotView implements SingleSlotStorage<ItemVariant> {
		private final int slot;

		private SlotView(int slot) {
			this.slot = slot;
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return ItemStacksResourceHandler.this.insert(slot, resource, maxAmount, transaction);
		}

		@Override
		public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return ItemStacksResourceHandler.this.extract(slot, resource, maxAmount, transaction);
		}

		@Override
		public boolean isResourceBlank() {
			return getResource().isBlank();
		}

		@Override
		public ItemVariant getResource() {
			return ItemStacksResourceHandler.this.getResource(slot);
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
}

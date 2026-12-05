package net.p3pp3rf1y.sophisticatedcore.upgrades.tank;

import net.p3pp3rf1y.sophisticatedcore.upgrades.IStackableUpgradeWrapper;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.p3pp3rf1y.sophisticatedcore.inventory.IIndexedItemHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IRenderedTankUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IStackableContentsUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

public class TankUpgradeWrapper extends UpgradeWrapperBase<TankUpgradeWrapper, TankUpgradeItem>
		implements
			IRenderedTankUpgrade,
			ITickableUpgrade,
			IStackableContentsUpgrade,
			IStackableUpgradeWrapper {
	private int stackCount = 1;

	@Override
	public void setStackCount(int count) {
		stackCount = Math.max(1, count);
	}

	@Override
	public int getStackCount() {
		return stackCount;
	}

	public static final int INPUT_SLOT = TankContainerHandler.INPUT_SLOT;
	public static final int OUTPUT_SLOT = TankContainerHandler.OUTPUT_SLOT;
	public static final int INPUT_RESULT_SLOT = TankContainerHandler.INPUT_RESULT_SLOT;
	public static final int OUTPUT_RESULT_SLOT = TankContainerHandler.OUTPUT_RESULT_SLOT;
	private Consumer<RenderData.TankRenderData> updateTankRenderDataCallback;
	private final TankComponentItemHandler inventory;
	private final TankContainerHandler containers;
	private ResourceAmount<FluidVariant> contents;
	private long cooldownTime = 0;
	private final Journal journal = new Journal();

	protected TankUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		contents = getContents(upgrade);
		if (upgrade.has(DataComponents.CONTAINER)) {
			upgrade.set(ModCoreDataComponents.LENIENT_CONTAINER.get(), upgrade.get(DataComponents.CONTAINER));
		}
		upgrade.remove(DataComponents.CONTAINER);
		inventory = new TankComponentItemHandler(upgrade);
		containers = new TankContainerHandler(inventory) {
			@Override
			public ResourceAmount<FluidVariant> getContents() {
				return TankUpgradeWrapper.this.getContents();
			}

			@Override
			public long getTankCapacity() {
				return TankUpgradeWrapper.this.getCapacity();
			}

			@Override
			public long insert(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
				return TankUpgradeWrapper.this.insert(resource, amount, tx, ignoreInOutLimit);
			}

			@Override
			public long extract(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
				return TankUpgradeWrapper.this.extract(resource, amount, tx, ignoreInOutLimit);
			}

			@Override
			protected ItemStack getStackInSlot(int slot) {
				return inventory.getStackInSlot(slot);
			}

			@Override
			protected void setStackInSlot(int slot, ItemStack stack) {
				inventory.setStackInSlot(slot, stack);
			}

			@Override
			protected void setStackInSlot(int slot, ItemStack stack, TransactionContext tx) {
				inventory.setStackInSlot(slot, stack, tx);
			}
		};
		// lastPersisted must exist before migrating: the migration transaction commit persists through the journal
		journal.lastPersisted = journal.createSnapshot();
		inventory.migrateLegacyContents();
	}

	public static ResourceAmount<FluidVariant> getContents(ItemStack upgrade) {
		return upgrade.getOrDefault(ModCoreDataComponents.FLUID_CONTENTS.get(), new ResourceAmount<>(FluidVariant.blank(), 0));
	}

	@Override
	public void setTankRenderDataUpdateCallback(Consumer<RenderData.TankRenderData> updateTankRenderDataCallback) {
		this.updateTankRenderDataCallback = updateTankRenderDataCallback;
	}

	@Override
	public void forceUpdateTankRenderData() {
		updateTankRenderDataCallback.accept(new RenderData.TankRenderData(contents,
				contents.resource().isBlank() ? 0 : (float) Math.round((float) contents.amount() / getCapacity() * 10) / 10));
	}

	public ResourceAmount<FluidVariant> getContents() {
		return contents;
	}

	public FluidVariant getResource() {
		return contents.resource();
	}

	public long getAmount() {
		return contents.amount();
	}

	public long getCapacity() {
		return upgradeItem.getTankCapacity(storageWrapper) * stackCount;
	}

	public TankComponentItemHandler getInventory() {
		return inventory;
	}

	public TankContainerHandler getContainerHandler() {
		return containers;
	}

	private long getMaxInOut() {
		return (long) Math.max(FluidConstants.BUCKET, upgradeItem.getTankUpgradeConfig().maxInputOutput.get() * TankContainerHandler.MILLIBUCKET
				* storageWrapper.getNumberOfSlotRows() * upgradeItem.getAdjustedStackMultiplier(storageWrapper)) * stackCount;
	}

	public long insert(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		long capacity = getCapacity();

		if (contents.amount() >= capacity || (!contents.resource().isBlank() && !resource.equals(contents.resource()))) {
			return 0;
		}

		long toFill = Math.min(capacity - contents.amount(), amount);
		if (!ignoreInOutLimit) {
			toFill = Math.min(getMaxInOut(), toFill);
		}

		journal.updateSnapshots(tx);
		if (contents.resource().isBlank()) {
			contents = new ResourceAmount<>(resource, toFill);
		} else {
			contents = new ResourceAmount<>(contents.resource(), contents.amount() + toFill);
		}

		return toFill;
	}

	public long extract(FluidVariant resource, long maxDrain, TransactionContext tx, boolean ignoreInOutLimit) {
		if (contents.resource().isBlank() || !resource.equals(contents.resource())) {
			return 0;
		}

		long toDrain = Math.min(maxDrain, contents.amount());
		if (!ignoreInOutLimit) {
			toDrain = Math.min(getMaxInOut(), toDrain);
		}

		journal.updateSnapshots(tx);
		if (toDrain == contents.amount()) {
			contents = new ResourceAmount<>(FluidVariant.blank(), 0);
		} else {
			contents = new ResourceAmount<>(contents.resource(), contents.amount() - toDrain);
		}

		return toDrain;
	}

	@Override
	public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
		if (level.getGameTime() >= cooldownTime && containers.processContainers()) {
			cooldownTime = level.getGameTime() + upgradeItem.getTankUpgradeConfig().autoFillDrainContainerCooldown.get();
		}
	}

	public void interactWithCursorStack(ItemStack cursorStack, Consumer<ItemStack> updateContainerStack) {
		containers.interactWithCursorStack(cursorStack, updateContainerStack);
	}

	public long fillHandler(Storage<FluidVariant> fluidHandler, TransactionContext tx) {
		return containers.fillHandler(fluidHandler, tx);
	}

	public long drainHandler(Storage<FluidVariant> fluidHandler, TransactionContext tx) {
		return containers.drainHandler(fluidHandler, tx);
	}

	@Override
	public int getMinimumMultiplierRequired() {
		return (int) Math.ceil((float) contents.amount() / ((float) upgradeItem.getBaseCapacity(storageWrapper) * stackCount));
	}

	@Override
	public boolean canBeDisabled() {
		return false;
	}

	private record TankSnapshot(ResourceAmount<FluidVariant> fluid, ItemContainerContents items) {
	}

	public class Journal extends SnapshotParticipant<TankSnapshot> {
		/**
		 * Contents as they were last written to the upgrade data component. Compared on final commit to decide what to persist.
		 */
		private TankSnapshot lastPersisted;

		@Override
		protected TankSnapshot createSnapshot() {
			return new TankSnapshot(contents, inventory.getComponentContents());
		}

		@Override
		protected void readSnapshot(TankSnapshot snapshot) {
			contents = snapshot.fluid();
			inventory.setComponentContents(snapshot.items());
		}

		@Override
		protected void onFinalCommit() {
			persistChanges(lastPersisted);
			lastPersisted = createSnapshot();
		}

		private void persistChanges(TankSnapshot originalState) {
			boolean fluidChanged = !Objects.equals(originalState.fluid(), contents);
			ItemContainerContents currentItemContents = inventory.getComponentContents();
			boolean itemsChanged = !originalState.items().equals(currentItemContents);
			if (itemsChanged) {
				upgrade.set(ModCoreDataComponents.LENIENT_CONTAINER.get(), currentItemContents);
			}
			if (fluidChanged) {
				upgrade.set(ModCoreDataComponents.FLUID_CONTENTS.get(), contents);
			}
			if (itemsChanged || fluidChanged) {
				save();
				if (fluidChanged) {
					forceUpdateTankRenderData();
				}
			}
		}
	}

	public class TankComponentItemHandler implements IIndexedItemHandler {
		private NonNullList<ItemStack> stacks;
		private ItemContainerContents componentContents;

		public TankComponentItemHandler(ItemStack upgrade) {
			componentContents = upgrade.getOrDefault(ModCoreDataComponents.LENIENT_CONTAINER.get(), ItemContainerContents.EMPTY);
			stacks = getInitialStacks(componentContents);
		}

		private static NonNullList<ItemStack> getInitialStacks(ItemContainerContents componentContents) {
			NonNullList<ItemStack> initialStacks = NonNullList.withSize(4, ItemStack.EMPTY);
			componentContents.copyInto(initialStacks);
			return initialStacks;
		}

		@Override
		public int size() {
			return stacks.size();
		}

		public long getCapacity(int index, ItemVariant resource) {
			return resource.toStack().getMaxStackSize();
		}

		@Override
		public long insert(int index, ItemVariant resource, long amount, TransactionContext tx) {
			Objects.checkIndex(index, size());
			StoragePreconditions.notBlankNotNegative(resource, amount);

			ItemStack currentStack = stacks.get(index);
			int currentAmount = currentStack.getCount();
			if ((currentAmount == 0 || resource.matches(currentStack)) && isValid(index, resource)) {
				long inserted = Math.min(amount, getCapacity(index, resource) - currentAmount);
				if (inserted > 0) {
					journal.updateSnapshots(tx);
					stacks.set(index, resource.toStack((int) (currentAmount + inserted)));
					return inserted;
				}
			}

			return 0;
		}

		@Override
		public long extract(int index, ItemVariant resource, long amount, TransactionContext tx) {
			Objects.checkIndex(index, size());
			StoragePreconditions.notBlankNotNegative(resource, amount);

			ItemStack currentStack = stacks.get(index);
			if (resource.matches(currentStack)) {
				int currentAmount = currentStack.getCount();
				long extracted = Math.min(amount, currentAmount);
				if (extracted > 0) {
					journal.updateSnapshots(tx);
					stacks.set(index, resource.toStack((int) (currentAmount - extracted)));
					return extracted;
				}
			}

			return 0;
		}

		@Override
		public void set(int index, ItemVariant resource, int amount) {
			StoragePreconditions.notNegative(amount);
			if (resource.isBlank() && amount > 0) {
				throw new IllegalArgumentException("Resource is empty but the amount is positive: " + amount);
			}

			setStackInSlot(index, resource.toStack((int) amount));
		}

		@Override
		public boolean isValid(int index, ItemVariant resource) {
			return containers.isItemValid(index, resource.toStack());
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

		@Override
		public ItemVariant getResource(int index) {
			ItemStack stack = stacks.get(index);
			return stack.isEmpty() ? ItemVariant.blank() : ItemVariant.of(stack);
		}

		@Override
		public long getAmountAsLong(int index) {
			return stacks.get(index).getCount();
		}

		@Override
		public long getCapacityAsLong(int index, ItemVariant resource) {
			return getCapacity(index, resource);
		}

		@Override
		public long insert(ItemVariant resource, long amount, TransactionContext tx) {
			long moved = 0;
			for (int slot = 0; slot < size() && moved < amount; slot++) {
				moved += insert(slot, resource, amount - moved, tx);
			}
			return moved;
		}

		@Override
		public long extract(ItemVariant resource, long amount, TransactionContext tx) {
			long moved = 0;
			for (int slot = 0; slot < size() && moved < amount; slot++) {
				moved += extract(slot, resource, amount - moved, tx);
			}
			return moved;
		}

		private class SlotView implements SingleSlotStorage<ItemVariant> {
			private final int slot;

			private SlotView(int slot) {
				this.slot = slot;
			}

			@Override
			public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {
				return TankComponentItemHandler.this.insert(slot, resource, maxAmount, tx);
			}

			@Override
			public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
				return TankComponentItemHandler.this.extract(slot, resource, maxAmount, tx);
			}

			@Override
			public boolean isResourceBlank() {
				return getResource().isBlank();
			}

			@Override
			public ItemVariant getResource() {
				return TankComponentItemHandler.this.getResource(slot);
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

		public ItemStack getStackInSlot(int slot) {
			return stacks.get(slot).copy();
		}

		private ItemContainerContents getComponentContents() {
			NonNullList<ItemStack> allStacks = NonNullList.withSize(Math.max((int) componentContents.allItemsCopyStream().count(), stacks.size()), ItemStack.EMPTY);
			componentContents.copyInto(allStacks);
			for (int slot = 0; slot < stacks.size(); slot++) {
				allStacks.set(slot, stacks.get(slot));
			}
			return ItemContainerContents.fromItems(allStacks);
		}

		private void setComponentContents(ItemContainerContents componentContents) {
			this.componentContents = componentContents;
			stacks = getInitialStacks(componentContents);
		}

		private void migrateLegacyContents() {
			for (int slot = INPUT_SLOT; slot <= OUTPUT_SLOT; slot++) {
				ItemStack stack = getStackInSlot(slot);
				if (!stack.isEmpty() && !containers.isItemValid(slot, stack)) {
					try (Transaction tx = Transaction.openOuter()) {
						long inserted = insert(slot + 2, ItemVariant.of(stack), stack.getCount(), tx);
						if (inserted > 0 && extract(slot, ItemVariant.of(stack), inserted, tx) == inserted) {
							tx.commit();
						}
					}
				}
			}
		}

		public void setStackInSlot(int slot, ItemStack stack) {
			if (ItemStack.matches(stacks.get(slot), stack)) {
				return;
			}
			setStackInSlotInternal(slot, stack);
			upgrade.set(ModCoreDataComponents.LENIENT_CONTAINER.get(), getComponentContents());
			save();
		}

		public void setStackInSlot(int slot, ItemStack stack, TransactionContext tx) {
			journal.updateSnapshots(tx);
			setStackInSlotInternal(slot, stack);
		}

		private void setStackInSlotInternal(int slot, ItemStack stack) {
			stacks.set(slot, stack.copy());
		}
	}

}

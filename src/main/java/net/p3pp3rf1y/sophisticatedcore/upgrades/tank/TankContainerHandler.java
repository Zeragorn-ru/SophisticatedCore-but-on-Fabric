package net.p3pp3rf1y.sophisticatedcore.upgrades.tank;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public abstract class TankContainerHandler {
	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;
	public static final int INPUT_RESULT_SLOT = 2;
	public static final int OUTPUT_RESULT_SLOT = 3;
	/**
	 * Fabric stores fluids in droplets (81000 per bucket) while the upgrade configuration and the old NeoForge
	 * amounts are expressed in millibuckets (1000 per bucket). Multiply millibucket values by this to get droplets.
	 */
	public static final long MILLIBUCKET = FluidConstants.BUCKET / 1000;
	private final TankUpgradeWrapper.TankComponentItemHandler inventory;

	private static final Map<ItemStack, Function<ContainerItemContext, Storage<FluidVariant>>> CUSTOM_FLUIDHANDLER_FACTORIES = Map.of(
			new ItemStack(Items.EXPERIENCE_BOTTLE),
			ctx -> new SwapEmptyFluidContainerHandler.Full(
					ctx, Items.GLASS_BOTTLE, new ItemStack(Items.EXPERIENCE_BOTTLE), XpHelper.experienceToLiquid(8) * MILLIBUCKET, ModFluids.XP_STILL.get()),
			PotionContents.createItemStack(Items.POTION, Potions.WATER),
			ctx -> new SwapEmptyFluidContainerHandler.Full(
					ctx, Items.GLASS_BOTTLE, PotionContents.createItemStack(Items.POTION, Potions.WATER), 250 * MILLIBUCKET, Fluids.WATER),
			new ItemStack(Items.GLASS_BOTTLE),
			ctx -> new SwapEmptyFluidContainerHandler.Empty(ctx, Items.GLASS_BOTTLE,
					new SwapEmptyFluidContainerHandler.FullContainerDefinition(new ItemStack(Items.EXPERIENCE_BOTTLE), XpHelper.experienceToLiquid(8) * MILLIBUCKET,
							ModFluids.XP_STILL.get()),
					new SwapEmptyFluidContainerHandler.FullContainerDefinition(PotionContents.createItemStack(Items.POTION, Potions.WATER), 250 * MILLIBUCKET,
							Fluids.WATER)));

	protected TankContainerHandler(TankUpgradeWrapper.TankComponentItemHandler inventory) {
		this.inventory = inventory;
	}

	public abstract ResourceAmount<FluidVariant> getContents();
	public abstract long getTankCapacity();
	public abstract long insert(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit);
	public abstract long extract(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit);
	protected abstract ItemStack getStackInSlot(int slot);
	protected abstract void setStackInSlot(int slot, ItemStack stack);

	protected void setStackInSlot(int slot, ItemStack stack, TransactionContext tx) {
		setStackInSlot(slot, stack);
	}

	private static boolean isEmpty(ResourceAmount<FluidVariant> amount) {
		return amount.resource().isBlank();
	}

	/**
	 * Views of all the fluid tanks a handler exposes, in order.
	 */
	private static List<StorageView<FluidVariant>> tanksOf(Storage<FluidVariant> fluidHandler) {
		List<StorageView<FluidVariant>> tanks = new ArrayList<>();
		for (StorageView<FluidVariant> view : fluidHandler) {
			tanks.add(view);
		}
		return tanks;
	}

	private boolean isValidFluidHandler(Storage<FluidVariant> fluidHandler, boolean isOutput) {
		ResourceAmount<FluidVariant> contents = getContents();
		boolean tankEmpty = isEmpty(contents);
		for (StorageView<FluidVariant> tank : tanksOf(fluidHandler)) {
			FluidVariant fluidInTank = tank.getResource();
			if (isOutput && tank.getAmount() < tank.getCapacity() && (tank.isResourceBlank() || tankEmpty || fluidInTank.equals(contents.resource()))) {
				return true;
			}
			if (!isOutput && !tank.isResourceBlank() && (tankEmpty || fluidInTank.equals(contents.resource()))) {
				return true;
			}
		}
		return false;
	}

	private boolean hasNoMatchingFluid(Storage<FluidVariant> fluidHandler) {
		ResourceAmount<FluidVariant> contents = getContents();
		if (isEmpty(contents)) {
			for (StorageView<FluidVariant> tank : tanksOf(fluidHandler)) {
				if (!tank.isResourceBlank()) {
					return false;
				}
			}
			return true;
		}
		for (StorageView<FluidVariant> tank : tanksOf(fluidHandler)) {
			if (tank.getResource().equals(contents.resource())) {
				return false;
			}
		}
		return true;
	}

	private boolean matchingTankIsFull(Storage<FluidVariant> fluidHandler) {
		ResourceAmount<FluidVariant> contents = getContents();
		boolean tankEmpty = isEmpty(contents);
		for (StorageView<FluidVariant> tank : tanksOf(fluidHandler)) {
			FluidVariant fluidInTank = tank.getResource();
			long capacity = tank.getCapacity();
			long amount = tank.getAmount();
			if (tankEmpty && amount < capacity || fluidInTank.equals(contents.resource()) && amount < capacity) {
				return false;
			}
		}
		return true;
	}

	public boolean processContainers() {
		boolean didSomething = drainStack(getStackInSlot(INPUT_SLOT));
		didSomething |= fillStack(getStackInSlot(OUTPUT_SLOT));
		return didSomething;
	}

	private boolean drainStack(ItemStack stackToDrain) {
		if (stackToDrain.isEmpty()) {
			return false;
		}
		try (Transaction tx = Transaction.openOuter()) {
			StackSlot itemAccess = new StackSlot(stackToDrain.copyWithCount(1));
			ContainerItemContext ctx = ContainerItemContext.ofSingleSlot(itemAccess);
			return getFluidHandler(stackToDrain, ctx).map(fluidHandler -> {
				if (drainHandler(fluidHandler, tx) > 0) {
					if (hasNoMatchingFluid(fluidHandler)) {
						if (itemAccess.isResourceBlank()
								|| inventory.insert(INPUT_RESULT_SLOT, itemAccess.getResource(), itemAccess.getAmount(), tx) == itemAccess.getAmount()) {
							setStackInSlot(INPUT_SLOT, stackToDrain.getCount() == 1 ? ItemStack.EMPTY : stackToDrain.copyWithCount(stackToDrain.getCount() - 1),
									tx);
							tx.commit();
							return true;
						} else if (stackToDrain.getCount() > 1) {
							return false;
						}
					}
					setStackInSlot(INPUT_SLOT, itemAccess.getStack(), tx);
					tx.commit();
					return true;
				}
				return false;
			}).orElse(false);
		}
	}

	private Optional<Storage<FluidVariant>> getFluidHandler(ItemStack stack, ContainerItemContext ctx) {
		Storage<FluidVariant> result = ctx.find(FluidStorage.ITEM);
		return result != null ? Optional.of(result) : getCustomFluidHandler(stack, ctx);
	}

	private boolean fillStack(ItemStack stackToFill) {
		if (stackToFill.isEmpty()) {
			return false;
		}
		try (Transaction tx = Transaction.openOuter()) {
			StackSlot itemAccess = new StackSlot(stackToFill.copyWithCount(1));
			ContainerItemContext ctx = ContainerItemContext.ofSingleSlot(itemAccess);
			return getFluidHandler(stackToFill, ctx).map(fluidHandler -> {
				if (fillHandler(fluidHandler, tx) > 0) {
					if (matchingTankIsFull(fluidHandler)) {
						if (itemAccess.isResourceBlank()
								|| inventory.insert(OUTPUT_RESULT_SLOT, itemAccess.getResource(), itemAccess.getAmount(), tx) == itemAccess.getAmount()) {
							setStackInSlot(OUTPUT_SLOT, stackToFill.getCount() == 1 ? ItemStack.EMPTY : stackToFill.copyWithCount(stackToFill.getCount() - 1),
									tx);
							tx.commit();
							return true;
						} else if (stackToFill.getCount() > 1) {
							return false;
						}
					}
					setStackInSlot(OUTPUT_SLOT, itemAccess.getStack(), tx);
					tx.commit();
					return true;
				}
				return false;
			}).orElse(false);
		}
	}

	public void interactWithCursorStack(ItemStack cursorStack, Consumer<ItemStack> updateContainerStack) {
		StackSlot itemAccess = new StackSlot(cursorStack);
		ContainerItemContext ctx = ContainerItemContext.ofSingleSlot(itemAccess);
		getFluidHandler(cursorStack, ctx).ifPresent(fluidHandler -> {
			try (Transaction tx = Transaction.openOuter()) {
				if (fillHandler(fluidHandler, tx) > 0 || drainHandler(fluidHandler, tx) > 0) {
					updateContainerStack.accept(itemAccess.getStack());
					tx.commit();
				}
			}
		});
	}

	private static Optional<Storage<FluidVariant>> getCustomFluidHandler(ItemStack stack, ContainerItemContext ctx) {
		return CUSTOM_FLUIDHANDLER_FACTORIES.entrySet().stream().filter(e -> ItemStack.isSameItemSameComponents(stack, e.getKey()))
				.map(e -> e.getValue().apply(ctx)).findFirst();
	}

	public long fillHandler(Storage<FluidVariant> fluidHandler, TransactionContext tx) {
		ResourceAmount<FluidVariant> contents = getContents();
		if (!isEmpty(contents) && isValidFluidHandler(fluidHandler, true)) {
			FluidVariant resource = contents.resource();
			long filled = fluidHandler.insert(resource, Math.min(FluidConstants.BUCKET, contents.amount()), tx);
			if (filled <= 0) {
				return 0;
			}
			return extract(resource, filled, tx, false);
		}
		return 0;
	}

	public long drainHandler(Storage<FluidVariant> fluidHandler, TransactionContext tx) {
		ResourceAmount<FluidVariant> contents = getContents();
		if (isValidFluidHandler(fluidHandler, false)) {
			FluidVariant resource = isEmpty(contents) ? tanksOf(fluidHandler).get(0).getResource() : contents.resource();
			long extracted = isEmpty(contents)
					? fluidHandler.extract(resource, FluidConstants.BUCKET, tx)
					: fluidHandler.extract(resource, Math.min(FluidConstants.BUCKET, getTankCapacity() - contents.amount()), tx);
			return extracted <= 0 ? 0 : insert(resource, extracted, tx, true);
		}
		return 0;
	}

	public boolean isItemValid(int slot, ItemStack stack) {
		if (slot == INPUT_SLOT || slot == OUTPUT_SLOT) {
			return stack.isEmpty()
					|| getFluidHandler(stack, ContainerItemContext.withConstant(stack)).map(handler -> isValidFluidHandler(handler, slot == OUTPUT_SLOT)).orElse(false);
		}
		return slot == INPUT_RESULT_SLOT || slot == OUTPUT_RESULT_SLOT;
	}

	/**
	 * Single stack used as the item side of a container context. Replaces the NeoForge MutableStackItemAccess.
	 */
	private static final class StackSlot extends SingleVariantStorage<ItemVariant> {
		StackSlot(ItemStack stack) {
			variant = ItemVariant.of(stack);
			amount = stack.isEmpty() ? 0 : stack.getCount();
		}

		@Override
		protected ItemVariant getBlankVariant() {
			return ItemVariant.blank();
		}

		@Override
		protected long getCapacity(ItemVariant itemVariant) {
			return itemVariant.toStack().getMaxStackSize();
		}

		ItemStack getStack() {
			return variant.isBlank() || amount <= 0 ? ItemStack.EMPTY : variant.toStack((int) amount);
		}
	}

	private static abstract class SwapEmptyFluidContainerHandler implements SingleSlotStorage<FluidVariant> {
		private final Item empty;
		private final Map<FluidVariant, FullContainerDefinition> fullContainers = new HashMap<>();
		private ResourceAmount<FluidVariant> contents;
		private final ContainerItemContext itemAccess;

		public static class Empty extends SwapEmptyFluidContainerHandler {
			public Empty(ContainerItemContext itemAccess, Item empty, FullContainerDefinition... fullContainers) {
				super(itemAccess, empty, new ResourceAmount<>(FluidVariant.blank(), 0), fullContainers);
			}
		}

		public static class Full extends SwapEmptyFluidContainerHandler {
			public Full(ContainerItemContext itemAccess, Item empty, ItemStack full, long capacity, Fluid validFluid) {
				super(itemAccess, empty, new ResourceAmount<>(FluidVariant.of(validFluid), capacity),
						new FullContainerDefinition(full, capacity, FluidVariant.of(validFluid)));
			}
		}

		protected SwapEmptyFluidContainerHandler(ContainerItemContext itemAccess, Item empty, ResourceAmount<FluidVariant> contents,
				FullContainerDefinition... fullContainers) {
			this.itemAccess = itemAccess;
			this.empty = empty;
			Arrays.stream(fullContainers).forEach(fc -> this.fullContainers.put(fc.validFluid, fc));
			this.contents = contents;
		}

		@Override
		public long getAmount() {
			return contents.amount();
		}

		@Override
		public FluidVariant getResource() {
			return contents.resource();
		}

		@Override
		public boolean isResourceBlank() {
			return isEmpty(contents);
		}

		@Override
		public long getCapacity() {
			return getMatchingDefinition().map(FullContainerDefinition::capacity)
					.orElseGet(() -> fullContainers.values().stream().mapToLong(FullContainerDefinition::capacity).max().orElse(0));
		}

		private Optional<FullContainerDefinition> getMatchingDefinition() {
			return fullContainers.entrySet().stream().filter(e -> e.getKey().equals(contents.resource())).map(Map.Entry::getValue).findFirst();
		}

		private boolean isValid(FluidVariant resource) {
			return !isEmpty(contents) ? resource.equals(contents.resource()) : fullContainers.keySet().stream().anyMatch(resource::equals);
		}

		@Override
		public long insert(FluidVariant resource, long amount, TransactionContext tx) {
			if (!isValid(resource) || itemAccess.getItemVariant().getItem() != empty) {
				return 0;
			}
			return findFirstFullContainer(resource).map(fullContainer -> {
				long result = 0;
				long capacity = fullContainer.capacity();
				if (amount >= capacity) {
					result = capacity;
					itemAccess.exchange(ItemVariant.of(fullContainer.full()), 1, tx);
					contents = new ResourceAmount<>(resource, capacity);
				}
				return result;
			}).orElse(0L);
		}

		private Optional<FullContainerDefinition> findFirstFullContainer(FluidVariant resource) {
			return Optional.ofNullable(fullContainers.get(resource));
		}

		@Override
		public long extract(FluidVariant resource, long amount, TransactionContext tx) {
			return findFirstFullContainer(resource).map(fullContainer -> {
				long result = 0;
				if (isValid(resource) && amount >= fullContainer.capacity()) {
					result = fullContainer.capacity();
					itemAccess.exchange(ItemVariant.of(new ItemStack(empty)), 1, tx);
					contents = new ResourceAmount<>(FluidVariant.blank(), 0);
				}
				return result;
			}).orElse(0L);
		}

		private record FullContainerDefinition(ItemStack full, long capacity, FluidVariant validFluid) {
			public FullContainerDefinition(ItemStack full, long capacity, Fluid validFluid) {
				this(full, capacity, FluidVariant.of(validFluid));
			}
		}
	}
}

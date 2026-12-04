package net.p3pp3rf1y.sophisticatedcore.util;

import com.google.common.collect.Lists;
import com.google.common.util.concurrent.AtomicDouble;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.inventory.ISlotStackAccessor;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IPickupResponseUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.apache.commons.lang3.function.TriConsumer;
import org.apache.commons.lang3.function.TriFunction;
import org.apache.commons.lang3.mutable.MutableInt;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.*;

public class InventoryHelper {
	private InventoryHelper() {
	}

	private static final List<Function<Player, SlottedStorage<ItemVariant>>> PLAYER_INVENTORY_PROVIDERS = new ArrayList<>();
	private static final List<Function<Player, SlottedStorage<ItemVariant>>> PLAYER_EQUIPMENT_INVENTORY_PROVIDERS = new ArrayList<>();

	// TODO(port): NeoForge equipment provider used PlayerInventoryWrapper armor and hand slots. Vanilla Inventory keeps armor at 36-39 and offhand at 40.
	private static final int FIRST_EQUIPMENT_SLOT = 36;
	private static final int LAST_EQUIPMENT_SLOT = 40;

	static {
		registerPlayerInventoryProvider(PlayerInventoryStorage::of);
		registerEquipmentInventoryProvider(player -> new CombinedSlottedStorage<>(equipmentSlots(player)));
	}

	private static List<SingleSlotStorage<ItemVariant>> equipmentSlots(Player player) {
		PlayerInventoryStorage inventory = PlayerInventoryStorage.of(player);
		List<SingleSlotStorage<ItemVariant>> slots = new ArrayList<>();
		for (int slot = FIRST_EQUIPMENT_SLOT; slot <= LAST_EQUIPMENT_SLOT && slot < inventory.getSlotCount(); slot++) {
			slots.add(inventory.getSlot(slot));
		}
		return slots;
	}

	public static void registerEquipmentInventoryProvider(Function<Player, SlottedStorage<ItemVariant>> provider) {
		PLAYER_EQUIPMENT_INVENTORY_PROVIDERS.add(provider);
	}

	public static void registerPlayerInventoryProvider(Function<Player, SlottedStorage<ItemVariant>> provider) {
		PLAYER_INVENTORY_PROVIDERS.add(provider);
	}

	public static Optional<ItemStack> getItemFromEitherHand(Player player, Item item) {
		ItemStack mainHandItem = player.getMainHandItem();
		if (mainHandItem.getItem() == item) {
			return Optional.of(mainHandItem);
		}
		ItemStack offhandItem = player.getOffhandItem();
		if (offhandItem.getItem() == item) {
			return Optional.of(offhandItem);
		}
		return Optional.empty();
	}

	public static boolean hasItem(SlottedStorage<ItemVariant> inventory, Predicate<ItemVariant> matches) {
		AtomicBoolean result = new AtomicBoolean(false);
		iterate(inventory, (slot, resource, amount) -> {
			if (!resource.isBlank() && matches.test(resource)) {
				result.set(true);
			}
		}, result::get);
		return result.get();
	}

	public static Set<Integer> getItemSlots(InventoryHandler inventory, Predicate<ItemStack> matches) {
		Set<Integer> slots = new HashSet<>();
		iterate(inventory, (slot, stack) -> {
			if (!stack.isEmpty() && matches.test(stack)) {
				slots.add(slot);
			}
		});
		return slots;
	}

	public static void copyTo(SlottedStorage<ItemVariant> from, SlottedStorage<ItemVariant> to) {
		try (var tx = Transaction.openOuter()) {
			int slots = Math.min(size(from), size(to));
			for (int i = 0; i < slots; i++) {
				ItemStack s = resourceAt(from, i).toStack(amountAt(from, i));
				if (s.isEmpty())
					continue;
				to.insert(ItemVariant.of(s), s.getCount(), tx);
			}
			tx.commit();
		}
	}

	public static void insertOrDropItem(Player player, ItemStack stack, SlottedStorage<ItemVariant> inventory) {
		ItemStack ret = stack.copy();
		int moved = insert(inventory, ItemVariant.of(ret), ret.getCount());
		if (moved > 0) {
			ret.shrink(moved);
			if (ret.isEmpty()) {
				return;
			}
		}
		if (!ret.isEmpty()) {
			player.drop(ret, true);
		}
	}

	public static int runPickupOnPickupResponseUpgrades(Level level, UpgradeHandler upgradeHandler, ItemVariant resource, int amount, TransactionContext tx) {
		// Some broken pickup resources are not empty but report 0 max stack size; skip them to avoid crashing stack-limit calculations.
		if (amount <= 0 || resource.isBlank() || resource.toStack().getMaxStackSize() <= 0) {
			return 0;
		}

		List<IPickupResponseUpgrade> pickupUpgrades = upgradeHandler.getWrappersThatImplement(IPickupResponseUpgrade.class);

		int totalPickedup = 0;
		for (IPickupResponseUpgrade pickupUpgrade : pickupUpgrades) {
			int pickedUpCount = pickupUpgrade.pickup(level, resource, amount, tx);
			totalPickedup += pickedUpCount;
			if (totalPickedup >= amount) {
				return totalPickedup;
			}
		}

		return totalPickedup;
	}

	public static void iteratePlayerInventory(Player player, BiConsumer<Integer, ItemStack> actOn) {
		NonNullList<ItemStack> items = player.getInventory().getNonEquipmentItems();
		for (int slot = 0; slot < items.size(); slot++) {
			actOn.accept(slot, player.getInventory().getItem(slot));
		}
	}

	public static <T extends SlottedStorage<ItemVariant> & ISlotStackAccessor> void iterate(T handler, BiConsumer<Integer, ItemStack> actOn) {
		iterate(handler, actOn, () -> false);
	}

	public static <T extends SlottedStorage<ItemVariant> & ISlotStackAccessor> void iterate(T handler, BiConsumer<Integer, ItemStack> actOn,
			BooleanSupplier shouldExit) {
		iterate(handler, actOn, shouldExit, true);
	}

	public static <T extends SlottedStorage<ItemVariant> & ISlotStackAccessor> void iterate(T handler, BiConsumer<Integer, ItemStack> actOn,
			BooleanSupplier shouldExit, boolean getVirtualCounts) {
		int slots = handler.getSlotCount();
		for (int slot = 0; slot < slots; slot++) {
			ItemStack stack;
			stack = !getVirtualCounts && handler instanceof InventoryHandler inventoryHandler
					? inventoryHandler.getInternalStack(slot)
					: handler.getStackInSlot(slot);
			actOn.accept(slot, stack);
			if (shouldExit.getAsBoolean()) {
				break;
			}
		}
	}

	public static void iterate(SlottedStorage<ItemVariant> handler, TriConsumer<Integer, ItemVariant, Integer> actOn) {
		iterate(handler, actOn, () -> false);
	}

	public static void iterate(SlottedStorage<ItemVariant> handler, TriConsumer<Integer, ItemVariant, Integer> actOn, BooleanSupplier shouldExit) {
		int slots = size(handler);
		for (int slot = 0; slot < slots; slot++) {
			ItemVariant resource = resourceAt(handler, slot);
			int amount = amountAt(handler, slot);
			actOn.accept(slot, resource, amount);
			if (shouldExit.getAsBoolean()) {
				break;
			}
		}
	}

	public static int getCountMissingInHandler(SlottedStorage<ItemVariant> itemHandler, ItemVariant filter, int expectedCount) {
		MutableInt missingCount = new MutableInt(expectedCount);
		iterate(itemHandler, (slot, resource, amount) -> {
			if (resource.equals(filter)) {
				missingCount.subtract(Math.min(amount, missingCount.getValue()));
			}
		}, () -> missingCount.getValue() == 0);
		return missingCount.getValue();
	}

	public static <T, H extends SlottedStorage<ItemVariant> & ISlotStackAccessor> T iterate(H handler, BiFunction<Integer, ItemStack, T> getFromStack,
			Supplier<T> supplyDefault, Predicate<T> shouldExit) {
		return iterate(handler, slot -> getFromStack.apply(slot, handler.getStackInSlot(slot)), supplyDefault, shouldExit);
	}

	public static <T> T iterate(SlottedStorage<ItemVariant> handler, TriFunction<Integer, ItemVariant, Integer, T> getFromResource,
			Supplier<T> supplyDefault, Predicate<T> shouldExit) {
		return iterate(handler, slot -> getFromResource.apply(slot, resourceAt(handler, slot), amountAt(handler, slot)), supplyDefault, shouldExit);
	}

	public static <T> T iterate(SlottedStorage<ItemVariant> handler, IntFunction<T> getFromHandler,
			Supplier<T> supplyDefault, Predicate<T> shouldExit) {
		T ret = supplyDefault.get();
		int slots = size(handler);
		for (int slot = 0; slot < slots; slot++) {
			T apply = getFromHandler.apply(slot);
			ret = apply;
			if (shouldExit.test(ret)) {
				break;
			}
		}
		return ret;
	}

	public static ItemStack getAndRemove(SlottedStorage<ItemVariant> itemHandler, int slot) {
		if (slot >= size(itemHandler)) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = resourceAt(itemHandler, slot).toStack(amountAt(itemHandler, slot));
		if (stack.isEmpty())
			return ItemStack.EMPTY;
		try (var tx = Transaction.openOuter()) {
			int moved = extractAt(itemHandler, slot, ItemVariant.of(stack), stack.getCount(), tx);
			if (moved > 0) {
				tx.commit();
				return stack.copyWithCount(moved);
			}
		}
		return ItemStack.EMPTY;
	}

	public static List<Integer> getEmptySlotsRandomized(SlottedStorage<ItemVariant> inventory) {
		List<Integer> list = Lists.newArrayList();

		for (int i = 0; i < size(inventory); ++i) {
			if (amountAt(inventory, i) == 0) {
				list.add(i);
			}
		}

		Collections.shuffle(list, new Random());
		return list;
	}

	public static void shuffleItems(List<ItemStack> stacks, int emptySlotsCount, RandomSource rand) {
		List<ItemStack> list = Lists.newArrayList();
		Iterator<ItemStack> iterator = stacks.iterator();

		while (iterator.hasNext()) {
			ItemStack itemstack = iterator.next();
			if (itemstack.isEmpty()) {
				iterator.remove();
			} else if (itemstack.getCount() > 1) {
				list.add(itemstack);
				iterator.remove();
			}
		}

		while (emptySlotsCount - stacks.size() - list.size() > 0 && !list.isEmpty()) {
			ItemStack itemstack2 = list.remove(Mth.nextInt(rand, 0, list.size() - 1));
			int i = Mth.nextInt(rand, 1, itemstack2.getCount() / 2);
			ItemStack itemstack1 = itemstack2.split(i);
			if (itemstack2.getCount() > 1 && rand.nextBoolean()) {
				list.add(itemstack2);
			} else {
				stacks.add(itemstack2);
			}

			if (itemstack1.getCount() > 1 && rand.nextBoolean()) {
				list.add(itemstack1);
			} else {
				stacks.add(itemstack1);
			}
		}

		stacks.addAll(list);
		Collections.shuffle(stacks, new Random());
	}

	public static void dropResources(SlottedStorage<ItemVariant> inventoryHandler, Level level, BlockPos pos) {
		dropResources(inventoryHandler, level, pos.getX(), pos.getY(), pos.getZ());
	}

	public static void dropResources(SlottedStorage<ItemVariant> inventoryHandler, Level level, double x, double y, double z) {
		try (Transaction tx = Transaction.openOuter()) {
			iterate(inventoryHandler, (slot, resource, amount) -> dropItem(inventoryHandler, level, x, y, z, slot, resource.toStack(amount), tx));
			tx.commit();
		}
	}

	public static <T extends SlottedStorage<ItemVariant> & ISlotStackAccessor> void dropItems(T handler, Level level, double x, double y, double z) {
		try (Transaction tx = Transaction.openOuter()) {
			iterate(handler, (slot, stack) -> dropItem(handler, level, x, y, z, slot, stack, tx), () -> false, false);
			tx.commit();
		}
	}

	public static void dropItem(SlottedStorage<ItemVariant> handler, Level level, double x, double y, double z, Integer slot, ItemStack stack,
			Transaction tx) {
		if (stack.isEmpty()) {
			return;
		}
		int totalCountToDrop = stack.getCount();
		while (totalCountToDrop > 0) {
			int countToDrop = Math.min(stack.getMaxStackSize(), totalCountToDrop);
			Containers.dropItemStack(level, x, y, z, stack.copyWithCount(countToDrop));
			totalCountToDrop -= countToDrop;
		}
		handler.extract(resourceAt(handler, slot), amountAt(handler, slot), tx);
	}

	public static int getAnalogOutputSignal(InventoryHandler handler) {
		AtomicDouble totalFilled = new AtomicDouble(0);
		AtomicBoolean isEmpty = new AtomicBoolean(true);
		iterate(handler, (slot, stack) -> {
			if (!stack.isEmpty()) {
				int slotLimit = handler.getInternalSlotLimit(slot);
				totalFilled.addAndGet(stack.getCount() / (slotLimit / ((float) 64 / stack.getMaxStackSize())));
				isEmpty.set(false);
			}
		});
		double percentFilled = totalFilled.get() / handler.size();
		return Mth.floor(percentFilled * 14.0F) + (isEmpty.get() ? 0 : 1);
	}

	public static List<Storage<ItemVariant>> getItemHandlersFromPlayerIncludingContainers(Player player) {
		List<Storage<ItemVariant>> itemHandlers = new ArrayList<>();
		PLAYER_INVENTORY_PROVIDERS.forEach(provider -> {
			SlottedStorage<ItemVariant> itemHandler = provider.apply(player);
			itemHandlers.add(itemHandler);
			for (int slot = 0; slot < size(itemHandler); slot++) {
				ItemStack slotStack = resourceAt(itemHandler, slot).toStack(amountAt(itemHandler, slot));
				if (slotStack.isEmpty())
					continue;
				Storage<ItemVariant> containerHandler = CapabilityHelper.getItemStorage(slotStack);
				if (containerHandler != null) {
					itemHandlers.add(containerHandler);
				}
			}
		});
		return itemHandlers;
	}

	public static List<SlottedStorage<ItemVariant>> getEquipmentItemHandlersFromPlayer(Player player) {
		List<SlottedStorage<ItemVariant>> itemHandlers = new ArrayList<>();
		PLAYER_EQUIPMENT_INVENTORY_PROVIDERS.forEach(provider -> {
			itemHandlers.add(provider.apply(player));
		});
		return itemHandlers;
	}

	static Map<ItemStackKey, Integer> getCompactedStacks(InventoryHandler handler) {
		return getCompactedStacks(handler, new HashSet<>());
	}

	static Map<ItemStackKey, Integer> getCompactedStacks(InventoryHandler handler, Set<Integer> ignoreSlots) {
		return getCompactedStacks(handler, ignoreSlots, true);
	}

	static Map<ItemStackKey, Integer> getCompactedStacks(InventoryHandler handler, Set<Integer> ignoreSlots, boolean getVirtualCounts) {
		Map<ItemStackKey, Integer> ret = new HashMap<>();
		iterate(handler, (slot, stack) -> {
			if (stack.isEmpty() || ignoreSlots.contains(slot)) {
				return;
			}
			ItemStackKey itemStackKey = ItemStackKey.of(stack);
			ret.put(itemStackKey, ret.computeIfAbsent(itemStackKey, fs -> 0) + stack.getCount());
		}, () -> false, getVirtualCounts);
		return ret;
	}

	public static List<ItemStack> getCompactedStacksSortedByCount(InventoryHandler handler) {
		Map<ItemStackKey, Integer> compactedStacks = getCompactedStacks(handler, Set.of(), false);
		List<Map.Entry<ItemStackKey, Integer>> sortedList = new ArrayList<>(compactedStacks.entrySet());
		sortedList.sort(InventorySorter.BY_COUNT);

		List<ItemStack> ret = new ArrayList<>();
		sortedList.forEach(e -> {
			ItemStack stackCopy = e.getKey().stack().copy();
			stackCopy.setCount(e.getValue());
			ret.add(stackCopy);
		});
		return ret;
	}

	public static int mergeIntoPlayerInventory(Player player, ItemStack stack, int startSlot) {
		int moved = 0;
		List<Integer> emptySlots = new ArrayList<>();
		for (int slot = startSlot; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
			ItemStack slotStack = player.getInventory().getItem(slot);
			if (slotStack.isEmpty()) {
				emptySlots.add(slot);
			}
			if (ItemStack.isSameItemSameComponents(slotStack, stack)) {
				int count = Math.min(slotStack.getMaxStackSize() - slotStack.getCount(), stack.getCount() - moved);
				slotStack.grow(count);
				moved += count;
				if (moved >= stack.getCount()) {
					return moved;
				}
			}
		}

		for (int slot : emptySlots) {
			ItemStack slotStack = stack.copyWithCount(Math.min(stack.getMaxStackSize(), stack.getCount() - moved));
			player.getInventory().setItem(slot, slotStack);
			moved += slotStack.getCount();
			if (moved >= stack.getCount()) {
				return moved;
			}
		}

		return moved;
	}

	public static Set<ItemStackKey> getUniqueStacks(InventoryHandler handler) {
		Set<ItemStackKey> uniqueStacks = new HashSet<>();
		iterate(handler, (slot, stack) -> {
			if (stack.isEmpty()) {
				return;
			}
			ItemStackKey itemStackKey = ItemStackKey.of(stack);
			uniqueStacks.add(itemStackKey);
		});
		return uniqueStacks;
	}

	public static Set<ItemStackKey> getUniqueStacks(SlottedStorage<ItemVariant> handler) {
		Set<ItemStackKey> uniqueStacks = new HashSet<>();
		iterate(handler, (slot, resource, amount) -> {
			if (resource.isBlank()) {
				return;
			}
			ItemStackKey itemStackKey = ItemStackKey.of(resource);
			uniqueStacks.add(itemStackKey);
		});
		return uniqueStacks;
	}

	public static List<ItemStack> insertIntoInventory(List<ItemStack> stacks, Storage<ItemVariant> handler, TransactionContext tx) {
		if (stacks.isEmpty()) {
			return stacks;
		}

		List<ItemStack> remaining = new ArrayList<>();
		for (ItemStack stack : stacks) {
			long inserted = handler.insert(ItemVariant.of(stack), stack.getCount(), tx);
			if (inserted < stack.getCount()) {
				remaining.add(stack.copyWithCount((int) (stack.getCount() - inserted)));
			}
		}
		return remaining;
	}

	public static void set(SlottedStorage<ItemVariant> handler, int index, ItemVariant resource, int amount) {
		try (Transaction tx = Transaction.openOuter()) {
			ItemVariant currentResource = resourceAt(handler, index);
			if (!currentResource.isBlank()) {
				extractAt(handler, index, currentResource, amountAt(handler, index), tx);
			}
			if (!resource.isBlank()) {
				insertAt(handler, index, resource, amount, tx);
			}
			tx.commit();
		}
	}

	public static int insert(int index, SlottedStorage<ItemVariant> inv, ItemVariant res, int amount) {
		try (Transaction tx = Transaction.openOuter()) {
			int moved = insertAt(inv, index, res, amount, tx);
			if (moved > 0)
				tx.commit();
			return moved;
		}
	}

	public static List<ItemStack> getStacks(SlottedStorage<ItemVariant> handler) {
		List<ItemStack> stacks = new ArrayList<>();
		iterate(handler, (slot, resource, amount) -> {
			stacks.add(resource.toStack(amount));
		});
		return stacks;
	}

	public static int insertMatchingFirst(SlottedStorage<ItemVariant> inventory, ItemStack stack) {
		ItemVariant resource = ItemVariant.of(stack);
		int amount = stack.getCount();

		int inserted = 0;
		try (var tx = Transaction.openOuter()) {
			for (int index = 0; index < size(inventory); index++) {
				ItemVariant slotResource = resourceAt(inventory, index);
				if (!slotResource.isBlank() && slotResource.equals(resource)) {
					inserted += insertAt(inventory, index, resource, amount - inserted, tx);
				}
				if (inserted == amount) {
					break;
				}
			}
			for (int index = 0; index < size(inventory); index++) {
				ItemVariant slotResource = resourceAt(inventory, index);
				if (slotResource.isBlank()) {
					inserted += insertAt(inventory, index, resource, amount - inserted, tx);
				}
				if (inserted == amount) {
					break;
				}
			}

			if (inserted > 0) {
				tx.commit();
			}
		}
		return inserted;
	}

	public static int insert(Storage<ItemVariant> inv, ItemStack stack) {
		return insert(inv, ItemVariant.of(stack), stack.getCount());
	}

	public static int insert(Storage<ItemVariant> inv, ItemVariant res, int amount) {
		try (var tx = Transaction.openOuter()) {
			int moved = (int) inv.insert(res, amount, tx);
			if (moved > 0)
				tx.commit();
			return moved;
		}
	}

	// TODO cleanup below anything that's not used anywhere else

	public static int simulateInsert(Storage<ItemVariant> inv, ItemVariant res, int amount) {
		try (var tx = Transaction.openOuter()) {
			return (int) inv.insert(res, amount, tx);
		}
	}

	public static int extractMatching(SlottedStorage<ItemVariant> inv, Predicate<ItemStack> match, int maxAmount, Transaction tx) {
		int moved = 0;
		int slots = size(inv);
		for (int i = 0; i < slots && moved < maxAmount; i++) {
			ItemStack s = resourceAt(inv, i).toStack(amountAt(inv, i));
			if (s.isEmpty() || !match.test(s))
				continue;
			int want = Math.min(maxAmount - moved, s.getCount());
			moved += extractAt(inv, i, ItemVariant.of(s), want, tx);
		}
		return moved;
	}

	/**
	 * Convenience: opens a transaction and commits if anything moved.
	 */
	public static int extractMatching(SlottedStorage<ItemVariant> inv, Predicate<ItemStack> match, int maxAmount) {
		try (var tx = Transaction.openOuter()) {
			int moved = extractMatching(inv, match, maxAmount, tx);
			if (moved > 0)
				tx.commit();
			return moved;
		}
	}

	/**
	 * Convenience: simulation (no commit).
	 */
	public static int simulateExtractMatching(SlottedStorage<ItemVariant> inv, Predicate<ItemStack> match, int maxAmount) {
		try (var tx = Transaction.openOuter()) {
			return extractMatching(inv, match, maxAmount, tx);
		}
	}

	/**
	 * Extract an exact item match (same item + components), within the given transaction.
	 */
	public static int extract(SlottedStorage<ItemVariant> inv, ItemStack wanted, int maxAmount, Transaction tx) {
		int limit = Math.min(maxAmount, wanted.getCount());
		return extractMatching(inv, s -> ItemStack.isSameItemSameComponents(s, wanted), limit, tx);
	}

	public static int simulateExtractExact(SlottedStorage<ItemVariant> inv, ItemVariant wanted, int maxAmount) {
		try (var tx = Transaction.openOuter()) {
			return (int) inv.extract(wanted, maxAmount, tx);
		}
	}

	public static int extract(SlottedStorage<ItemVariant> inv, int index, ItemVariant wanted, int maxAmount) {
		try (var tx = Transaction.openOuter()) {
			int extracted = extractAt(inv, index, wanted, maxAmount, tx);
			tx.commit();
			return extracted;
		}
	}

	public static int extract(SlottedStorage<ItemVariant> inv, ItemVariant wanted, int maxAmount) {
		try (var tx = Transaction.openOuter()) {
			int extracted = (int) inv.extract(wanted, maxAmount, tx);
			tx.commit();
			return extracted;
		}
	}

	public static int extract(SlottedStorage<ItemVariant> inv, ItemStack stackToExtract) {
		try (var tx = Transaction.openOuter()) {
			int extracted = (int) inv.extract(ItemVariant.of(stackToExtract), stackToExtract.getCount(), tx);
			if (extracted > 0) {
				tx.commit();
			}
			return extracted;
		}
	}

	/**
	 * Move resources between handlers with an optional filter, within the given transaction.
	 */
	public static int move(Storage<ItemVariant> from, Storage<ItemVariant> to, Predicate<ItemVariant> filter, int maxAmount, Transaction tx) {
		return (int) StorageUtil.move(from, to, filter, maxAmount, tx);
	}

	/**
	 * Convenience: opens a transaction and commits if anything moved.
	 */
	public static int move(Storage<ItemVariant> from, Storage<ItemVariant> to, Predicate<ItemVariant> filter, int maxAmount) {
		try (var tx = Transaction.openOuter()) {
			int moved = move(from, to, filter, maxAmount, tx);
			if (moved > 0)
				tx.commit();
			return moved;
		}
	}

	// Slot helpers: SlottedStorage exposes slots as SingleSlotStorage views; amounts are narrowed to int because ItemStack counts are int.

	private static int size(SlottedStorage<ItemVariant> handler) {
		return handler.getSlotCount();
	}

	private static ItemVariant resourceAt(SlottedStorage<ItemVariant> handler, int slot) {
		return handler.getSlot(slot).getResource();
	}

	private static int amountAt(SlottedStorage<ItemVariant> handler, int slot) {
		return (int) handler.getSlot(slot).getAmount();
	}

	private static int insertAt(SlottedStorage<ItemVariant> handler, int slot, ItemVariant resource, int amount, TransactionContext tx) {
		return (int) handler.getSlot(slot).insert(resource, amount, tx);
	}

	private static int extractAt(SlottedStorage<ItemVariant> handler, int slot, ItemVariant resource, int amount, TransactionContext tx) {
		return (int) handler.getSlot(slot).extract(resource, amount, tx);
	}
}

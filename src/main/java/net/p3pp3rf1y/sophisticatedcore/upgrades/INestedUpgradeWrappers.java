package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * Implemented by upgrade wrappers that host other upgrades (like the omni upgrade). {@link UpgradeHandler} flattens the nested wrappers into its slot wrappers
 * under composite keys (see {@link #nestedKey(int, int)}) so they tick, receive events, have settings tabs and count towards upgrade limits as if they were
 * installed directly.
 */
public interface INestedUpgradeWrappers {
	int NESTED_KEY_MULTIPLIER = 1000;

	static int nestedKey(int hostSlot, int innerSlot) {
		return (hostSlot + 1) * NESTED_KEY_MULTIPLIER + innerSlot;
	}

	/**
	 * @return wrappers of hosted upgrades keyed by their inner slot index (0 - 999)
	 */
	Map<Integer, IUpgradeWrapper> getNestedUpgradeWrappers();

	/**
	 * @return all non-empty upgrade stacks hosted
	 */
	List<ItemStack> getNestedUpgradeStacks();
}

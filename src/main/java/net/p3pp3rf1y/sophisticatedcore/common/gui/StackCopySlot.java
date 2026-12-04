package net.p3pp3rf1y.sophisticatedcore.common.gui;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Slot that is not backed by a vanilla Container but by an external stack source. Port of NeoForge's StackCopySlot:
 * hands vanilla a cached copy of the source stack and writes changes back through {@link #setStackCopy(ItemStack)}.
 */
public abstract class StackCopySlot extends Slot {
	private static final Container EMPTY_CONTAINER = new SimpleContainer(0);
	private @Nullable ItemStack cachedReturnedStack = null;
	private @Nullable ItemStack lastSourceStack = null;

	protected StackCopySlot(int slotIndex, int x, int y) {
		super(EMPTY_CONTAINER, slotIndex, x, y);
	}

	protected abstract ItemStack getStackCopy();

	protected abstract void setStackCopy(ItemStack stack);

	@Override
	public ItemStack getItem() {
		ItemStack source = getStackCopy();
		if (cachedReturnedStack == null || lastSourceStack == null || !ItemStack.matches(lastSourceStack, source)) {
			cachedReturnedStack = source.copy();
			lastSourceStack = source;
		}
		return cachedReturnedStack;
	}

	@Override
	public void set(ItemStack stack) {
		setStackCopy(stack);
		cachedReturnedStack = stack;
	}

	@Override
	public void setChanged() {
		if (cachedReturnedStack != null && !ItemStack.matches(cachedReturnedStack, getStackCopy())) {
			set(cachedReturnedStack);
		}
	}

	@Override
	public ItemStack remove(int amount) {
		ItemStack stack = getStackCopy().copy();
		ItemStack ret = stack.split(amount);
		set(stack);
		cachedReturnedStack = null;
		return ret;
	}
}

package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Zero-slot tracked handler used where a handler is required but none is available (replaces NeoForge's EmptyResourceHandler).
 */
public final class EmptyItemResourceHandler extends ItemStacksResourceHandler implements ITrackedContentsItemResourceHandler {
	public static final EmptyItemResourceHandler INSTANCE = new EmptyItemResourceHandler();

	private EmptyItemResourceHandler() {
		super(0);
	}

	@Override
	public Set<ItemStackKey> getTrackedStacks() {
		return Collections.emptySet();
	}

	@Override
	public void registerTrackingListeners(Consumer<ItemStackKey> onAddStackKey, Consumer<ItemStackKey> onRemoveStackKey, Runnable onAddFirstEmptySlot,
			Runnable onRemoveLastEmptySlot) {
		// noop
	}

	@Override
	public void unregisterStackKeyListeners() {
		// noop
	}

	@Override
	public boolean hasEmptySlots() {
		return false;
	}

	@Override
	public int getInternalSlotLimit(int slot) {
		return 0;
	}

	@Override
	public boolean isInsertBlocked() {
		return true;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		// noop
	}

	@Override
	public ItemVariant getResource(int index) {
		return ItemVariant.blank();
	}
}

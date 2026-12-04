package net.p3pp3rf1y.sophisticatedcore.util;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStacksResourceHandler;

/**
 * Holds a single mutable stack that can be used as the item side of a Fabric {@link ContainerItemContext}. Replaces the NeoForge
 * {@code ItemAccess} over a {@code SimpleContainer}; the current stack is read back with {@link #getStack()}.
 */
public class MutableStackItemAccess {
	private final ItemStacksResourceHandler wrapper;

	public MutableStackItemAccess(ItemStack stack) {
		wrapper = new ItemStacksResourceHandler(1);
		wrapper.setStackInSlot(0, stack.copy());
	}

	public ItemVariant getResource() {
		return wrapper.getResource(0);
	}

	public long getAmount() {
		return wrapper.getAmountAsLong(0);
	}

	public ItemStack getStack() {
		return wrapper.getStackInSlot(0);
	}

	public SingleSlotStorage<ItemVariant> getSlot() {
		return wrapper.getSlot(0);
	}

	public ContainerItemContext getContext() {
		return ContainerItemContext.ofSingleSlot(getSlot());
	}

	public long insert(ItemVariant resource, long amount, TransactionContext transaction) {
		return wrapper.insert(0, resource, amount, transaction);
	}

	public long extract(ItemVariant resource, long amount, TransactionContext transaction) {
		return wrapper.extract(0, resource, amount, transaction);
	}
}

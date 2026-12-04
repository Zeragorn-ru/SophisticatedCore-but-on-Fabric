package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public class ComponentItemStacksHandler extends ItemStacksResourceHandler {
	protected final ItemStack parent;
	protected final DataComponentType<ItemContainerContents> component;

	public ComponentItemStacksHandler(ItemStack parent, DataComponentType<ItemContainerContents> component, int size) {
		super(size);
		this.parent = parent;
		this.component = component;
		getContents().copyInto(stacks);
	}

	protected ItemContainerContents getContents() {
		return parent.getOrDefault(component, ItemContainerContents.EMPTY);
	}

	@Override
	protected void onContentsChanged(int index, ItemStack previousContents) {
		super.onContentsChanged(index, previousContents);
		updateContents(stacks.get(index), index);
	}

	protected void updateContents(ItemStack stack, int slot) {
		stacks.set(slot, stack);
		parent.set(component, ItemContainerContents.fromItems(stacks));
	}

	@Override
	public boolean isValid(int index, ItemVariant resource) {
		ItemStack stack = resource.toStack();
		// TODO(port): ItemStack-level canFitInsideContainerItems no longer exists in 26.2; checking the item only.
		return stack.getItem().canFitInsideContainerItems();
	}

	public ItemStack getStackInSlot(int slot) {
		return stacks.get(slot);
	}
}

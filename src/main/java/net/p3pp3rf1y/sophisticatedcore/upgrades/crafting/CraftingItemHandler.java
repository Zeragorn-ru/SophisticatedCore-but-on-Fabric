package net.p3pp3rf1y.sophisticatedcore.upgrades.crafting;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class CraftingItemHandler extends TransientCraftingContainer {
	private final Supplier<SlottedStorage<ItemVariant>> supplyInventory;
	private final Consumer<Container> onCraftingMatrixChanged;
	private boolean itemsInitialized = false;
	private List<ItemStack> items = List.of();

	public CraftingItemHandler(Supplier<SlottedStorage<ItemVariant>> supplyInventory, Consumer<Container> onCraftingMatrixChanged) {
		super(new AbstractContainerMenu(null, -1) {
			@Override
			public ItemStack quickMoveStack(Player player, int index) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(Player playerIn) {
				return false;
			}
		}, 3, 3);
		this.supplyInventory = supplyInventory;
		this.onCraftingMatrixChanged = onCraftingMatrixChanged;
	}

	@Override
	public int getContainerSize() {
		return supplyInventory.get().getSlotCount();
	}

	@Override
	public boolean isEmpty() {
		return StorageUtil.findStoredResource(supplyInventory.get()) == null;
	}

	@Override
	public ItemStack getItem(int index) {
		SlottedStorage<ItemVariant> itemHandler = supplyInventory.get();
		return index >= itemHandler.getSlotCount() ? ItemStack.EMPTY : itemHandler.getSlot(index).getResource().toStack((int) itemHandler.getSlot(index).getAmount());
	}

	@Override
	public List<ItemStack> getItems() {
		if (!itemsInitialized) {
			items = InventoryHelper.getStacks(supplyInventory.get());
			itemsInitialized = true;
		}
		return items;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		return InventoryHelper.getAndRemove(supplyInventory.get(), index);
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		SlottedStorage<ItemVariant> inventory = supplyInventory.get();
		ItemVariant resource = inventory.getSlot(index).getResource();
		int extracted = InventoryHelper.extract(supplyInventory.get(), index, resource, count);
		if (extracted > 0) {
			itemsInitialized = false;
			onCraftingMatrixChanged.accept(this);
		}

		return resource.toStack(extracted);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		InventoryHelper.set(supplyInventory.get(), index, ItemVariant.of(stack), stack.getCount());
		onCraftingMatrixChanged.accept(this);
		itemsInitialized = false;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		itemsInitialized = false;
	}

	@Override
	public void fillStackedContents(StackedItemContents helper) {
		InventoryHelper.iterate(supplyInventory.get(), (slot, resource, amount) -> helper.accountSimpleStack(resource.toStack(amount)));
	}

}

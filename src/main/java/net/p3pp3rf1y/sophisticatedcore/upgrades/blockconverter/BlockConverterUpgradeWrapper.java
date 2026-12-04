package net.p3pp3rf1y.sophisticatedcore.upgrades.blockconverter;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStacksResourceHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.SimpleItemContent;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

public abstract class BlockConverterUpgradeWrapper<U extends BlockConverterUpgradeItem<U, W>, W extends BlockConverterUpgradeWrapper<U, W>>
		extends
			UpgradeWrapperBase<W, U> {
	private final ItemStacksResourceHandler inputInventory;

	public BlockConverterUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);

		inputInventory = new ItemStacksResourceHandler(1) {
			@Override
			protected void onContentsChanged(int slot, ItemStack previousContents) {
				super.onContentsChanged(slot, previousContents);
				if (slot == 0) {
					ItemStack inputStack = stacks.getFirst();
					if (inputStack.isEmpty()) {
						upgrade.remove(ModCoreDataComponents.INPUT_ITEM.get());
					} else {
						upgrade.set(ModCoreDataComponents.INPUT_ITEM.get(), SimpleItemContent.copyOf(inputStack));
					}
				}
				save();
			}
		};
		ItemStack inputItem = upgrade.getOrDefault(ModCoreDataComponents.INPUT_ITEM.get(), SimpleItemContent.EMPTY).copy();
		inputInventory.set(0, ItemVariant.of(inputItem), inputItem.getCount());
	}

	public SlottedStorage<ItemVariant> getInputInventory() {
		return inputInventory;
	}

	public void setRecipeId(@Nullable ResourceKey<Recipe<?>> recipeId) {
		if (recipeId == null) {
			upgrade.remove(ModCoreDataComponents.RECIPE_ID.get());
			return;
		}
		upgrade.set(ModCoreDataComponents.RECIPE_ID.get(), recipeId);
		save();
	}

	public Optional<ResourceKey<Recipe<?>>> getRecipeId() {
		return Optional.ofNullable(upgrade.get(ModCoreDataComponents.RECIPE_ID.get()));
	}

	@Override
	public boolean canBeDisabled() {
		return false;
	}

	public boolean shouldShiftClickIntoStorage() {
		return upgrade.getOrDefault(ModCoreDataComponents.SHIFT_CLICK_INTO_STORAGE.get(), true);
	}

	public void setShiftClickIntoStorage(boolean shiftClickIntoStorage) {
		upgrade.set(ModCoreDataComponents.SHIFT_CLICK_INTO_STORAGE.get(), shiftClickIntoStorage);
		save();
	}

	public boolean shouldRefillInput() {
		return upgrade.getOrDefault(ModCoreDataComponents.REFILL_INPUT.get(), false);
	}

	public void setRefillInput(boolean refillInput) {
		upgrade.set(ModCoreDataComponents.REFILL_INPUT.get(), refillInput);
		save();
	}

	public ItemStack extractFromStorage(ItemStack stack, boolean simulate) {
		int extracted = simulate
				? InventoryHelper.simulateExtractExact(storageWrapper.getInventoryHandler(), ItemVariant.of(stack), stack.getCount())
				: InventoryHelper.extract(storageWrapper.getInventoryHandler(), ItemVariant.of(stack), stack.getCount());
		return extracted == 0 ? ItemStack.EMPTY : stack.copyWithCount(extracted);
	}
}

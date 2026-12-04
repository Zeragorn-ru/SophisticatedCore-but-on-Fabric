package net.p3pp3rf1y.sophisticatedcore.crafting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class CustomShapelessRecipe implements CraftingRecipe {
	final String group;
	final CraftingBookCategory category;
	final ItemStackTemplate result;
	final List<Ingredient> ingredients;
	@Nullable
	private PlacementInfo placementInfo;
	private final boolean isSimple;

	public CustomShapelessRecipe(String group, CraftingBookCategory category, ItemStackTemplate result, List<Ingredient> ingredients) {
		this.group = group;
		this.category = category;
		this.result = result;
		this.ingredients = ingredients;
		isSimple = ingredients.stream().noneMatch(Ingredient::requiresTesting);
	}

	public String group() {
		return group;
	}

	public CraftingBookCategory category() {
		return category;
	}

	public PlacementInfo placementInfo() {
		if (placementInfo == null) {
			placementInfo = PlacementInfo.create(ingredients);
		}

		return placementInfo;
	}

	public ItemStackTemplate result() {
		return result;
	}

	public boolean matches(CraftingInput craftingInput, Level level) {
		if (craftingInput.ingredientCount() != ingredients.size()) {
			return false;
		} else if (!isSimple) {
			ArrayList<ItemStack> nonEmptyItems = new ArrayList<>(craftingInput.ingredientCount());

			for (ItemStack item : craftingInput.items()) {
				if (!item.isEmpty()) {
					nonEmptyItems.add(item);
				}
			}

			return canMatchAll(nonEmptyItems, ingredients);
		} else {
			return craftingInput.size() == 1 && ingredients.size() == 1
					? ingredients.getFirst().test(craftingInput.getItem(0))
					: craftingInput.stackedContents().canCraft(this, null);
		}
	}

	public List<Ingredient> getIngredients() {
		return ingredients;
	}

	public ItemStack assemble(CraftingInput craftingInput) {
		return result.create();
	}

	public List<RecipeDisplay> display() {
		return List.of(new ShapelessCraftingRecipeDisplay(ingredients.stream().map(Ingredient::display).toList(), new SlotDisplay.ItemStackSlotDisplay(result),
				new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
	}

	private static boolean canMatchAll(List<ItemStack> items, List<Ingredient> tests) {
		if (items.size() != tests.size()) {
			return false;
		}
		int[] assigned = new int[tests.size()];
		java.util.Arrays.fill(assigned, -1);
		for (int i = 0; i < items.size(); i++) {
			if (!tryAssign(i, items, tests, assigned, new boolean[tests.size()])) {
				return false;
			}
		}
		return true;
	}

	private static boolean tryAssign(int item, List<ItemStack> items, List<Ingredient> tests, int[] assigned, boolean[] visited) {
		for (int t = 0; t < tests.size(); t++) {
			if (!visited[t] && tests.get(t).test(items.get(item))) {
				visited[t] = true;
				if (assigned[t] < 0 || tryAssign(assigned[t], items, tests, assigned, visited)) {
					assigned[t] = item;
					return true;
				}
			}
		}
		return false;
	}
}

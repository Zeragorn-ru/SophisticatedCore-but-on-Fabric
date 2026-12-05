package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.emi;

import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.ClientRecipeHelper;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.RecipeViewerRecipeHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class EmiClientRecipeHelper {
	private EmiClientRecipeHelper() {
	}

	/**
	 * Wraps a synthetic (display only) shaped crafting recipe into an EMI crafting recipe with the grid padded to 3 columns.
	 */
	public static EmiCraftingRecipe wrapSyntheticShapedRecipe(Identifier id, CraftingRecipe recipe) {
		ShapedRecipe shaped = RecipeViewerRecipeHelper.getShapedRecipe(recipe)
				.orElseThrow(() -> new IllegalArgumentException("Recipe " + id + " is not shaped"));
		int width = shaped.getWidth();
		List<Optional<Ingredient>> ingredients = shaped.getIngredients();
		List<EmiIngredient> inputs = new ArrayList<>();
		for (int i = 0; i < ingredients.size(); i++) {
			inputs.add(ingredients.get(i).map(EmiIngredient::of).orElse(EmiStack.EMPTY));
			if ((i + 1) % width == 0) {
				for (int column = width; column < 3; column++) {
					inputs.add(EmiStack.EMPTY);
				}
			}
		}
		// EMI expects synthetic recipe ids to start the path with a slash
		Identifier syntheticId = id.withPath(path -> path.startsWith("/") ? path : "/" + path);
		return new EmiCraftingRecipe(inputs, EmiStack.of(ClientRecipeHelper.getResultItem(recipe)), syntheticId, false);
	}
}

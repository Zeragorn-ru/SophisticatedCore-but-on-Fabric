package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.emi;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.CoreRecipeViewerDisplays;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.IRecipeViewerDisplayCatalog;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.RecipeViewerDisplayCatalog;

@SuppressWarnings("unused")
public class CoreEmiPlugin implements EmiPlugin {
	@Override
	public void register(EmiRegistry registry) {
		IRecipeViewerDisplayCatalog catalog = new RecipeViewerDisplayCatalog();
		CoreRecipeViewerDisplays.register(catalog);
		catalog.getCraftingRecipes().forEach(recipeHolder -> registry.addRecipe(
				EmiClientRecipeHelper.wrapSyntheticShapedRecipe(recipeHolder.id().identifier(), recipeHolder.value())));
	}
}

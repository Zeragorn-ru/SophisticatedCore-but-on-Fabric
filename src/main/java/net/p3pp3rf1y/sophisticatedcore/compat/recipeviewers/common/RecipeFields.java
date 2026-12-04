package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common;

import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Reads private fields of vanilla crafting recipes that the NeoForge build exposed through access transformers.
 */
public final class RecipeFields {
	private RecipeFields() {
	}

	// TODO(port: classtweaker): replace reflection with access widener entries for ShapedRecipe/ShapelessRecipe fields
	public static ItemStackTemplate shapedResult(ShapedRecipe recipe) {
		return read(ShapedRecipe.class, recipe, "result");
	}

	public static ShapedRecipePattern shapedPattern(ShapedRecipe recipe) {
		return read(ShapedRecipe.class, recipe, "pattern");
	}

	public static ItemStackTemplate shapelessResult(ShapelessRecipe recipe) {
		return read(ShapelessRecipe.class, recipe, "result");
	}

	public static List<Ingredient> shapelessIngredients(ShapelessRecipe recipe) {
		return read(ShapelessRecipe.class, recipe, "ingredients");
	}

	private static <T> T read(Class<?> owner, Object instance, String fieldName) {
		try {
			Field field = owner.getDeclaredField(fieldName);
			field.setAccessible(true);
			@SuppressWarnings("unchecked")
			T value = (T) field.get(instance);
			return value;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Unable to read " + owner.getName() + "." + fieldName, e);
		}
	}
}

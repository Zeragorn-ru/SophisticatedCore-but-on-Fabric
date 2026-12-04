package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.stream.Stream;

/**
 * Replacement for NeoForge's DataComponentIngredient / CompoundIngredient / CustomDisplayIngredient.
 * Vanilla Ingredient is final and cannot carry data component matching, so for now these only match by item.
 */
public final class ComponentIngredients {
	private ComponentIngredients() {
	}

	// TODO(port): component-matching ingredient (NeoForge DataComponentIngredient). Matches by item only for now.
	public static Ingredient of(ItemStack stack) {
		return Ingredient.of(stack.getItem());
	}

	// TODO(port): compound component-matching ingredient (NeoForge CompoundIngredient). Matches by item only for now.
	public static Ingredient ofAny(List<ItemStack> stacks) {
		return Ingredient.of(stacks.stream().map(ItemStack::getItem));
	}

	public static Ingredient empty() {
		return Ingredient.of(Stream.empty());
	}
}

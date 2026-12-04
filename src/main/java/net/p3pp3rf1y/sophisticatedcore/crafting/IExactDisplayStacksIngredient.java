package net.p3pp3rf1y.sophisticatedcore.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public interface IExactDisplayStacksIngredient extends CustomIngredient {
	List<ItemStack> getExactDisplayStacks();
}

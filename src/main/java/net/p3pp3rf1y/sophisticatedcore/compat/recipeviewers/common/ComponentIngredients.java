package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderSet;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.minecraft.world.item.crafting.Ingredient;

import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Optional;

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

	// Vanilla refuses to construct an Ingredient from an empty direct set (or air). This placeholder reports itself as a (never bound)
	// tag to pass that check while being backed by an empty list, so items()/isEmpty() work for the display code.
	public static Ingredient empty() {
		return EMPTY;
	}

	private static final Ingredient EMPTY = Ingredient.of(new EmptyTagLikeHolderSet());

	private static class EmptyTagLikeHolderSet extends HolderSet.ListBacked<Item> {
		private static final TagKey<Item> KEY = TagKey.create(Registries.ITEM, SophisticatedCore.getIdentifier("empty_display"));

		@Override
		protected List<Holder<Item>> contents() {
			return List.of();
		}

		@Override
		public boolean isBound() {
			return true;
		}

		@Override
		public Either<TagKey<Item>, List<Holder<Item>>> unwrap() {
			return Either.left(KEY);
		}

		@Override
		public Optional<TagKey<Item>> unwrapKey() {
			return Optional.of(KEY);
		}

		@Override
		public boolean contains(Holder<Item> holder) {
			return false;
		}
	}
}

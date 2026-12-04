package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common;

import com.google.common.collect.Lists;
import com.mojang.serialization.DataResult;
import it.unimi.dsi.fastutil.chars.CharArraySet;
import it.unimi.dsi.fastutil.chars.CharSet;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.ItemLike;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public abstract class ShapedRecipeDisplayBuilder<R> implements IRecipeDisplayBuilder {
	protected final List<String> rows = Lists.newArrayList();
	protected int width;
	protected int height;

	public ShapedRecipeDisplayBuilder<R> pattern(String patternRow) {
		if (!rows.isEmpty() && patternRow.length() != rows.getFirst().length()) {
			throw new IllegalArgumentException("Pattern must be the same width on every line!");
		} else {
			rows.add(patternRow);
			return this;
		}
	}

	public abstract ShapedRecipeDisplayBuilder<R> define(Character symbol, TagKey<Item> tag);

	public abstract ShapedRecipeDisplayBuilder<R> define(Character symbol, ItemLike item);

	public abstract ShapedRecipeDisplayBuilder<R> define(Character symbol, ItemStack itemStack);

	public abstract ShapedRecipeDisplayBuilder<R> define(Character symbol, List<ItemStack> itemStacks);

	public abstract ShapedRecipeDisplayBuilder<R> define(HolderSet<Item> items);

	public abstract ShapedRecipeDisplayBuilder<R> define(ItemStack itemStack);

	protected abstract ShapedRecipeDisplayBuilder<R> defineDisplayStacks(List<ItemStack> itemStacks);

	private boolean tryDefineDisplayStacks(Ingredient ingredient) {
		List<ItemStack> displayStacks = ingredient.display().resolveForStacks(RecipeHelper.getContextMap());
		if (displayStacks.isEmpty()) {
			return false;
		}

		defineDisplayStacks(displayStacks);
		return true;
	}

	public ShapedRecipeDisplayBuilder<R> define(Ingredient ingredient) {
		// TODO(port): custom ingredient displays (NeoForge CustomDisplayIngredient) are not kept, item list is used instead
		define(HolderSet.direct(ingredient.items().toList()));
		return this;
	}

	public ShapedRecipeDisplayBuilder<R> defineIngredients(List<Optional<Ingredient>> ingredients) {
		ingredients.forEach(i -> i.ifPresentOrElse(this::define, () -> define(HolderSet.empty())));
		return this;
	}

	public abstract ShapedRecipeDisplayBuilder<R> setDimensions(int width, int height);

	// copy of vanilla ShapedRecipePattern.shrink, which is not public in 26.2: trims empty rows and columns
	protected static String[] shrink(List<String> rows) {
		int minX = Integer.MAX_VALUE;
		int maxX = -1;
		int minY = Integer.MAX_VALUE;
		int maxY = -1;
		for (int y = 0; y < rows.size(); y++) {
			String row = rows.get(y);
			for (int x = 0; x < row.length(); x++) {
				if (row.charAt(x) != ' ') {
					minX = Math.min(minX, x);
					maxX = Math.max(maxX, x);
					minY = Math.min(minY, y);
					maxY = Math.max(maxY, y);
				}
			}
		}
		if (maxX < 0) {
			return new String[0];
		}
		String[] result = new String[maxY - minY + 1];
		for (int y = minY; y <= maxY; y++) {
			StringBuilder line = new StringBuilder();
			String row = rows.get(y);
			for (int x = minX; x <= maxX; x++) {
				line.append(x < row.length() ? row.charAt(x) : ' ');
			}
			result[y - minY] = line.toString();
		}
		return result;
	}

	protected <D> DataResult<List<D>> unpack(Map<Character, D> key, D empty) {
		String[] astring = shrink(rows);
		width = astring[0].length();
		height = astring.length;
		List<D> list = new ArrayList<>(width * height);
		CharSet charset = new CharArraySet(key.keySet());

		for (String s : astring) {
			for (int k = 0; k < s.length(); k++) {
				char c = s.charAt(k);
				if (c == ' ') {
					list.add(empty);
				} else {
					D displayIngredient = key.get(c);
					if (displayIngredient == null) {
						return DataResult.error(() -> "Pattern references symbol '" + c + "' but it's not defined in the key");
					}

					list.add(displayIngredient);
				}

				charset.remove(c);
			}
		}

		return !charset.isEmpty() ? DataResult.error(() -> "Key defines symbols that aren't used in pattern: " + charset) : DataResult.success(list);
	}
}

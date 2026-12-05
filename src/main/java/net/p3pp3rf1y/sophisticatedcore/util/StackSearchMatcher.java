package net.p3pp3rf1y.sophisticatedcore.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The storage search box matcher: space separated terms, "@mod", "#tooltip text" or plain name text, all of which have to match. */
public final class StackSearchMatcher {
	private StackSearchMatcher() {
	}

	/**
	 * @param tooltipProvider supplies tooltip lines for a stack (client: with the client's tooltip context, server: built from the player)
	 * @param matchRegistryPath also match plain terms against the item's registry path (server side, where the display name can differ from the client's language)
	 */
	public static Predicate<ItemStack> create(String searchPhrase, Function<ItemStack, List<Component>> tooltipProvider, boolean matchRegistryPath) {
		if (searchPhrase.trim().isEmpty()) {
			return stack -> true;
		}
		List<Predicate<ItemStack>> filters = new ArrayList<>();
		for (String searchTerm : searchPhrase.trim().split(" ")) {
			if (searchTerm.startsWith("@")) {
				String modName = searchTerm.substring(1).toLowerCase();
				filters.add(stack -> modName.isEmpty() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().contains(modName));
			} else if (searchTerm.startsWith("#")) {
				String tooltipKeyword = searchTerm.substring(1).toLowerCase();
				filters.add(stack -> tooltipProvider.apply(stack).stream().anyMatch(line -> line.getString().toLowerCase().contains(tooltipKeyword)));
			} else {
				String lowerTerm = searchTerm.toLowerCase();
				filters.add(stack -> stack.getHoverName().getString().toLowerCase().contains(lowerTerm)
						|| (matchRegistryPath && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains(lowerTerm)));
			}
		}
		return stack -> !stack.isEmpty() && filters.stream().allMatch(f -> f.test(stack));
	}
}

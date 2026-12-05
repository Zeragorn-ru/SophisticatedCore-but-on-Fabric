package net.p3pp3rf1y.sophisticatedcore;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Set;

import static org.junit.jupiter.api.AssertionFailureBuilder.assertionFailure;

public class HelperAssertions {
	public static void assertStackEquals(ItemStack expected, ItemStack actual, Object message) {
		if (!ItemStack.matches(expected, actual)) {
			assertionFailure().message(message).expected(expected).actual(actual).buildAndThrow();
		}
	}

	/**
	 * Holder.Reference#bindTags is package private; bootstrapped registries have no bound tags, so tag lookups need an empty binding.
	 */
	public static void bindEmptyTags(Holder.Reference<?> holder) {
		try {
			Method bindTags = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
			bindTags.setAccessible(true);
			bindTags.invoke(holder, Set.of());
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}

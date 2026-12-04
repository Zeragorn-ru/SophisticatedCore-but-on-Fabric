package net.p3pp3rf1y.sophisticatedcore.init;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Fabric replacement for NeoForge DeferredRegister. Objects are registered eagerly and the returned Supplier hands back the registered instance,
 * so existing call sites using {@code .get()} keep compiling.
 */
public final class ModRegistration {
	private ModRegistration() {
	}

	public static <V, T extends V> Supplier<T> register(Registry<V> registry, String name, Supplier<T> factory) {
		Identifier id = SophisticatedCore.getIdentifier(name);
		T value = Registry.register(registry, id, factory.get());
		return () -> value;
	}

	public static <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SophisticatedCore.getIdentifier(name));
		T value = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
		return () -> value;
	}
}

package net.p3pp3rf1y.sophisticatedcore.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.Config;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.EnderLinkerItem;

import java.util.function.Supplier;

public final class ModItems {
	// EnderLinkerItem sets its own id in its constructor, so it is registered by identifier rather than through registerItem.
	public static final Supplier<EnderLinkerItem> ENDER_LINKER = ModRegistration.register(BuiltInRegistries.ITEM, "ender_linker", EnderLinkerItem::new);

	public static final Supplier<CreativeModeTab> CREATIVE_TAB = ModRegistration.register(BuiltInRegistries.CREATIVE_MODE_TAB, "main",
			() -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0).icon(() -> new ItemStack(ModFluids.XP_BUCKET.get())).title(Component.translatable("itemGroup.sophisticatedcore"))
					.displayItems((featureFlags, output) -> {
						output.accept(new ItemStack(ModFluids.XP_BUCKET.get()));
						if (Config.COMMON.enabledItems.isItemEnabled(ENDER_LINKER.get())
								&& (isModLoaded("sophisticatedbackpacks") || isModLoaded("sophisticatedstorage"))) {
							output.accept(new ItemStack(ENDER_LINKER.get()));
						}
					}).build());

	private ModItems() {
	}

	private static boolean isModLoaded(String modId) {
		return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(modId);
	}

	/**
	 * Items and the creative tab are registered eagerly in static init; this method forces class initialization from the mod entrypoint.
	 */
	public static void register() {
		// no-op, see class javadoc
	}
}

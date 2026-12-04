package net.p3pp3rf1y.sophisticatedcore.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.p3pp3rf1y.sophisticatedcore.crafting.EnderLinkerClearRecipe;
import net.p3pp3rf1y.sophisticatedcore.crafting.EnderLinkerEndpointRecipe;
import net.p3pp3rf1y.sophisticatedcore.crafting.UpgradeClearRecipe;
import net.p3pp3rf1y.sophisticatedcore.crafting.UpgradeNextTierRecipe;

import java.util.function.Supplier;

public class ModRecipes {
	private ModRecipes() {
	}

	public static final Supplier<RecipeSerializer<UpgradeNextTierRecipe>> UPGRADE_NEXT_TIER_SERIALIZER = ModRegistration.register(
			BuiltInRegistries.RECIPE_SERIALIZER, "upgrade_next_tier", () -> UpgradeNextTierRecipe.SERIALIZER);
	public static final Supplier<RecipeSerializer<UpgradeClearRecipe>> UPGRADE_CLEAR_SERIALIZER = ModRegistration.register(
			BuiltInRegistries.RECIPE_SERIALIZER, "upgrade_clear", () -> UpgradeClearRecipe.SERIALIZER);
	public static final Supplier<RecipeSerializer<EnderLinkerEndpointRecipe>> ENDER_LINKER_ENDPOINT_SERIALIZER = ModRegistration.register(
			BuiltInRegistries.RECIPE_SERIALIZER, "ender_linker_endpoint", () -> EnderLinkerEndpointRecipe.SERIALIZER);
	public static final Supplier<RecipeSerializer<EnderLinkerClearRecipe>> ENDER_LINKER_CLEAR_SERIALIZER = ModRegistration.register(
			BuiltInRegistries.RECIPE_SERIALIZER, "ender_linker_clear", () -> EnderLinkerClearRecipe.SERIALIZER);

	// TODO(port): recipe conditions (ItemEnabledCondition / ICondition codecs) were a NeoForge CONDITION_CODECS registry. Not ported; needs
	// Fabric resource conditions (net.fabricmc.fabric.api.resource.conditions.v1) once ItemEnabledCondition is rewritten.

	public static void registerHandlers() {
		// registered eagerly in static init
	}
}

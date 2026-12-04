package net.p3pp3rf1y.sophisticatedcore.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.function.Supplier;

public class ModFluids {
	private ModFluids() {
	}

	public static final Identifier EXPERIENCE_TAG_NAME = Identifier.fromNamespaceAndPath("c", "experience");

	public static final TagKey<Fluid> EXPERIENCE_TAG = TagKey.create(Registries.FLUID, EXPERIENCE_TAG_NAME);

	// TODO(port): XP fluid was a NeoForge BaseFlowingFluid with a FluidType. Not ported yet: these are placeholders pointing at EMPTY and nothing is registered.
	// Needs a vanilla FlowingFluid implementation plus Fabric FluidRenderHandler / FluidVariantAttributes registration.
	public static final Supplier<Fluid> XP_STILL = () -> Fluids.EMPTY;
	public static final Supplier<Fluid> XP_FLOWING = () -> Fluids.EMPTY;

	public static final Supplier<Item> XP_BUCKET = ModRegistration.registerItem("xp_bucket", properties -> new BucketItem(Fluids.EMPTY, properties.stacksTo(1)));

	public static void registerHandlers() {
		// registered eagerly in static init
	}
}

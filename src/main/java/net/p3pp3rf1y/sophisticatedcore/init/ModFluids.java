package net.p3pp3rf1y.sophisticatedcore.init;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.EmptyItemFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.fluid.XpFluid;

import java.util.function.Supplier;

public class ModFluids {
	private ModFluids() {
	}

	public static final Identifier EXPERIENCE_TAG_NAME = Identifier.fromNamespaceAndPath("c", "experience");

	public static final TagKey<Fluid> EXPERIENCE_TAG = TagKey.create(Registries.FLUID, EXPERIENCE_TAG_NAME);

	public static final Supplier<XpFluid> XP_STILL = ModRegistration.register(BuiltInRegistries.FLUID, "xp_still", XpFluid.Source::new);
	public static final Supplier<XpFluid> XP_FLOWING = ModRegistration.register(BuiltInRegistries.FLUID, "xp_flowing", XpFluid.Flowing::new);

	public static final Supplier<Item> XP_BUCKET = ModRegistration.registerItem("xp_bucket", properties -> new BucketItem(XP_STILL.get(), properties.stacksTo(1)));

	public static void registerHandlers() {
		// fluids and bucket are registered eagerly in static init; this wires up the attributes and bucket storage
		FluidVariantAttributeHandler attributes = new FluidVariantAttributeHandler() {
			@Override
			public Component getName(FluidVariant fluidVariant) {
				return Component.translatable("fluid_type.sophisticatedcore.experience");
			}

			@Override
			public int getLightEmission(FluidVariant variant) {
				return 10;
			}

			@Override
			public int getViscosity(FluidVariant variant, Level level) {
				return 1500;
			}
		};
		FluidVariantAttributes.register(XP_STILL.get(), attributes);
		FluidVariantAttributes.register(XP_FLOWING.get(), attributes);

		FluidStorage.combinedItemApiProvider(XP_BUCKET.get()).register(ctx -> new FullItemFluidStorage(ctx, Items.BUCKET, FluidVariant.of(XP_STILL.get()), FluidConstants.BUCKET));
		FluidStorage.combinedItemApiProvider(Items.BUCKET).register(ctx -> new EmptyItemFluidStorage(ctx, XP_BUCKET.get(), XP_STILL.get(), FluidConstants.BUCKET));
	}
}

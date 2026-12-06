package net.p3pp3rf1y.sophisticatedcore.util;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.TranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;

public class FluidTooltipHelper {
	private static final String STORAGE_TOOLTIP_PREFIX = TranslationHelper.INSTANCE.translItemTooltip("storage");

	// Fabric amounts are droplets (BUCKET = 81000); XP helpers work in millibuckets (NeoForge units).
	// Matches TankContainerHandler.MILLIBUCKET: an XP bottle is experienceToLiquid(8) mB, same as NeoForge 1.21.x.
	private static final long DROPLETS_PER_MILLIBUCKET = FluidConstants.BUCKET / 1000;

	private FluidTooltipHelper() {
	}

	public static boolean isExperience(ResourceAmount<FluidVariant> fluid) {
		return !fluid.resource().isBlank() && fluid.resource().getFluid().builtInRegistryHolder().is(ModFluids.EXPERIENCE_TAG);
	}

	public static String formatAmount(ResourceAmount<FluidVariant> fluid, long amount) {
		return isExperience(fluid)
				? String.format("%.1f", XpHelper.getLevelsForExperience((int) XpHelper.liquidToExperience((int) (amount / DROPLETS_PER_MILLIBUCKET))))
				: String.format("%,d", amount);
	}

	public static MutableComponent getContentsTooltip(ResourceAmount<FluidVariant> fluid, long capacity) {
		return TranslationHelper.INSTANCE.translUpgrade("tank." + (isExperience(fluid) ? "xp_contents_tooltip" : "contents_tooltip"),
				formatAmount(fluid, fluid.amount()), formatAmount(fluid, capacity));
	}

	public static MutableComponent getFluidTooltip(ResourceAmount<FluidVariant> fluid) {
		return getFluidTooltip(fluid, STORAGE_TOOLTIP_PREFIX + ".fluid");
	}

	public static MutableComponent getFluidTooltip(ResourceAmount<FluidVariant> fluid, String fluidTranslation) {
		return Component.translatable(isExperience(fluid) ? STORAGE_TOOLTIP_PREFIX + ".fluid_xp" : fluidTranslation,
				Component.literal(isExperience(fluid) ? formatAmount(fluid, fluid.amount()) : CountAbbreviator.abbreviate((int) fluid.amount()))
						.withStyle(ChatFormatting.GRAY),
				FluidVariantAttributes.getName(fluid.resource()).copy().withStyle(ChatFormatting.BLUE)).withStyle(ChatFormatting.GRAY);
	}

	public static MutableComponent getFluidTooltip(ResourceAmount<FluidVariant> fluid, long capacity) {
		return Component.translatable(STORAGE_TOOLTIP_PREFIX + (isExperience(fluid) ? ".fluid_xp_with_capacity" : ".fluid_with_capacity"),
				formatAmount(fluid, fluid.amount()), formatAmount(fluid, capacity),
				FluidVariantAttributes.getName(fluid.resource()).copy().withStyle(ChatFormatting.BLUE)).withStyle(ChatFormatting.GRAY);
	}
}

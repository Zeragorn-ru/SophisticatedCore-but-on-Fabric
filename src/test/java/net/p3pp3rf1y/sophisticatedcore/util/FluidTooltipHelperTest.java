package net.p3pp3rf1y.sophisticatedcore.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.material.Fluid;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.minecraft.core.Holder;
import org.mockito.MockedStatic;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FluidTooltipHelperTest {
	private Locale previousLocale;
	private MockedStatic<FluidVariantAttributes> attributes;

	@BeforeEach
	void useEnglishFormatting() {
		previousLocale = Locale.getDefault();
		Locale.setDefault(Locale.US);
		attributes = mockStatic(FluidVariantAttributes.class);
		attributes.when(() -> FluidVariantAttributes.getName(any(FluidVariant.class))).thenReturn(Component.translatable("fluid.test.contents"));
	}

	@AfterEach
	void restoreLocale() {
		attributes.close();
		Locale.setDefault(previousLocale);
	}

	@Test
	void getContentsTooltipGroupsFluidAmountAndCapacity() {
		ResourceAmount<FluidVariant> fluid = fluid(1_234_567, false);

		Component result = FluidTooltipHelper.getContentsTooltip(fluid, 2_000_000);

		TranslatableContents gauge = contents(result);
		assertEquals("gui.sophisticatedcore.upgrades.tank.contents_tooltip", gauge.getKey());
		assertArrayEquals(new Object[]{"1,234,567", "2,000,000"}, gauge.getArgs());
	}

	@Test
	void getFluidTooltipUsesCustomTranslationWithAbbreviatedAmountAndColors() {
		ResourceAmount<FluidVariant> fluid = fluid(1_234_567, false);

		Component result = FluidTooltipHelper.getFluidTooltip(fluid, "custom.fluid");

		TranslatableContents item = contents(result);
		assertEquals("custom.fluid", item.getKey());
		Component amount = assertInstanceOf(Component.class, item.getArgs()[0]);
		assertEquals("1.23m", amount.getString());
		assertEquals(Component.literal("").withStyle(ChatFormatting.GRAY).getStyle().getColor(), amount.getStyle().getColor());
		Component name = assertInstanceOf(Component.class, item.getArgs()[1]);
		assertEquals("fluid.test.contents", contents(name).getKey());
		assertEquals(Component.literal("").withStyle(ChatFormatting.BLUE).getStyle().getColor(), name.getStyle().getColor());
	}

	@Test
	void getFluidTooltipGroupsFluidAmountAndCapacity() {
		ResourceAmount<FluidVariant> fluid = fluid(1_234_567, false);

		Component result = FluidTooltipHelper.getFluidTooltip(fluid, 2_000_000);

		TranslatableContents withCapacity = contents(result);
		assertEquals("item.sophisticatedcore.storage.tooltip.fluid_with_capacity", withCapacity.getKey());
		assertEquals("1,234,567", withCapacity.getArgs()[0]);
		assertEquals("2,000,000", withCapacity.getArgs()[1]);
		Component name = assertInstanceOf(Component.class, withCapacity.getArgs()[2]);
		assertEquals("fluid.test.contents", contents(name).getKey());
		assertEquals(Component.literal("").withStyle(ChatFormatting.BLUE).getStyle().getColor(), name.getStyle().getColor());
	}

	@Test
	void getContentsTooltipUsesExperienceLevelsForAmountAndCapacity() {
		ResourceAmount<FluidVariant> fluid = fluid(6_300, true);

		Component result = FluidTooltipHelper.getContentsTooltip(fluid, 27_900 * 81L);

		TranslatableContents gauge = contents(result);
		assertEquals("gui.sophisticatedcore.upgrades.tank.xp_contents_tooltip", gauge.getKey());
		assertArrayEquals(new Object[]{"15.0", "30.0"}, gauge.getArgs());
	}

	@Test
	void getFluidTooltipUsesExperienceLevelsInsteadOfCustomMillibucketTranslation() {
		ResourceAmount<FluidVariant> fluid = fluid(6_300, true);

		Component result = FluidTooltipHelper.getFluidTooltip(fluid, "custom.fluid");

		TranslatableContents item = contents(result);
		assertEquals("item.sophisticatedcore.storage.tooltip.fluid_xp", item.getKey());
		assertEquals("15.0", assertInstanceOf(Component.class, item.getArgs()[0]).getString());
	}

	@Test
	void getFluidTooltipUsesExperienceLevelsForAmountAndCapacity() {
		ResourceAmount<FluidVariant> fluid = fluid(6_300, true);

		Component result = FluidTooltipHelper.getFluidTooltip(fluid, 27_900 * 81L);

		TranslatableContents withCapacity = contents(result);
		assertEquals("item.sophisticatedcore.storage.tooltip.fluid_xp_with_capacity", withCapacity.getKey());
		assertEquals("15.0", withCapacity.getArgs()[0]);
		assertEquals("30.0", withCapacity.getArgs()[1]);
	}

	@Test
	void getContentsTooltipFormatsEmptyFluidInMillibuckets() {
		int capacity = 27_900;

		Component result = FluidTooltipHelper.getContentsTooltip(new ResourceAmount<>(FluidVariant.blank(), 0), capacity);

		assertArrayEquals(new Object[]{"0", "27,900"}, contents(result).getArgs());
	}

	@SuppressWarnings("unchecked")
	private static ResourceAmount<FluidVariant> fluid(int amount, boolean experience) {
		FluidVariant variant = mock(FluidVariant.class);
		Fluid fluid = mock(Fluid.class);
		Holder.Reference<Fluid> holder = mock(Holder.Reference.class);
		when(variant.isBlank()).thenReturn(false);
		when(variant.getFluid()).thenReturn(fluid);
		when(fluid.builtInRegistryHolder()).thenReturn(holder);
		when(holder.is(ModFluids.EXPERIENCE_TAG)).thenReturn(experience);
		// experience amounts in the original test are millibuckets; Fabric amounts are droplets (81 per millibucket)
		return new ResourceAmount<>(variant, experience ? amount * 81L : amount);
	}

	private static TranslatableContents contents(Component component) {
		return assertInstanceOf(TranslatableContents.class, component.getContents());
	}
}

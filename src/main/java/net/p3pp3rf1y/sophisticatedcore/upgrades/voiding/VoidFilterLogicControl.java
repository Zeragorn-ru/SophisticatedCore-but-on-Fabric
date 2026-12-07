package net.p3pp3rf1y.sophisticatedcore.upgrades.voiding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.FluidState;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicControl;
import net.p3pp3rf1y.sophisticatedcore.upgrades.PrimaryMatch;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.FluidFilterContainer;

import java.util.List;

import static net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicControlBase.MatchButton.*;

public class VoidFilterLogicControl extends FilterLogicControl<FilterLogic, FilterLogicContainer<FilterLogic>> {
	private final FluidFilterContainer fluidFilterContainer;

	private VoidFilterLogicControl(StorageScreenBase<?> screen, Position position, FilterLogicContainer<FilterLogic> filterLogicContainer,
			FluidFilterContainer fluidFilterContainer, int slotsPerRow, MatchButton... showMatchButtons) {
		super(screen, position, filterLogicContainer, slotsPerRow, showMatchButtons);
		this.fluidFilterContainer = fluidFilterContainer;
	}

	@Override
	protected void extractWidget(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
		super.extractWidget(guiGraphics, mouseX, mouseY, partialTicks);
		if (container.getPrimaryMatch() == PrimaryMatch.TAGS) {
			return;
		}

		for (int slot = 0; slot < fluidFilterContainer.getNumberOfFluidFilters(); slot++) {
			ResourceAmount<FluidVariant> fluid = fluidFilterContainer.getFluid(slot);
			if (!fluid.resource().isBlank()) {
				FluidState fluidState = fluid.resource().getFluid().defaultFluidState();
				FluidModel fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
				TextureAtlasSprite still = fluidModel.stillMaterial().sprite();
				// Tint from the fluid model's tint source (Fabric mixins register custom fluid models there). Biome-dependent
				// tints (water) resolve to -1 without world context, same as NeoForge's FluidTintSource.colorAsStack in UI.
				int color = fluidModel.tintSource() != null ? fluidModel.tintSource().color(fluidState.createLegacyBlock()) : -1;
				int slotX = x + slot % slotsPerRow * 18 + 1;
				int slotY = y + slotsTopYOffset + slot / slotsPerRow * 18 + 1;
				GuiHelper.renderTiledSprite(guiGraphics, still, color, slotX, slotY, 16);
			}
		}
	}

	@Override
	public void extractTooltip(Screen screen, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		super.extractTooltip(screen, guiGraphics, mouseX, mouseY);
		int slot = getFilterSlot(mouseX, mouseY);
		if (slot >= 0) {
			ResourceAmount<FluidVariant> fluid = fluidFilterContainer.getFluid(slot);
			if (!fluid.resource().isBlank()) {
				GuiHelper.extractTooltip(screen, guiGraphics, List.of(FluidVariantAttributes.getName(fluid.resource())), mouseX, mouseY);
			}
		}
	}

	private int getFilterSlot(double mouseX, double mouseY) {
		if (container.getPrimaryMatch() == PrimaryMatch.TAGS || mouseX < x || mouseY < y + slotsTopYOffset) {
			return -1;
		}
		int column = (int) ((mouseX - x) / 18);
		int row = (int) ((mouseY - y - slotsTopYOffset) / 18);
		int slot = row * slotsPerRow + column;
		return column < 0 || column >= slotsPerRow || slot < 0 || slot >= fluidFilterContainer.getNumberOfFluidFilters() ? -1 : slot;
	}

	public static class Basic extends VoidFilterLogicControl {
		public Basic(StorageScreenBase<?> screen, Position position, FilterLogicContainer<FilterLogic> filterLogicContainer,
				FluidFilterContainer fluidFilterContainer, int slotsPerRow) {
			super(screen, position, filterLogicContainer, fluidFilterContainer, slotsPerRow, ALLOW_LIST);
		}
	}

	public static class Advanced extends VoidFilterLogicControl {
		public Advanced(StorageScreenBase<?> screen, Position position, FilterLogicContainer<FilterLogic> filterLogicContainer,
				FluidFilterContainer fluidFilterContainer, int slotsPerRow) {
			super(screen, position, filterLogicContainer, fluidFilterContainer, slotsPerRow, ALLOW_LIST, PRIMARY_MATCH, DURABILITY, NBT);
		}
	}
}

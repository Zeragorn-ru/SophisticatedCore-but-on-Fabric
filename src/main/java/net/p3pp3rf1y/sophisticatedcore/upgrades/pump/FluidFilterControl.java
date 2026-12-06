package net.p3pp3rf1y.sophisticatedcore.upgrades.pump;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.FluidState;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FluidFilterControl extends WidgetBase {
	private final FluidFilterContainer container;
	private final List<Position> slotTopLeftPositions = new ArrayList<>();

	protected FluidFilterControl(Position position, FluidFilterContainer container) {
		super(position, new Dimension(container.getNumberOfFluidFilters() * 18, 18));
		this.container = container;
		for (int i = 0; i < container.getNumberOfFluidFilters(); i++) {
			slotTopLeftPositions.add(new Position(x + i * 18 + 1, y + 1));
		}
	}

	@Override
	protected void extractBg(GuiGraphicsExtractor guiGraphics, Minecraft minecraft, int mouseX, int mouseY) {
		GuiHelper.renderSlotsBackground(guiGraphics, x, y, container.getNumberOfFluidFilters(), 1);
	}

	@Override
	protected void extractWidget(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
		for (int i = 0; i < container.getNumberOfFluidFilters(); i++) {
			ResourceAmount<FluidVariant> fluid = container.getFluid(i);
			if (!fluid.resource().isBlank()) {
				FluidState fluidState = fluid.resource().getFluid().defaultFluidState();
				FluidModel fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
				TextureAtlasSprite still = fluidModel.stillMaterial().sprite();
				// Tint from the fluid model's tint source (Fabric mixins register custom fluid models there). Biome-dependent
				// tints (water) resolve to -1 without world context, same as NeoForge's FluidTintSource.colorAsStack in UI.
				int color = fluidModel.tintSource() != null ? fluidModel.tintSource().color(fluidState.createLegacyBlock()) : -1;
				GuiHelper.renderTiledSprite(guiGraphics, still, color, x + i * 18 + 1, y + 1, 16);
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClicked) {
		double mouseX = event.x();
		double mouseY = event.y();
		if (!isMouseOver(mouseX, mouseY)) {
			return false;
		}

		getSlotClicked(mouseX, mouseY).ifPresent(container::slotClick);

		return true;
	}

	@Override
	public void extractTooltip(Screen screen, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		getSlotClicked(mouseX, mouseY).ifPresent(slot -> {
			ResourceAmount<FluidVariant> fluid = container.getFluid(slot);
			if (!fluid.resource().isBlank()) {
				GuiHelper.extractTooltip(screen, guiGraphics, List.of(FluidVariantAttributes.getName(fluid.resource())), mouseX, mouseY);
			}
		});
	}

	public List<Position> getSlotTopLeftPositions() {
		return slotTopLeftPositions;
	}

	private Optional<Integer> getSlotClicked(double mouseX, double mouseY) {
		if (mouseY < y + 1 || mouseY >= y + 17) {
			return Optional.empty();
		}
		int index = (int) ((mouseX - x) / 18);
		if (index < 0 || index >= container.getNumberOfFluidFilters()) {
			return Optional.empty();
		}
		return Optional.of(index);
	}

	@Override
	public void updateNarration(NarrationElementOutput narrationElementOutput) {
		// TODO narration
	}

	public void setFluid(int index, ResourceAmount<FluidVariant> fluid) {
		container.setFluid(index, fluid);
	}
}

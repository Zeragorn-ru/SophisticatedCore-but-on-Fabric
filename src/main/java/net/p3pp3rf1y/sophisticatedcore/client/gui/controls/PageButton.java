package net.p3pp3rf1y.sophisticatedcore.client.gui.controls;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

import java.util.function.IntConsumer;

/**
 * Small square button drawn with the shared small button background and a text glyph (for example "&lt;" or "&gt;")
 * instead of an icon.
 */
public class PageButton extends ButtonBase {
	private static final int SIZE = 12;

	private final String glyph;

	public PageButton(Position position, String glyph, IntConsumer onClick) {
		super(position, Dimension.SQUARE_12, onClick);
		this.glyph = glyph;
	}

	@Override
	protected void extractBg(GuiGraphicsExtractor guiGraphics, Minecraft minecraft, int mouseX, int mouseY) {
		if (isMouseOver(mouseX, mouseY)) {
			GuiHelper.blit(guiGraphics, x, y, GuiHelper.SMALL_BUTTON_HOVERED_BACKGROUND);
		} else {
			GuiHelper.blit(guiGraphics, x, y, GuiHelper.SMALL_BUTTON_BACKGROUND);
		}
	}

	@Override
	protected void extractWidget(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
		int textX = x + (SIZE - font.width(glyph)) / 2 + 1;
		int textY = y + (SIZE - font.lineHeight) / 2 + 1;
		guiGraphics.text(font, glyph, textX, textY, ARGB.opaque(0xFF404040), false);
	}
}

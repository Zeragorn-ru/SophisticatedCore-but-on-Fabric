package net.p3pp3rf1y.sophisticatedcore.client.gui.controls;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.Optional;
import java.util.function.Predicate;

public class InventoryScrollPanel extends AbstractScrollArea {
	private static final int TOP_Y_OFFSET = 1;
	private static boolean restrictScrollToScrollbar = false;

	public static void setRestrictScrollToScrollbar(boolean restrictScrollToScrollbar) {
		InventoryScrollPanel.restrictScrollToScrollbar = restrictScrollToScrollbar;
	}

	private final IInventoryScreen screen;
	private final int firstSlotIndex;
	private final int numberOfSlots;
	private final int slotsInARow;

	public InventoryScrollPanel(Minecraft client, IInventoryScreen screen, int firstSlotIndex, int numberOfSlots, int slotsInARow, int height, int top,
			int left) {
		// TODO(port): client is unused now that NeoForge ScrollPanel is replaced by AbstractScrollArea
		super(left, top, slotsInARow * 18 + 6, height, Component.empty(), AbstractScrollArea.defaultSettings(18));
		this.screen = screen;
		this.firstSlotIndex = firstSlotIndex;
		this.numberOfSlots = numberOfSlots;
		this.slotsInARow = slotsInARow;
	}

	@Override
	protected double scrollRate() {
		return 18;
	}

	@Override
	protected int contentHeight() {
		int rows = numberOfSlots / slotsInARow + (numberOfSlots % slotsInARow > 0 ? 1 : 0);
		return rows * 18;
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
		guiGraphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
		screen.drawSlotBg(guiGraphics, screen.getVisibleSlotsCount());
		Matrix3x2fStack pose = guiGraphics.pose();
		pose.pushMatrix();
		pose.translate(screen.getLeftX(), screen.getTopY());

		screen.extractStorageInventorySlots(guiGraphics, mouseX, mouseY, isMouseOver(mouseX, mouseY));

		pose.popMatrix();
		guiGraphics.disableScissor();
		extractScrollbar(guiGraphics, mouseX, mouseY);
	}

	public Optional<Slot> getHoveredSlot(double mouseX, double mouseY) {
		if (!isMouseOver(mouseX, mouseY)) {
			return Optional.empty();
		}
		for (int slotIndex = firstSlotIndex; slotIndex < firstSlotIndex + numberOfSlots; slotIndex++) {
			Slot slot = screen.getSlot(slotIndex);
			if (screen.isMouseOverSlot(slot, mouseX, mouseY) && slot.isActive()) {
				return Optional.of(slot);
			}
		}
		return Optional.empty();
	}

	public interface IInventoryScreen {
		void extractStorageInventorySlots(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean canShowHover);

		boolean isMouseOverSlot(Slot slot, double mouseX, double mouseY);

		void drawSlotBg(GuiGraphicsExtractor guiGraphics, int visibleSlotsCount);

		int getTopY();

		int getLeftX();

		Slot getSlot(int slotIndex);

		Predicate<ItemStack> getStackFilter();

		default int getVisibleSlotsCount() {
			return 0;
		}

		default void setVisibleSlotsCount(int visibleSlotsCount) {
			// noop
		}
	}

	@Override
	public NarrationPriority narrationPriority() {
		return NarrationPriority.NONE;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
		// noop
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (restrictScrollToScrollbar && getHoveredSlot(mouseX, mouseY).isPresent()) {
			return false;
		}

		boolean ret = super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		updateSlotsPosition();
		return ret;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		boolean ret = super.mouseDragged(event, dragX, dragY);
		updateSlotsPosition();
		return ret;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClicked) {
		if (isMouseOver(event.x(), event.y())) {
			return super.mouseClicked(event, doubleClicked);
		}
		return false;
	}

	public void resetScrollDistance() {
		setScrollAmount(0);
	}

	public void updateSlotsPosition() {
		screen.setVisibleSlotsCount(0);
		int filteredSlotsCount = 0;
		for (int i = firstSlotIndex; i < firstSlotIndex + numberOfSlots; i++) {
			int rowOffset = (int) scrollAmount() / 18;
			int row = filteredSlotsCount / slotsInARow - rowOffset;
			boolean matchesFilter = screen.getStackFilter().test(screen.getSlot(i).getItem());
			if (matchesFilter) {
				filteredSlotsCount++;
			}

			int column = screen.getVisibleSlotsCount() % slotsInARow;
			int newY = getY() - screen.getTopY() + row * 18 + TOP_Y_OFFSET;
			int newX = getX() - screen.getLeftX() + column * 18 + 1;
			if (newY < 1 || newY > getHeight() || !matchesFilter) {
				newY = -100;
			} else {
				screen.setVisibleSlotsCount(screen.getVisibleSlotsCount() + 1);
			}
			screen.getSlot(i).y = newY;
			screen.getSlot(i).x = newX;
		}
	}
}

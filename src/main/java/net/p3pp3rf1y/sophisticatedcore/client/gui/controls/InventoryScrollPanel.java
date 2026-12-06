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
	private static final int ROW_HEIGHT = 18;
	private static final int PAGES_PER_SHIFT_SCROLL = 10;
	private static boolean restrictScrollToScrollbar = false;

	public static void setRestrictScrollToScrollbar(boolean restrictScrollToScrollbar) {
		InventoryScrollPanel.restrictScrollToScrollbar = restrictScrollToScrollbar;
	}

	private final IInventoryScreen screen;
	private final int firstSlotIndex;
	private final int numberOfSlots;
	private final int slotsInARow;
	private int matchingSlotsCount;

	public InventoryScrollPanel(Minecraft client, IInventoryScreen screen, int firstSlotIndex, int numberOfSlots, int slotsInARow, int height, int top,
			int left) {
		// client parameter kept for call-site compatibility; the vanilla AbstractScrollArea needs no Minecraft instance
		super(left, top, slotsInARow * 18 + 6, height, Component.empty(), AbstractScrollArea.defaultSettings(18));
		this.screen = screen;
		this.firstSlotIndex = firstSlotIndex;
		this.numberOfSlots = numberOfSlots;
		this.slotsInARow = slotsInARow;
		this.matchingSlotsCount = numberOfSlots;
	}

	@Override
	protected double scrollRate() {
		return ROW_HEIGHT;
	}

	@Override
	protected int contentHeight() {
		return getContentRows() * ROW_HEIGHT;
	}

	private int getContentRows() {
		return matchingSlotsCount / slotsInARow + (matchingSlotsCount % slotsInARow > 0 ? 1 : 0);
	}

	private int getVisibleRows() {
		return Math.max(1, getHeight() / ROW_HEIGHT);
	}

	public int getPageCount() {
		int visibleRows = getVisibleRows();
		return Math.max(1, (getContentRows() + visibleRows - 1) / visibleRows);
	}

	/**
	 * @return zero based index of the page whose first row is at the top of the visible window. Pages are based on the
	 * scroll distance, so scrolling with the wheel also changes the page.
	 */
	public int getPage() {
		int pageCount = getPageCount();
		int visibleRows = getVisibleRows();
		int maxScrollRows = Math.max(0, getContentRows() - visibleRows);
		int scrolledRows = (int) (scrollAmount() / ROW_HEIGHT);
		if (scrolledRows >= maxScrollRows) {
			return pageCount - 1;
		}
		return Math.min(scrolledRows / visibleRows, pageCount - 1);
	}

	/**
	 * @return flat [start, end) slot range covering the current page plus one page before and after (preload) for windowed sync;
	 * only meaningful when no search filter hides slots.
	 */
	public int[] getViewWindow() {
		int visibleSlots = getVisibleRows() * slotsInARow;
		int first = firstSlotIndex + getPage() * visibleSlots;
		return new int[] {Math.max(firstSlotIndex, first - visibleSlots), Math.min(firstSlotIndex + numberOfSlots, first + 2 * visibleSlots)};
	}

	public void setPage(int page) {
		int visibleRows = getVisibleRows();
		int maxScrollRows = Math.max(0, getContentRows() - visibleRows);
		int clampedPage = Math.clamp(page, 0, getPageCount() - 1);
		setScrollAmount(Math.min(clampedPage * visibleRows, maxScrollRows) * (double) ROW_HEIGHT);
		updateSlotsPosition();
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

		default boolean slotMatchesFilter(int slotIndex) {
			return getStackFilter().test(getSlot(slotIndex).getItem());
		}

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

		double delta = scrollY != 0 ? scrollY : scrollX;
		if (delta == 0) {
			return false;
		}
		int pages = Minecraft.getInstance().hasShiftDown() ? PAGES_PER_SHIFT_SCROLL : 1;
		setPage(getPage() - (int) Math.signum(delta) * pages);
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		boolean ret = super.mouseDragged(event, dragX, dragY);
		updateSlotsPosition();
		return ret;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClicked) {
		if (!isMouseOver(event.x(), event.y())) {
			return false;
		}
		// Only handle the scrollbar, not clicks on slots.
		// Check if the click is on the scrollbar area (right edge of the panel).
		int scrollBarX = getX() + getWidth() - 6;
		if (event.x() >= scrollBarX) {
			return super.mouseClicked(event, doubleClicked);
		}
		// Clicks on slots should pass through to the parent screen.
		return false;
	}

	public void resetScrollDistance() {
		setScrollAmount(0);
	}

	public void updateSlotsPosition() {
		screen.setVisibleSlotsCount(0);
		int filteredSlotsCount = 0;
		for (int i = firstSlotIndex; i < firstSlotIndex + numberOfSlots; i++) {
			int rowOffset = (int) scrollAmount() / ROW_HEIGHT;
			int row = filteredSlotsCount / slotsInARow - rowOffset;
			boolean matchesFilter = screen.slotMatchesFilter(i);
			if (matchesFilter) {
				filteredSlotsCount++;
			}

			int column = screen.getVisibleSlotsCount() % slotsInARow;
			int newY = getY() - screen.getTopY() + row * ROW_HEIGHT + TOP_Y_OFFSET;
			int newX = getX() - screen.getLeftX() + column * 18 + 1;
			if (newY < 1 || newY > getHeight() || !matchesFilter) {
				newY = -100;
			} else {
				screen.setVisibleSlotsCount(screen.getVisibleSlotsCount() + 1);
			}
			screen.getSlot(i).y = newY;
			screen.getSlot(i).x = newX;
		}
		matchingSlotsCount = filteredSlotsCount;
	}
}

package net.p3pp3rf1y.sophisticatedcore.client.gui.controls;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.inventory.Slot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventoryScrollPanelTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Bootstrap.validate();
	}

	private static class TestPanel extends InventoryScrollPanel {
		TestPanel(InventoryScrollPanel.IInventoryScreen screen) {
			super(null, screen, 0, 600, 9, 9 * 18, 0, 0);
		}

		void scrollByOneRow() {
			setScrollAmount(18);
		}
	}

	private static InventoryScrollPanel.IInventoryScreen mockScreen() {
		InventoryScrollPanel.IInventoryScreen screen = mock(InventoryScrollPanel.IInventoryScreen.class);
		when(screen.slotMatchesFilter(anyInt())).thenReturn(true);
		when(screen.getSlot(anyInt())).thenReturn(mock(Slot.class));
		return screen;
	}

	private static InventoryScrollPanel panel() {
		return new InventoryScrollPanel(null, mockScreen(), 0, 600, 9, 9 * 18, 0, 0);
	}

	@Test
	void pageCountIsBasedOnNineVisibleRows() {
		assertEquals(8, panel().getPageCount());
	}

	@Test
	void viewWindowStaysPageAlignedDuringPartialScroll() {
		TestPanel panel = new TestPanel(mockScreen());
		panel.scrollByOneRow();
		assertEquals(0, panel.getPage());
		assertArrayEquals(new int[] {0, 162}, panel.getViewWindow());
	}

	@Test
	void viewWindowAlignsToPage() {
		InventoryScrollPanel panel = panel();
		panel.setPage(3);
		assertEquals(3, panel.getPage());
		assertArrayEquals(new int[] {162, 405}, panel.getViewWindow());
	}
}

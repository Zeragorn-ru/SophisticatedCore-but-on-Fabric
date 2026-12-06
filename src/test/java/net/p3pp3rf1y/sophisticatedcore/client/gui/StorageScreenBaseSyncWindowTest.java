package net.p3pp3rf1y.sophisticatedcore.client.gui;

import net.p3pp3rf1y.sophisticatedcore.common.gui.SlotWindow;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StorageScreenBaseSyncWindowTest {
	@Test
	void windowedClientOnlyClaimsStorageSlotsInsideViewWindow() {
		StorageContainerMenuBase<?> menu = mock(StorageContainerMenuBase.class);
		when(menu.isClientWindowed()).thenReturn(true);
		when(menu.getNumberOfStorageInventorySlots()).thenReturn(100);
		when(menu.getSyncWindow()).thenReturn(SlotWindow.of(new int[] {0, 50}, 100, 4096));

		assertTrue(StorageScreenBase.isSyncedToServer(menu, 10));
		assertFalse(StorageScreenBase.isSyncedToServer(menu, 60));
		assertTrue(StorageScreenBase.isSyncedToServer(menu, 120));
	}

	@Test
	void nonWindowedClientClaimsAllStorageSlots() {
		StorageContainerMenuBase<?> menu = mock(StorageContainerMenuBase.class);
		when(menu.isClientWindowed()).thenReturn(false);
		when(menu.getNumberOfStorageInventorySlots()).thenReturn(100);

		assertTrue(StorageScreenBase.isSyncedToServer(menu, 60));
	}
}

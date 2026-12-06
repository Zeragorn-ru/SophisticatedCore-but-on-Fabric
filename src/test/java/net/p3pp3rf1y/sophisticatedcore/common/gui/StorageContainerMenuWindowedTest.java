package net.p3pp3rf1y.sophisticatedcore.common.gui;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The server is resolved through the player's level, as in production code. */

class StorageContainerMenuWindowedTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Bootstrap.validate();
	}

	@BeforeEach
	void setUp() {
		StorageContainerMenuBase.windowedSyncThresholdOverride = 300;
		StorageContainerMenuBase.windowedSyncSinglePlayerOverride = null;
	}

	@AfterEach
	void tearDown() {
		StorageContainerMenuBase.windowedSyncThresholdOverride = null;
		StorageContainerMenuBase.windowedSyncSinglePlayerOverride = null;
	}

	private StorageContainerMenuBase<?> menuFor(boolean dedicated) throws Exception {
		ServerPlayer player = mock(ServerPlayer.class);
		MinecraftServer server = mock(MinecraftServer.class);
		ServerLevel level = mock(ServerLevel.class);
		when(player.level()).thenReturn(level);
		when(level.getServer()).thenReturn(server);
		when(server.isDedicatedServer()).thenReturn(dedicated);

		StorageContainerMenuBase<?> menu = mock(StorageContainerMenuBase.class, CALLS_REAL_METHODS);
		Field playerField = StorageContainerMenuBase.class.getDeclaredField("player");
		playerField.setAccessible(true);
		playerField.set(menu, player);
		doReturn(1000).when(menu).getNumberOfStorageInventorySlots();
		return menu;
	}

	@Test
	void integratedServerDoesNotUseWindowedSync() throws Exception {
		assertFalse(menuFor(false).isWindowedSync());
	}

	@Test
	void dedicatedServerUsesWindowedSync() throws Exception {
		assertTrue(menuFor(true).isWindowedSync());
	}

	@Test
	void overrideForcesWindowedSyncOnIntegratedServer() throws Exception {
		StorageContainerMenuBase.windowedSyncSinglePlayerOverride = true;
		assertTrue(menuFor(false).isWindowedSync());
	}
}

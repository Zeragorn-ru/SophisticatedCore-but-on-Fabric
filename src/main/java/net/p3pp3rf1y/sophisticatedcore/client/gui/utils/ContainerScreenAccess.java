package net.p3pp3rf1y.sophisticatedcore.client.gui.utils;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;

public final class ContainerScreenAccess {
	private ContainerScreenAccess() {
	}

	// TODO(port: classtweaker): leftPos/topPos/hoveredSlot are protected in 26.2 vanilla and were public through NeoForge access transformers
	public static int getGuiLeft(AbstractContainerScreen<?> screen) {
		return read(screen, "leftPos");
	}

	public static int getGuiTop(AbstractContainerScreen<?> screen) {
		return read(screen, "topPos");
	}

	public static @Nullable Slot getSlotUnderMouse(AbstractContainerScreen<?> screen) {
		return read(screen, "hoveredSlot");
	}

	@SuppressWarnings("unchecked")
	private static <T> T read(AbstractContainerScreen<?> screen, String fieldName) {
		try {
			Field field = AbstractContainerScreen.class.getDeclaredField(fieldName);
			field.setAccessible(true);
			return (T) field.get(screen);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Unable to read AbstractContainerScreen." + fieldName, e);
		}
	}
}

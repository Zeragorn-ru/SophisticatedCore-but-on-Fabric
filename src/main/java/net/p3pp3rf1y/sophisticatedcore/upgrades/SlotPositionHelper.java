package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Field;

/**
 * TODO(port: classtweaker): Slot.x and Slot.y are final in 26.2, but upgrade tabs move their slots around the screen.
 * Until an access transformer / mixin accessor is in place, positions are written reflectively.
 */
public final class SlotPositionHelper {
	private static final Field SLOT_X = findField("x");
	private static final Field SLOT_Y = findField("y");

	private SlotPositionHelper() {
	}

	public static void setX(Slot slot, int x) {
		setField(slot, SLOT_X, x);
	}

	public static void setY(Slot slot, int y) {
		setField(slot, SLOT_Y, y);
	}

	private static Field findField(String name) {
		try {
			Field field = Slot.class.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (NoSuchFieldException e) {
			throw new IllegalStateException("Slot." + name + " not found", e);
		}
	}

	private static void setField(Slot slot, Field field, int value) {
		try {
			field.setInt(slot, value);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException("Could not move slot " + field.getName(), e);
		}
	}
}

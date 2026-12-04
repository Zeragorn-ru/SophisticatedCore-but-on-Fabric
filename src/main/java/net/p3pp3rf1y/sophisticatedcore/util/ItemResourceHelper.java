package net.p3pp3rf1y.sophisticatedcore.util;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.component.DataComponents;

public class ItemResourceHelper {
	private ItemResourceHelper() {
	}

	public static boolean isDamageable(ItemVariant resource) {
		return resource.has(DataComponents.MAX_DAMAGE) && !resource.has(DataComponents.UNBREAKABLE) && resource.has(DataComponents.DAMAGE);
	}

	public static int hashItemAndComponents(ItemVariant resource) {
		int i = 31 + resource.getItem().hashCode();
		return 31 * i + resource.getComponents().hashCode();
	}
}

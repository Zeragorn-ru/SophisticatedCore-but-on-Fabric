package net.p3pp3rf1y.sophisticatedcore.crafting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * NeoForge PlayerEvent.ItemCraftedEvent replacement, fired from {@code MixinResultSlot} (vanilla 26.2 has no crafted event).
 * Matches 1.21.x CommonEventHandler.onEnderLinkCrafted.
 */
public final class ItemCraftedEvent {
	private ItemCraftedEvent() {
	}

	public static void onItemCrafted(ItemStack crafted, Player player, Container craftMatrix) {
		if (player.level() instanceof ServerLevel level) {
			EnderLinkerClearRecipe.clearPendingCraftClaim(level, craftMatrix);
			EnderLinkerEndpointRecipe.issueCraftClaim(player, crafted);
			if (EnderLinkerEndpointRecipe.completeCraft(level, player, craftMatrix, crafted)) {
				EnderLinkerEndpointRecipe.finalizeDeliveredCraftResult(level, crafted, player.getInventory(), player.containerMenu.getCarried());
			}
		}
	}
}

package net.p3pp3rf1y.sophisticatedcore.common;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.p3pp3rf1y.sophisticatedcore.crafting.EnderLinkerEndpointRecipe;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import net.p3pp3rf1y.sophisticatedcore.upgrades.blockconverter.RecentCraftedResultStorage;

public class CommonEventHandler {
	public void registerHandlers() {
		// TODO(port): ModFluids/ModParticles/ModRecipes/ModPayloads registration (were modBus listeners) - owned by init/network port
		// TODO(port): RecipeHelper::onDataPackSync, RecipeHelper::onRecipesUpdated (were NeoForge events) - recipes/ port
		// TODO(port): ServerStorageSoundHandler::onWorldUnload/tick, MagnetUpgradeWrapper::globalPostTick/onWorldUnload,
		//             CoreFakePlayer::onDimensionUnload (were NeoForge events) - upgrades/util port
		// TODO(port): ItemCraftedEvent (no Fabric event) -> needs a Mixin on the crafting result slot take hook
		ServerTickEvents.END_SERVER_TICK.register(CommonEventHandler::onTickEnd);
		ServerPlayerEvents.JOIN.register(CommonEventHandler::onPlayerLoggedIn);
		ServerPlayerEvents.LEAVE.register(CommonEventHandler::onPlayerLoggedOut);
	}

	private static void onPlayerLoggedIn(ServerPlayer serverPlayer) {
		RecentCraftedResultStorage.syncToPlayer(serverPlayer);
	}

	private static void onPlayerLoggedOut(ServerPlayer player) {
		EnderLinkerEndpointRecipe.clearInFlightClaim(player.getUUID());
	}

	public static void onTickEnd(MinecraftServer server) {
		ItemStackKey.clearCache();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			EnderLinkerEndpointRecipe.finalizePendingCraftResult(player.level(), player.containerMenu.getCarried());
		}
		EnderLinkerEndpointRecipe.clearInFlightClaims();
	}
}

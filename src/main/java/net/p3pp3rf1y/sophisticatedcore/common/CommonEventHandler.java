package net.p3pp3rf1y.sophisticatedcore.common;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.p3pp3rf1y.sophisticatedcore.crafting.EnderLinkerEndpointRecipe;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.EnderLinkerItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.blockconverter.RecentCraftedResultStorage;
import org.jspecify.annotations.Nullable;

public class CommonEventHandler {
	public void registerHandlers() {
		ServerTickEvents.END_SERVER_TICK.register(CommonEventHandler::onTickEnd);
		ServerPlayerEvents.JOIN.register(CommonEventHandler::onPlayerLoggedIn);
		ServerPlayerEvents.LEAVE.register(CommonEventHandler::onPlayerLoggedOut);
		BlockEvents.USE_ITEM_ON.register(CommonEventHandler::onUseItemOn);
	}

	// Replaces NeoForge Item#onItemUseFirst: fires before the block handles the click.
	// Fabric BlockEvents.USE_ITEM_ON contract: return null to let vanilla continue. ANY non-null value
	// (including InteractionResult.PASS) cancels vanilla block use entirely, breaking all right-clicks.
	private static @Nullable InteractionResult onUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (stack.getItem() instanceof EnderLinkerItem linkerItem) {
			InteractionResult result = linkerItem.onItemUseFirst(stack, new UseOnContext(player, hand, hitResult));
			return result == InteractionResult.PASS ? null : result;
		}
		return null;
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

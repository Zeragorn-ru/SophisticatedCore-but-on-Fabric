package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class CommonPayloads {
	private static boolean registered = false;

	public static void registerPackets() {
		if (registered) {
			return;
		}

		registered = true;
		PayloadTypeRegistry.serverboundPlay().register(SetGhostSlotPayload.TYPE, SetGhostSlotPayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetMemorySlotPayload.TYPE, SetMemorySlotPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SetGhostSlotPayload.TYPE, (payload, context) -> SetGhostSlotPayload.handlePayload(payload, context));
		ServerPlayNetworking.registerGlobalReceiver(SetMemorySlotPayload.TYPE, (payload, context) -> SetMemorySlotPayload.handlePayload(payload, context));
	}
}

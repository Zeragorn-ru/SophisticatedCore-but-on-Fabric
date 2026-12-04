package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.jei;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.p3pp3rf1y.sophisticatedcore.compat.ICompat;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.CommonPayloads;

public class JeiCompat implements ICompat {
	@Override
	public void init() {
		registerPackets();
	}

	@Override
	public void setup() {
		// noop
	}

	private void registerPackets() {
		PayloadTypeRegistry.serverboundPlay().register(JeiTransferRecipePayload.TYPE, JeiTransferRecipePayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(JeiTransferRecipePayload.TYPE,
				(payload, context) -> JeiTransferRecipePayload.handlePayload(payload, context));

		CommonPayloads.registerPackets();
	}
}

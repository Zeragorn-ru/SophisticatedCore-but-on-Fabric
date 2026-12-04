package net.p3pp3rf1y.sophisticatedcore.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.p3pp3rf1y.sophisticatedcore.init.ModPayloads;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;

public class SophisticatedCoreFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModPayloads.registerClientReceivers();
		ClientEventHandler.registerHandlers();
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> RecipeHelper.setLevel(level));
	}
}

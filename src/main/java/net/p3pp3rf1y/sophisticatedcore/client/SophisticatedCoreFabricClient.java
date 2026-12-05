package net.p3pp3rf1y.sophisticatedcore.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.p3pp3rf1y.sophisticatedcore.client.network.ClientPayloadReceivers;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.StorageSoundHandler;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;

public class SophisticatedCoreFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPayloadReceivers.registerClientReceivers();
		ClientEventHandler.register();
		XpFluidClient.register();
		StorageSoundHandler.register();
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> RecipeHelper.setLevel(level));
	}
}

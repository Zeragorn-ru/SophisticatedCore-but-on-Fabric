package net.p3pp3rf1y.sophisticatedcore.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageContentsPayload;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageSettingsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.EmitConsumableClientParticlesAndSoundsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncAdditionalSlotInfoPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncBlockHighlightsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncContainerStacksPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncDatapackSettingsTemplatePayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncEmptySlotIconsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncLinkerCraftingDiagnosticsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncPlayerSettingsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncRecentCraftedResultsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncSlotChangeErrorPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncSlotStackPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncTemplateSettingsPayload;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.PlayDiscPayload;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.StopDiscPlaybackPayload;

public final class ClientPayloadReceivers {
	private ClientPayloadReceivers() {
	}

	public static void registerClientReceivers() {
		receive(SyncContainerStacksPayload.TYPE, ClientPayloadHandlers::onSyncContainerStacks);
		receive(SyncSlotStackPayload.TYPE, ClientPayloadHandlers::onSyncSlotStack);
		receive(net.p3pp3rf1y.sophisticatedcore.network.SearchResultPayload.TYPE, ClientPayloadHandlers::onSearchResult);
		receive(net.p3pp3rf1y.sophisticatedcore.network.SyncSlotRangePayload.TYPE, ClientPayloadHandlers::onSyncSlotRange);
		receive(net.p3pp3rf1y.sophisticatedcore.network.SyncWindowedModePayload.TYPE, ClientPayloadHandlers::onSyncWindowedMode);
		receive(net.p3pp3rf1y.sophisticatedcore.network.SyncCraftingResultsPayload.TYPE, ClientPayloadHandlers::onSyncCraftingResults);
		receive(SyncRecentCraftedResultsPayload.TYPE, ClientPayloadHandlers::onSyncRecentCraftedResults);
		receive(SyncPlayerSettingsPayload.TYPE, ClientPayloadHandlers::onSyncPlayerSettings);
		receive(PlayDiscPayload.TYPE, ClientPayloadHandlers::onPlayDisc);
		receive(StopDiscPlaybackPayload.TYPE, ClientPayloadHandlers::onStopDiscPlayback);
		receive(SyncTemplateSettingsPayload.TYPE, ClientPayloadHandlers::onSyncTemplateSettings);
		receive(SyncAdditionalSlotInfoPayload.TYPE, ClientPayloadHandlers::onSyncAdditionalSlotInfo);
		receive(SyncEmptySlotIconsPayload.TYPE, ClientPayloadHandlers::onSyncEmptySlotIcons);
		receive(SyncSlotChangeErrorPayload.TYPE, ClientPayloadHandlers::onSyncSlotChangeError);
		receive(SyncDatapackSettingsTemplatePayload.TYPE, ClientPayloadHandlers::onSyncDatapackSettingsTemplate);
		receive(EmitConsumableClientParticlesAndSoundsPayload.TYPE, ClientPayloadHandlers::onEmitConsumableClientParticlesAndSounds);
		receive(SyncBlockHighlightsPayload.TYPE, ClientPayloadHandlers::onSyncBlockHighlights);
		receive(SyncLinkerCraftingDiagnosticsPayload.TYPE, ClientPayloadHandlers::onSyncLinkerCraftingDiagnostics);
		receive(LinkedStorageContentsPayload.TYPE, ClientPayloadHandlers::onLinkedStorageContents);
		receive(LinkedStorageSettingsPayload.TYPE, ClientPayloadHandlers::onLinkedStorageSettings);
	}

	private static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, ClientPlayNetworking.PlayPayloadHandler<T> handler) {
		ClientPlayNetworking.registerGlobalReceiver(type, handler);
	}
}

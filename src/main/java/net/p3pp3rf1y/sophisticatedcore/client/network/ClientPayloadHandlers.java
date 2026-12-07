package net.p3pp3rf1y.sophisticatedcore.client.network;

import net.minecraft.sounds.SoundEvent;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.StorageSoundHandler;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.ClientLinkedStorageContents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.component.Consumable;
import net.p3pp3rf1y.sophisticatedcore.client.LinkerCraftingDiagnostics;
import net.p3pp3rf1y.sophisticatedcore.client.render.BlockHighlightRenderer;
import net.p3pp3rf1y.sophisticatedcore.client.render.ClientStorageContentsTooltipBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.IAdditionalSlotInfoMenu;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SettingsContainerMenu;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SortBy;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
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
import net.p3pp3rf1y.sophisticatedcore.settings.DatapackSettingsTemplateManager;
import net.p3pp3rf1y.sophisticatedcore.settings.SettingsTemplateStorage;
import net.p3pp3rf1y.sophisticatedcore.settings.main.MainSettingsCategoryData;
import net.p3pp3rf1y.sophisticatedcore.settings.main.PlayerMainSettingsSavedData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.blockconverter.IRecentCraftedResultsRefresh;
import net.p3pp3rf1y.sophisticatedcore.upgrades.blockconverter.RecentCraftedResultStorage;
import net.p3pp3rf1y.sophisticatedcore.upgrades.crafting.CraftingUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.PlayDiscPayload;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.StopDiscPlaybackPayload;

/** Client-only handlers for clientbound payloads. */
public final class ClientPayloadHandlers {
	private ClientPayloadHandlers() {
	}

	static void onSyncContainerStacks(SyncContainerStacksPayload payload, ClientPlayNetworking.Context context) {
		Player player = context.player();
		if (!(player.containerMenu instanceof StorageContainerMenuBase) || player.containerMenu.containerId != payload.windowId()) {
			return;
		}
		player.containerMenu.initializeContents(payload.stateId(), payload.itemStacks(), payload.carriedStack());
	}

	static void onSyncSlotStack(SyncSlotStackPayload payload, ClientPlayNetworking.Context context) {
		Player player = context.player();
		if (!(player.containerMenu instanceof StorageContainerMenuBase || player.containerMenu instanceof SettingsContainerMenu)
				|| player.containerMenu.containerId != payload.windowId()) {
			return;
		}
		net.p3pp3rf1y.sophisticatedcore.util.DebugLog.log("sync", () -> "CLIENT received window=" + payload.windowId() + " slot=" + payload.slotNumber() + " stack=" + payload.stack());
		player.containerMenu.setItem(payload.slotNumber(), payload.stateId(), payload.stack());
	}

	static void onSyncSlotRange(net.p3pp3rf1y.sophisticatedcore.network.SyncSlotRangePayload payload, ClientPlayNetworking.Context context) {
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu && menu.containerId == payload.windowId()) {
			menu.applySlotRange(payload.stateId(), payload.startIndex(), payload.stacks());
		}
	}

	static void onSearchResult(net.p3pp3rf1y.sophisticatedcore.network.SearchResultPayload payload, ClientPlayNetworking.Context context) {
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu && menu.containerId == payload.windowId()) {
			menu.setSearchResult(payload.query(), payload.indices());
		}
	}

	static void onSyncWindowedMode(net.p3pp3rf1y.sophisticatedcore.network.SyncWindowedModePayload payload, ClientPlayNetworking.Context context) {
		// The server sends this with the initial state, before the client has created the menu for this window.
		StorageContainerMenuBase.receiveClientWindowedMode(payload.windowId(), payload.windowed());
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu && menu.containerId == payload.windowId()) {
			menu.setClientWindowed(payload.windowed());
		}
	}

	static void onSyncCraftingResults(net.p3pp3rf1y.sophisticatedcore.network.SyncCraftingResultsPayload payload, ClientPlayNetworking.Context context) {
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu) {
			menu.getUpgradeContainers().values().stream()
					.filter(container -> container.getUpgradeContainerId() == payload.upgradeContainerId())
					.filter(CraftingUpgradeContainer.class::isInstance)
					.map(CraftingUpgradeContainer.class::cast)
					.findFirst()
					.ifPresent(container -> container.updateClientMatchedResults(payload.results()));
		}
	}

	static void onSyncRecentCraftedResults(SyncRecentCraftedResultsPayload payload, ClientPlayNetworking.Context context) {
		RecentCraftedResultStorage.updateClientRecentResults(payload.recentResults());
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu) {
			menu.getOpenContainer().ifPresent(container -> {
				if (container instanceof IRecentCraftedResultsRefresh refresh) {
					refresh.refreshRecentResultsFromClientCache();
				}
			});
		}
	}

	static void onSyncPlayerSettings(SyncPlayerSettingsPayload payload, ClientPlayNetworking.Context context) {
		PlayerMainSettingsSavedData.get().put(context.player().getUUID(), payload.name(), payload.data());
	}

	static void onPlayDisc(PlayDiscPayload payload, ClientPlayNetworking.Context context) {
		SoundEvent soundEvent = payload.song().value().soundEvent().value();
		if (payload.blockStorage()) {
			StorageSoundHandler.playStorageSound(soundEvent, payload.storageUuid(), payload.pos());
		} else {
			StorageSoundHandler.playStorageSound(soundEvent, payload.storageUuid(), payload.entityId());
		}
	}

	static void onStopDiscPlayback(StopDiscPlaybackPayload payload, ClientPlayNetworking.Context context) {
		StorageSoundHandler.stopStorageSound(payload.storageUuid());
	}

	static void onSyncTemplateSettings(SyncTemplateSettingsPayload payload, ClientPlayNetworking.Context context) {
		Player player = context.player();
		SettingsTemplateStorage settingsTemplateStorage = SettingsTemplateStorage.get();
		settingsTemplateStorage.clearPlayerTemplates(player);
		payload.playerTemplates().forEach((k, v) -> settingsTemplateStorage.putPlayerTemplate(player, k, v));
		payload.playerNamedTemplates().forEach((k, v) -> settingsTemplateStorage.putPlayerNamedTemplate(player, k, v));
		if (player.containerMenu instanceof SettingsContainerMenu<?> settingsContainerMenu) {
			settingsContainerMenu.refreshTemplateSlots();
		}
	}

	static void onSyncAdditionalSlotInfo(SyncAdditionalSlotInfoPayload payload, ClientPlayNetworking.Context context) {
		if (!(context.player().containerMenu instanceof IAdditionalSlotInfoMenu menu)) {
			return;
		}
		menu.updateAdditionalSlotInfo(payload.inaccessibleSlots(), payload.inaccessibleSlotsWithoutOverlay(), payload.slotLimitOverrides(), payload.infiniteSlots(),
				payload.slotFilterItems());
	}

	static void onSyncEmptySlotIcons(SyncEmptySlotIconsPayload payload, ClientPlayNetworking.Context context) {
		Player player = context.player();
		if (!(player.containerMenu instanceof IAdditionalSlotInfoMenu menu)) {
			return;
		}
		menu.updateEmptySlotIcons(payload.emptySlotIcons());
	}

	static void onSyncSlotChangeError(SyncSlotChangeErrorPayload payload, ClientPlayNetworking.Context context) {
		if (!(context.player().containerMenu instanceof StorageContainerMenuBase<?> menu)) {
			return;
		}
		menu.updateSlotChangeError(payload.slotChangeError());
	}

	static void onSyncDatapackSettingsTemplate(SyncDatapackSettingsTemplatePayload payload, ClientPlayNetworking.Context context) {
		if (payload.settingsData() == null) {
			return;
		}
		DatapackSettingsTemplateManager.putTemplate(payload.datapack(), payload.templateName(), payload.settingsData());
		if (context.player().containerMenu instanceof SettingsContainerMenu<?> settingsContainerMenu) {
			settingsContainerMenu.refreshTemplateSlots();
		}
	}

	static void onEmitConsumableClientParticlesAndSounds(EmitConsumableClientParticlesAndSoundsPayload payload, ClientPlayNetworking.Context context) {
		Player player = context.player();

		ItemStack stack = payload.stack();
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);
		if (consumable == null) {
			return;
		}
		consumable.emitParticlesAndSounds(player.getRandom(), player, stack, 5);
	}

	static void onSyncBlockHighlights(SyncBlockHighlightsPayload payload, ClientPlayNetworking.Context context) {
		BlockHighlightRenderer.addHighlightedPositions(payload.highlightPositions(), payload.durationTicks());
	}

	static void onSyncLinkerCraftingDiagnostics(SyncLinkerCraftingDiagnosticsPayload payload, ClientPlayNetworking.Context context) {
		LinkerCraftingDiagnostics.update(payload.containerId(), payload.diagnostics());
	}

	static void onLinkedStorageContents(LinkedStorageContentsPayload payload, ClientPlayNetworking.Context context) {
		ClientLinkedStorageContents.updateHostDescriptor(payload.groupId(), payload.hostDescriptor());
		ClientLinkedStorageContents.updateContents(payload.groupId(), payload.revision(), payload.contents(), payload.groupName(), payload.inventorySlots(),
				payload.upgradeSlots(), payload.columnsTaken(), payload.sortBy());
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu) {
			menu.detectSettingsChangeAndReload();
		}
		ClientStorageContentsTooltipBase.refreshContents();
	}

	static void onLinkedStorageSettings(LinkedStorageSettingsPayload payload, ClientPlayNetworking.Context context) {
		ClientLinkedStorageContents.updateSettings(payload.groupId(), payload.settings());
	}
}

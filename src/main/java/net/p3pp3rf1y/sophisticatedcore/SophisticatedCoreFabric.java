package net.p3pp3rf1y.sophisticatedcore;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.common.CommonEventHandler;
import net.p3pp3rf1y.sophisticatedcore.compat.CompatRegistry;
import net.p3pp3rf1y.sophisticatedcore.init.ModCompat;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.init.ModParticles;
import net.p3pp3rf1y.sophisticatedcore.init.ModPayloads;
import net.p3pp3rf1y.sophisticatedcore.init.ModRecipes;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;
import net.p3pp3rf1y.sophisticatedcore.settings.DatapackSettingsTemplateManager;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;

public class SophisticatedCoreFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		ModCoreDataComponents.register();
		ModItems.register();
		ModParticles.registerParticles();
		ModFluids.registerHandlers();
		ModRecipes.registerHandlers();
		ModPayloads.registerPayloads();

		new CommonEventHandler().registerHandlers();
		ModCompat.register();
		CompatRegistry.initCompats();
		CompatRegistry.setupCompats();

		// TODO(port): DataGenerators.gatherData was a NeoForge GatherDataEvent listener; wire it through a Fabric DataGeneratorEntrypoint.
		// TODO(port): Config.COMMON.onConfigReload() was driven by NeoForge ModConfigEvent.Reloading.

		// Only the overworld feeds RecipeHelper on the server; NeoForge LevelEvent.Load fired for every level.
		ServerLevelEvents.LOAD.register((server, level) -> {
			if (level.dimension().equals(Level.OVERWORLD)) {
				RecipeHelper.setLevel(level);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			StorageWrapperRepository.clearCache();
			Config.COMMON.saveIfChanged();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			StorageWrapperRepository.clearCache();
			RecipeHelper.clearListeners();
		});
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(DatapackSettingsTemplateManager.Loader.KEY,
				DatapackSettingsTemplateManager.Loader.INSTANCE);
	}
}

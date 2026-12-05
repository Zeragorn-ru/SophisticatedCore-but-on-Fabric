package net.p3pp3rf1y.sophisticatedcore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.p3pp3rf1y.sophisticatedcore.client.gui.SortButtonsPosition;
import net.p3pp3rf1y.sophisticatedcore.util.RegistryHelper;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Config {
	private static final String ENABLED_ITEM_MATCHER = "([a-z0-9_.-]+:[a-z0-9_/.-]+\\|(true|false))";

	private Config() {
	}

	public static final Client CLIENT;
	public static final ModConfigSpec CLIENT_SPEC;
	public static final Common COMMON;
	public static final ModConfigSpec COMMON_SPEC;

	static {
		final Pair<Client, ModConfigSpec> clientSpec = new ModConfigSpec.Builder().configure(Client::new);
		CLIENT_SPEC = clientSpec.getRight();
		CLIENT = clientSpec.getLeft();

		final Pair<Common, ModConfigSpec> commonSpec = new ModConfigSpec.Builder().configure(Common::new);
		COMMON_SPEC = commonSpec.getRight();
		COMMON = commonSpec.getLeft();
	}

	public static class Client {
		public final ModConfigSpec.EnumValue<SortButtonsPosition> sortButtonsPosition;
		public final ModConfigSpec.BooleanValue playButtonSound;
		public final ModConfigSpec.BooleanValue mouseTweaksScrollEnabled;

		Client(ModConfigSpec.Builder builder) {
			sortButtonsPosition = builder.comment("Positions where sort buttons can display to help with conflicts with controls from other mods")
					.defineEnum("sortButtonsPosition", SortButtonsPosition.TITLE_LINE_RIGHT);
			playButtonSound = builder.comment("Whether click sound should play when custom buttons are clicked in gui").define("playButtonSound", true);
			mouseTweaksScrollEnabled = builder.comment("Whether scrolling in inventory should be handled by Mouse Tweaks mod if it is in the pack")
					.define("mouseTweaksScrollEnabled", true);
		}
	}

	public static class Common {
		private boolean configChanged = false;
		public final EnabledItems enabledItems;
		public final ModConfigSpec.IntValue windowedSyncThreshold;

		/** Called from ForgeConfigAPIPort's reloading event (see SophisticatedCoreFabric). */
		public void onConfigReload() {
			enabledItems.enabledMap.clear();
		}

		Common(ModConfigSpec.Builder builder) {
			enabledItems = new EnabledItems(builder, () -> configChanged = true);
			windowedSyncThreshold = builder.comment("Storages with more storage slots than this only synchronize the slots around the page the player is looking at (plus search results) instead of every slot")
					.defineInRange("windowedSyncThreshold", 300, 0, Integer.MAX_VALUE);
		}

		public void saveIfChanged() {
			if (configChanged) {
				configChanged = false;
				COMMON_SPEC.save();
			}
		}

		public static class EnabledItems {
			private final ModConfigSpec.ConfigValue<List<? extends String>> itemsEnableList;
			private final Runnable onConfigChange;
			private final Map<Identifier, Boolean> enabledMap = new ConcurrentHashMap<>();

			EnabledItems(ModConfigSpec.Builder builder, Runnable onConfigChange) {
				itemsEnableList = builder.comment("Disable / enable any items here (disables their recipes)").defineListAllowEmpty("enabledItems",
						ArrayList::new, () -> "minecraft:bundle|true", itemName -> itemName instanceof String s && s.matches(ENABLED_ITEM_MATCHER));
				this.onConfigChange = onConfigChange;
			}

			public boolean isItemEnabled(Item item) {
				return RegistryHelper.getRegistryName(BuiltInRegistries.ITEM, item).map(this::isItemEnabled).orElse(false);
			}

			public boolean isItemEnabled(Identifier itemRegistryName) {
				if (!COMMON_SPEC.isLoaded()) {
					return true;
				}
				if (enabledMap.isEmpty()) {
					loadEnabledMap();
				}
				return enabledMap.computeIfAbsent(itemRegistryName, irn -> {
					addEnabledItemToConfig(itemRegistryName);
					return true;
				});
			}

			private void addEnabledItemToConfig(Identifier itemRegistryName) {
				List<String> list = new ArrayList<>(itemsEnableList.get());
				list.add(itemRegistryName + "|true");
				itemsEnableList.set(list);
				onConfigChange.run();
			}

			private void loadEnabledMap() {
				for (String itemEnabled : itemsEnableList.get()) {
					String[] data = itemEnabled.split("\\|");
					if (data.length == 2) {
						enabledMap.put(Identifier.parse(data[0]), Boolean.valueOf(data[1]));
					} else {
						SophisticatedCore.LOGGER.error("Wrong data for enabledItems - expected registry name|true/false when {} was provided", itemEnabled);
					}
				}
			}
		}
	}
}

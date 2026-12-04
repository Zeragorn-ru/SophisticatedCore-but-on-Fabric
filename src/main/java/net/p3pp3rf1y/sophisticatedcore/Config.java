package net.p3pp3rf1y.sophisticatedcore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.p3pp3rf1y.sophisticatedcore.client.gui.SortButtonsPosition;
import net.p3pp3rf1y.sophisticatedcore.util.RegistryHelper;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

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

	/**
	 * Plain-Java replacement for NeoForge's {@code ModConfigSpec}. Values live in memory with their defaults.
	 * Other packages can switch their import from {@code NeoForge ModConfigSpec} to {@code Config.ModConfigSpec}.
	 * TODO(port): persist to / load from a config file (NeoForge handled this via ModConfig).
	 */
	public static final class ModConfigSpec {
		private ModConfigSpec() {
		}

		/** NeoForge reports a spec as loaded once its config file was read. Without persistence the defaults are always active. */
		public boolean isLoaded() {
			return true;
		}

		/** TODO(port): write values to disk. */
		public void save() {
			// no persistence yet
		}

		public static final class Builder {
			public Builder comment(String comment) {
				return this;
			}

			public Builder push(String path) {
				return this;
			}

			public Builder pop() {
				return this;
			}

			public <T> Pair<T, ModConfigSpec> configure(Function<Builder, T> factory) {
				return Pair.of(factory.apply(this), new ModConfigSpec());
			}

			public BooleanValue define(String path, boolean defaultValue) {
				return new BooleanValue(defaultValue);
			}

			public IntValue define(String path, int defaultValue) {
				return new IntValue(defaultValue);
			}

			public IntValue defineInRange(String path, int defaultValue, int min, int max) {
				return new IntValue(defaultValue);
			}

			public DoubleValue define(String path, double defaultValue) {
				return new DoubleValue(defaultValue);
			}

			public DoubleValue defineInRange(String path, double defaultValue, double min, double max) {
				return new DoubleValue(defaultValue);
			}

			public ConfigValue<String> define(String path, String defaultValue) {
				return new ConfigValue<>(defaultValue);
			}

			public <E extends Enum<E>> EnumValue<E> defineEnum(String path, E defaultValue) {
				return new EnumValue<>(defaultValue);
			}

			public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, Supplier<List<? extends T>> defaultSupplier,
					Supplier<T> newElementSupplier, Predicate<Object> elementValidator) {
				return new ConfigValue<>(defaultSupplier.get());
			}
		}

		public static class ConfigValue<T> {
			private final T defaultValue;
			private T value;

			ConfigValue(T defaultValue) {
				this.defaultValue = defaultValue;
				this.value = defaultValue;
			}

			public T get() {
				return value;
			}

			public void set(T newValue) {
				value = newValue;
			}

			public T getDefault() {
				return defaultValue;
			}
		}

		public static final class BooleanValue extends ConfigValue<Boolean> {
			BooleanValue(boolean defaultValue) {
				super(defaultValue);
			}
		}

		public static final class IntValue extends ConfigValue<Integer> {
			IntValue(int defaultValue) {
				super(defaultValue);
			}
		}

		public static final class DoubleValue extends ConfigValue<Double> {
			DoubleValue(double defaultValue) {
				super(defaultValue);
			}
		}

		public static final class EnumValue<E extends Enum<E>> extends ConfigValue<E> {
			EnumValue(E defaultValue) {
				super(defaultValue);
			}
		}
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

		/**
		 * TODO(port): NeoForge's ModConfigEvent.Reloading listener cleared the enabled items cache on config reload. Nothing fires that event on Fabric yet.
		 */
		public void onConfigReload() {
			enabledItems.enabledMap.clear();
		}

		Common(ModConfigSpec.Builder builder) {
			enabledItems = new EnabledItems(builder, () -> configChanged = true);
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

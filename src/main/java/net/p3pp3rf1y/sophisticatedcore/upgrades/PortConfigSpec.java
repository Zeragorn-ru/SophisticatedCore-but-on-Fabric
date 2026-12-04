package net.p3pp3rf1y.sophisticatedcore.upgrades;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * TODO(port): minimal stand-in for NeoForge's ModConfigSpec. Config values are not read from disk yet;
 * every value simply returns its default. Replace with the plain-Java Config (see sophisticatedcore/Config.java).
 */
public final class PortConfigSpec {
	private PortConfigSpec() {
	}

	public static class Builder {
		public Builder comment(String comment) {
			return this;
		}

		public Builder push(String path) {
			return this;
		}

		public Builder pop() {
			return this;
		}

		public IntValue defineInRange(String path, int defaultValue, int min, int max) {
			return new IntValue(defaultValue);
		}

		public DoubleValue defineInRange(String path, double defaultValue, double min, double max) {
			return new DoubleValue(defaultValue);
		}

		public BooleanValue define(String path, boolean defaultValue) {
			return new BooleanValue(defaultValue);
		}

		public <T> ConfigValue<List<? extends T>> defineList(String path, Supplier<List<? extends T>> defaultSupplier, Supplier<T> elementSupplier,
				Predicate<Object> validator) {
			return new ConfigValue<>(defaultSupplier.get());
		}
	}

	public static class ConfigValue<T> {
		private final T value;

		ConfigValue(T value) {
			this.value = value;
		}

		public T get() {
			return value;
		}
	}

	public static class IntValue extends ConfigValue<Integer> {
		IntValue(int value) {
			super(value);
		}
	}

	public static class DoubleValue extends ConfigValue<Double> {
		DoubleValue(double value) {
			super(value);
		}
	}

	public static class BooleanValue extends ConfigValue<Boolean> {
		BooleanValue(boolean value) {
			super(value);
		}
	}
}

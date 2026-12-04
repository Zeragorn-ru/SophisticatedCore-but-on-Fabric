package net.p3pp3rf1y.sophisticatedcore.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * @param supportedVersion optional check of the loaded mod's version string, null means any version
 */
public record CompatInfo(String modId, @Nullable Predicate<String> supportedVersion) {
	public CompatInfo(String modId) {
		this(modId, null);
	}

	public boolean isLoaded() {
		return FabricLoader.getInstance().getModContainer(modId())
				.map(container -> supportedVersion() == null || supportedVersion().test(container.getMetadata().getVersion().getFriendlyString()))
				.orElse(false);
	}
}

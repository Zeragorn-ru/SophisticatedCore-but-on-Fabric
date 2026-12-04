package net.p3pp3rf1y.sophisticatedcore;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SophisticatedCore {
	public static final String MOD_ID = "sophisticatedcore";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);
	private static String networkProtocolVersion;

	private SophisticatedCore() {
	}

	public static Identifier getIdentifier(String regName) {
		return Identifier.parse(getRegistryName(regName));
	}

	public static String getRegistryName(String regName) {
		return MOD_ID + ":" + regName;
	}

	public static String getNetworkProtocolVersion() {
		if (networkProtocolVersion == null) {
			networkProtocolVersion = FabricLoader.getInstance().getModContainer(MOD_ID)
					.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
		}
		return networkProtocolVersion;
	}
}

package net.p3pp3rf1y.sophisticatedcore.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;

/**
 * Fabric replacement for NeoForge's ServerLifecycleHooks / SidedThreadGroups / FMLEnvironment checks.
 * The current server is tracked from the server lifecycle events, so {@link #register()} must run once at mod init.
 */
public final class ServerAccess {
	@Nullable
	private static volatile MinecraftServer currentServer;

	private ServerAccess() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> currentServer = server);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> currentServer = null);
	}

	@Nullable
	public static MinecraftServer getCurrentServer() {
		return currentServer;
	}

	public static boolean isServerThread() {
		MinecraftServer server = currentServer;
		return server != null && server.isSameThread();
	}

	public static boolean isClientOnlyThread() {
		return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && !isServerThread();
	}
}

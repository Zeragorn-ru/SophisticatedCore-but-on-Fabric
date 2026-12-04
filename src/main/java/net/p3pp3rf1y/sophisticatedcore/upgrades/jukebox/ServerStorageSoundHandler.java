package net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.*;

public class ServerStorageSoundHandler {
	private ServerStorageSoundHandler() {
	}

	private static final int KEEP_ALIVE_CHECK_INTERVAL = 10;
	private static final Map<ResourceKey<Level>, Long> lastWorldCheck = new HashMap<>();
	private static final Map<ResourceKey<Level>, Map<UUID, SoundInfo>> worldStorageSoundInfos = new HashMap<>();

	private static void sendToPlayersNear(ServerLevel level, double x, double y, double z, double radius, CustomPacketPayload payload) {
		double radiusSqr = radius * radius;
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(x, y, z) < radiusSqr) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(ServerStorageSoundHandler::tick);
		// TODO(port): Fabric has no per-level unload event in this API version; the reset runs when the server stops.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			worldStorageSoundInfos.clear();
			lastWorldCheck.clear();
		});
	}

	public static void tick(ServerLevel serverLevel) {
		ResourceKey<Level> dim = serverLevel.dimension();
		if (!worldStorageSoundInfos.containsKey(dim)) {
			return;
		}

		removeFinished(serverLevel, dim);

		if (lastWorldCheck.computeIfAbsent(dim, key -> serverLevel.getGameTime()) > serverLevel.getGameTime() - KEEP_ALIVE_CHECK_INTERVAL) {
			return;
		}
		lastWorldCheck.put(dim, serverLevel.getGameTime());

		worldStorageSoundInfos.get(dim).entrySet().removeIf(entry -> {
			if (entry.getValue().getLastKeepAliveTime() < serverLevel.getGameTime() - KEEP_ALIVE_CHECK_INTERVAL) {
				sendStopMessage(serverLevel, entry.getValue().getLastPosition(), entry.getKey());
				return true;
			}
			return false;
		});
	}

	private static void removeFinished(ServerLevel serverLevel, ResourceKey<Level> dim) {
		List<UUID> storageIdsToRemove = new ArrayList<>();
		worldStorageSoundInfos.get(dim).forEach((storageId, soundInfo) -> {
			if (soundInfo.getFinishTime() <= serverLevel.getGameTime()) {
				storageIdsToRemove.add(storageId);
			}
		});
		storageIdsToRemove.forEach(storageId -> removeSoundInfo(serverLevel, storageId, true));
	}

	public static void updateKeepAlive(UUID storageUuid, Level level, Vec3 position, Runnable onNoLongerRunning) {
		ResourceKey<Level> dim = level.dimension();
		if (!worldStorageSoundInfos.containsKey(dim) || !worldStorageSoundInfos.get(dim).containsKey(storageUuid)) {
			onNoLongerRunning.run();
			return;
		}
		if (worldStorageSoundInfos.get(dim).containsKey(storageUuid)) {
			worldStorageSoundInfos.get(dim).get(storageUuid).update(level.getGameTime(), position);
		}
	}

	public static boolean isStorageSoundPlayingNear(Level level, Vec3 position, double radius) {
		Map<UUID, SoundInfo> soundInfos = worldStorageSoundInfos.get(level.dimension());
		if (soundInfos == null) {
			return false;
		}

		double radiusSqr = radius * radius;
		return soundInfos.values().stream().anyMatch(soundInfo -> soundInfo.getLastPosition().distanceToSqr(position) <= radiusSqr);
	}

	private static class SoundInfo {
		private final WeakReference<Runnable> onFinishedHandler;
		private long lastKeepAliveTime;
		private Vec3 lastPosition;
		private final long finishTime;

		private SoundInfo(Runnable onFinishedHandler, long lastKeepAliveTime, Vec3 lastPosition, long finishTime) {
			this.onFinishedHandler = new WeakReference<>(onFinishedHandler);
			this.lastKeepAliveTime = lastKeepAliveTime;
			this.lastPosition = lastPosition;
			this.finishTime = finishTime;
		}

		public long getLastKeepAliveTime() {
			return lastKeepAliveTime;
		}

		public Vec3 getLastPosition() {
			return lastPosition;
		}

		public long getFinishTime() {
			return finishTime;
		}

		public void update(long gameTime, Vec3 position) {
			lastKeepAliveTime = gameTime;
			lastPosition = position;
		}

		public void runOnFinished() {
			Runnable handler = onFinishedHandler.get();
			if (handler != null) {
				handler.run();
			}
		}
	}

	public static void startPlayingDisc(ServerLevel serverLevel, BlockPos position, UUID storageUuid, Holder<JukeboxSong> song, Runnable onFinishedHandler) {
		Vec3 pos = Vec3.atCenterOf(position);
		sendToPlayersNear(serverLevel, pos.x, pos.y, pos.z, 128, new PlayDiscPayload(storageUuid, song, position));
		putSoundInfo(serverLevel, storageUuid, onFinishedHandler, pos, serverLevel.getGameTime() + song.value().lengthInTicks());
	}

	public static void startPlayingDisc(ServerLevel serverLevel, Vec3 position, UUID storageUuid, int entityId, Holder<JukeboxSong> song,
			Runnable onStopHandler) {
		sendToPlayersNear(serverLevel, position.x(), position.y(), position.z(), 128, new PlayDiscPayload(storageUuid, song, entityId));
		putSoundInfo(serverLevel, storageUuid, onStopHandler, position, serverLevel.getGameTime() + song.value().lengthInTicks());
	}

	public static void putSoundInfo(ServerLevel serverLevel, UUID storageUuid, Runnable onFinishedHandler, Vec3 pos, long finishTime) {
		worldStorageSoundInfos.computeIfAbsent(serverLevel.dimension(), dim -> new HashMap<>()).put(storageUuid,
				new SoundInfo(onFinishedHandler, serverLevel.getGameTime(), pos, finishTime));
	}

	public static void stopPlayingDisc(Level level, Vec3 position, UUID storageUuid) {
		removeSoundInfo(level, storageUuid, false);
		sendStopMessage(level, position, storageUuid);
	}

	private static void removeSoundInfo(Level level, UUID storageUuid, boolean finished) {
		ResourceKey<Level> dim = level.dimension();
		if (worldStorageSoundInfos.containsKey(dim) && worldStorageSoundInfos.get(dim).containsKey(storageUuid)) {
			SoundInfo soundInfo = worldStorageSoundInfos.get(dim).remove(storageUuid);
			if (finished) {
				soundInfo.runOnFinished();
			}
		}
	}

	private static void sendStopMessage(Level level, Vec3 position, UUID storageUuid) {
		if (level instanceof ServerLevel serverLevel) {
			sendToPlayersNear(serverLevel, position.x(), position.y(), position.z(), 128, new StopDiscPlaybackPayload(storageUuid));
		}
	}

}

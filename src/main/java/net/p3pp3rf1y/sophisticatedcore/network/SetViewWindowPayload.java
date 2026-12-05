package net.p3pp3rf1y.sophisticatedcore.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;

/** Serverbound: the storage slots the client currently needs, as flat [start0, end0, start1, end1, ...] half-open ranges. */
public record SetViewWindowPayload(int windowId, int[] ranges) implements CustomPacketPayload {
	public static final Type<SetViewWindowPayload> TYPE = new Type<>(SophisticatedCore.getIdentifier("set_view_window"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SetViewWindowPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
			SetViewWindowPayload::windowId, StreamCodec.of((buf, ranges) -> {
				buf.writeVarInt(ranges.length);
				for (int r : ranges) {
					buf.writeVarInt(r);
				}
			}, buf -> {
				int length = buf.readVarInt();
				if (length < 0 || length > 64) {
					throw new io.netty.handler.codec.DecoderException("Too many window ranges: " + length);
				}
				int[] ranges = new int[length];
				for (int i = 0; i < length; i++) {
					ranges[i] = buf.readVarInt();
				}
				return ranges;
			}), SetViewWindowPayload::ranges, SetViewWindowPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handlePayload(SetViewWindowPayload payload, ServerPlayNetworking.Context context) {
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu && menu.containerId == payload.windowId()) {
			menu.setViewWindow(payload.ranges());
		}
	}
}

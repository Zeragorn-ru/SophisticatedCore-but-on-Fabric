package net.p3pp3rf1y.sophisticatedcore.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;

/** Tells the client that the server only synchronizes storage slots inside the window the client announces with {@link SetViewWindowPayload}. */
public record SyncWindowedModePayload(int windowId, boolean windowed) implements CustomPacketPayload {
	public static final Type<SyncWindowedModePayload> TYPE = new Type<>(SophisticatedCore.getIdentifier("sync_windowed_mode"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SyncWindowedModePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
			SyncWindowedModePayload::windowId, ByteBufCodecs.BOOL, SyncWindowedModePayload::windowed, SyncWindowedModePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

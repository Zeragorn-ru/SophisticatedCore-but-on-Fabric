package net.p3pp3rf1y.sophisticatedcore.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;

/** Serverbound: search the whole storage (windowed mode, where the client does not know the contents of unsynced slots). */
public record SearchRequestPayload(int windowId, String query) implements CustomPacketPayload {
	public static final Type<SearchRequestPayload> TYPE = new Type<>(SophisticatedCore.getIdentifier("search_request"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SearchRequestPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
			SearchRequestPayload::windowId, ByteBufCodecs.stringUtf8(256), SearchRequestPayload::query, SearchRequestPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handlePayload(SearchRequestPayload payload, ServerPlayNetworking.Context context) {
		if (context.player().containerMenu instanceof StorageContainerMenuBase<?> menu && menu.containerId == payload.windowId()) {
			menu.handleSearchRequest(payload.query());
		}
	}
}

package net.p3pp3rf1y.sophisticatedcore.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;

/** Clientbound: ascending storage slot indices matching the query (at most {@link #MAX_RESULTS}); delta encoded. */
public record SearchResultPayload(int windowId, String query, int[] indices) implements CustomPacketPayload {
	public static final int MAX_RESULTS = 500;
	public static final Type<SearchResultPayload> TYPE = new Type<>(SophisticatedCore.getIdentifier("search_result"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SearchResultPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
			SearchResultPayload::windowId, ByteBufCodecs.stringUtf8(256), SearchResultPayload::query, StreamCodec.of((buf, indices) -> {
				buf.writeVarInt(indices.length);
				int previous = 0;
				for (int index : indices) {
					buf.writeVarInt(index - previous);
					previous = index;
				}
			}, buf -> {
				int length = buf.readVarInt();
				if (length < 0 || length > MAX_RESULTS) {
					throw new io.netty.handler.codec.DecoderException("Too many search results: " + length);
				}
				int[] indices = new int[length];
				int previous = 0;
				for (int i = 0; i < length; i++) {
					previous += buf.readVarInt();
					indices[i] = previous;
				}
				return indices;
			}), SearchResultPayload::indices, SearchResultPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

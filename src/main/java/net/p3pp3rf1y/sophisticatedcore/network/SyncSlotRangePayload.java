package net.p3pp3rf1y.sophisticatedcore.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;

/** Contents of storage slots startIndex .. startIndex + stacks.size() - 1, sent when slots enter the client's sync window (sparse encoded). */
public record SyncSlotRangePayload(int windowId, int stateId, int startIndex, List<ItemStack> stacks) implements CustomPacketPayload {
	public static final Type<SyncSlotRangePayload> TYPE = new Type<>(SophisticatedCore.getIdentifier("sync_slot_range"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SyncSlotRangePayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
			SyncSlotRangePayload::windowId, ByteBufCodecs.VAR_INT, SyncSlotRangePayload::stateId, ByteBufCodecs.VAR_INT, SyncSlotRangePayload::startIndex,
			SparseStacksCodec.STREAM_CODEC, SyncSlotRangePayload::stacks, SyncSlotRangePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

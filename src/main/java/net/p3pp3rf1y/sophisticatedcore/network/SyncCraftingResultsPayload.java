package net.p3pp3rf1y.sophisticatedcore.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;

import java.util.List;

/**
 * Server -> client sync of the crafting results matched for the current crafting grid of a crafting upgrade container.
 * Needed because the client has no recipe list in 26.2 (ClientRecipeContainer only carries recipe property sets),
 * so the UI's result selection has to be driven by server data.
 */
public record SyncCraftingResultsPayload(int upgradeContainerId, List<ItemStack> results) implements CustomPacketPayload {
	public static final Type<SyncCraftingResultsPayload> TYPE = new Type<>(SophisticatedCore.getIdentifier("sync_crafting_results"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SyncCraftingResultsPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT,
			SyncCraftingResultsPayload::upgradeContainerId, ItemStack.OPTIONAL_LIST_STREAM_CODEC, SyncCraftingResultsPayload::results, SyncCraftingResultsPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

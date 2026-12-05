package net.p3pp3rf1y.sophisticatedcore.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** Stream codec for a list of stacks that does not pay for empty entries: size, count of non-empty, then (index delta, stack) pairs. */
public final class SparseStacksCodec {
	public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STREAM_CODEC = StreamCodec.of(SparseStacksCodec::write, SparseStacksCodec::read);

	private SparseStacksCodec() {
	}

	private static void write(RegistryFriendlyByteBuf buf, List<ItemStack> stacks) {
		buf.writeVarInt(stacks.size());
		int count = 0;
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				count++;
			}
		}
		buf.writeVarInt(count);
		int previous = 0;
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack stack = stacks.get(i);
			if (!stack.isEmpty()) {
				buf.writeVarInt(i - previous);
				previous = i;
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
			}
		}
	}

	private static List<ItemStack> read(RegistryFriendlyByteBuf buf) {
		int size = buf.readVarInt();
		int count = buf.readVarInt();
		List<ItemStack> stacks = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			stacks.add(ItemStack.EMPTY);
		}
		int slot = 0;
		for (int i = 0; i < count; i++) {
			slot += buf.readVarInt();
			ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
			if (slot >= 0 && slot < size) {
				stacks.set(slot, stack);
			}
		}
		return stacks;
	}
}

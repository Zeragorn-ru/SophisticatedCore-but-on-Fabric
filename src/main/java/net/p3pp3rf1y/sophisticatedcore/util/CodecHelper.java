package net.p3pp3rf1y.sophisticatedcore.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.PrimitiveCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.*;

public class CodecHelper {
	public static final Codec<ItemStack> OVERSIZED_ITEM_STACK_CODEC = Codec
			.lazyInitialized(
					() -> RecordCodecBuilder.create(instance -> instance
							.group(Item.CODEC.fieldOf("id").forGetter(ItemStack::typeHolder),
									Codec.INT.fieldOf("count").orElse(1).forGetter(ItemStack::getCount), DataComponentPatch.CODEC
											.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemStack::getComponentsPatch))
							.apply(instance, ItemStack::new)));
	public static final Codec<ItemStack> OPTIONAL_OVERSIZED_ITEM_STACK_CODEC = ExtraCodecs.optionalEmptyMap(OVERSIZED_ITEM_STACK_CODEC)
			.xmap(optional -> optional.orElse(ItemStack.EMPTY), stack -> stack.isEmpty() ? Optional.empty() : Optional.of(stack)).orElse(ItemStack.EMPTY);

	// ItemContainerContents.Slot is private in vanilla, so the lenient codec is built on the public ItemStackWithSlot instead.
	public static final Codec<ItemStackWithSlot> LENIENT_CONTENTS_SLOT_CODEC = RecordCodecBuilder
			.create(instance -> instance
					.group(Codec.intRange(0, 255).fieldOf("slot").forGetter(ItemStackWithSlot::slot),
							OPTIONAL_OVERSIZED_ITEM_STACK_CODEC.fieldOf("item").forGetter(ItemStackWithSlot::stack))
					.apply(instance, ItemStackWithSlot::new));

	public static Codec<ItemContainerContents> LENIENT_ITEM_CONTAINER_CONTENTS_CODEC = LENIENT_CONTENTS_SLOT_CODEC.sizeLimitedListOf(256)
			.xmap(CodecHelper::fromSlots, CodecHelper::asSlots);

	// String encoded UUID necessary when used as unbounded map key as serialization expects keys to be encoded as strings
	public static final Codec<UUID> STRING_ENCODED_UUID = Codec.STRING.xmap(UUID::fromString, UUID::toString);

	public static final PrimitiveCodec<Integer> STRING_ENCODED_INT = new PrimitiveCodec<>() {
		@Override
		public <T> DataResult<Integer> read(final DynamicOps<T> ops, final T input) {
			return ops.getStringValue(input).map(s -> {
				if (s.startsWith("i")) {
					return Integer.parseInt(s.substring(1));
				} else {
					return Integer.parseInt(s);
				}
			});
		}

		@Override
		public <T> T write(final DynamicOps<T> ops, final Integer value) {
			return ops.createString("i" + value);
		}

		@Override
		public String toString() {
			return "Int";
		}
	};

	private CodecHelper() {
	}

	private static ItemContainerContents fromSlots(List<ItemStackWithSlot> slots) {
		int size = slots.stream().mapToInt(ItemStackWithSlot::slot).max().orElse(-1) + 1;
		NonNullList<ItemStack> items = NonNullList.withSize(size, ItemStack.EMPTY);
		for (ItemStackWithSlot slot : slots) {
			items.set(slot.slot(), slot.stack());
		}
		return ItemContainerContents.fromItems(items);
	}

	private static List<ItemStackWithSlot> asSlots(ItemContainerContents contents) {
		List<ItemStackWithSlot> slots = new ArrayList<>();
		List<ItemStack> items = contents.allItemsCopyStream().toList();
		for (int slot = 0; slot < items.size(); slot++) {
			ItemStack stack = items.get(slot);
			if (!stack.isEmpty()) {
				slots.add(new ItemStackWithSlot(slot, stack));
			}
		}
		return slots;
	}

	public static <T> Codec<Set<T>> setOf(Codec<T> elementCodec) {
		return new SetCodec<>(elementCodec);
	}

	public static <T> List<T> toMutable(List<T> list) {
		return new ArrayList<>(list);
	}

	public static NonNullList<ItemStack> toMutableNonnullItemStackList(List<ItemStack> list) {
		return toMutableNonnull(list, ItemStack.EMPTY);
	}

	public static <T> NonNullList<T> toMutableNonnull(List<T> list, T defaultElement) {
		NonNullList<T> nonNullList = NonNullList.withSize(list.size(), defaultElement);
		for (int i = 0; i < list.size(); i++) {
			nonNullList.set(i, list.get(i));
		}
		return nonNullList;
	}

	public static <K, V> Map<K, V> toMutable(Map<K, V> map) {
		return new HashMap<>(map);
	}
}

package net.p3pp3rf1y.sophisticatedcore.util;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Fabric replacement for the NeoForge capability lookups. Block lookups go through {@link ItemStorage#SIDED} and
 * {@link FluidStorage#SIDED}; stack lookups go through the item-context lookups. Entities only expose an item inventory when they are players.
 */
public class CapabilityHelper {
	private CapabilityHelper() {
	}

	public static void runOnItemHandler(Entity entity, Consumer<Storage<ItemVariant>> run) {
		getFromItemHandler(entity, handler -> {
			run.accept(handler);
			return null;
		}, null);
	}

	public static <T> T getFromItemHandler(Entity entity, Function<Storage<ItemVariant>, T> get, T defaultValue) {
		// TODO(port): NeoForge entity item capabilities; on Fabric only players expose an inventory (PlayerInventoryStorage).
		if (entity instanceof Player player) {
			return get.apply(PlayerInventoryStorage.of(player));
		}
		return defaultValue;
	}

	public static <T> T getFromItemHandler(Level level, BlockPos pos, @Nullable Direction context, Function<Storage<ItemVariant>, T> get, T defaultValue) {
		return getFromBlockStorage(level, pos, null, null, ItemStorage.SIDED, context, get, defaultValue);
	}

	public static <T> T getFromItemHandler(Level level, BlockPos pos, Function<Storage<ItemVariant>, T> get, T defaultValue) {
		return getFromItemHandler(level, pos, null, get, defaultValue);
	}

	public static <T> T getFromItemHandler(ItemStack stack, Function<Storage<ItemVariant>, T> get, T defaultValue) {
		return getFromStackStorage(stack, ItemStorage.ITEM, ContainerItemContext.withConstant(stack), get, defaultValue);
	}

	public static <T> T getFromItemHandler(MutableStackItemAccess itemAccess, Function<Storage<ItemVariant>, T> get, T defaultValue) {
		return getFromStackStorage(itemAccess.getStack(), ItemStorage.ITEM, itemAccess.getContext(), get, defaultValue);
	}

	@Nullable
	public static Storage<ItemVariant> getItemStorage(ItemStack stack) {
		return ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
	}

	public static <T> T getFromFluidHandler(BlockEntity be, Direction side, Function<Storage<FluidVariant>, T> get, T defaultValue) {
		if (be.getLevel() == null) {
			return defaultValue;
		}
		return getFromBlockStorage(be.getLevel(), be.getBlockPos(), be.getBlockState(), be, FluidStorage.SIDED, side, get, defaultValue);
	}

	public static <T> T getFromFluidHandler(ItemStack stack, Function<Storage<FluidVariant>, T> get, T defaultValue) {
		return getFromStackStorage(stack, FluidStorage.ITEM, ContainerItemContext.withConstant(stack), get, defaultValue);
	}

	public static <T> T getFromFluidHandler(MutableStackItemAccess itemAccess, Function<Storage<FluidVariant>, T> get, T defaultValue) {
		return getFromStackStorage(itemAccess.getStack(), FluidStorage.ITEM, itemAccess.getContext(), get, defaultValue);
	}

	private static <T, S, C> T getFromBlockStorage(Level level, BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity blockEntity,
			net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup<S, C> lookup, @Nullable C context, Function<S, T> get, T defaultValue) {
		S storage = lookup.find(level, pos, state, blockEntity, context);
		if (storage == null) {
			return defaultValue;
		}
		return get.apply(storage);
	}

	private static <T, S> T getFromStackStorage(ItemStack stack,
			net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup<S, ContainerItemContext> lookup, ContainerItemContext context, Function<S, T> get,
			T defaultValue) {
		S storage = lookup.find(stack, context);
		if (storage == null) {
			return defaultValue;
		}
		return get.apply(storage);
	}
}

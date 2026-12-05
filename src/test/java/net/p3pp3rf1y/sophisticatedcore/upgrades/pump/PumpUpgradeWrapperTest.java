package net.p3pp3rf1y.sophisticatedcore.upgrades.pump;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.util.CapabilityHelper;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PumpUpgradeWrapperTest {
	@BeforeAll
	static void setup() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Items.BUCKET.builtInRegistryHolder().bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 16).build());
		Fluids.WATER.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
	}

	@ParameterizedTest
	@CsvSource({"true, true", "true, false", "false, true", "false, false"})
	void tickSkipsOwnLinkedGroupInBothHands(boolean input, boolean placed)  {
		UUID groupId = UUID.randomUUID();
		IStorageWrapper storage = mock(IStorageWrapper.class);
		when(storage.getContentsUuid()).thenReturn(Optional.of(groupId));
		when(storage.getFluidHandler()).thenReturn(Optional.of(mock(IStorageFluidHandler.class)));
		PumpUpgradeWrapper wrapper = createWrapper(storage, true, input);
		Player player = mock(Player.class);
		ItemStack mainHand = new ItemStack(Items.BUCKET);
		ItemStack offHand = new ItemStack(Items.BUCKET);
		mainHand.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(groupId, UUID.randomUUID()));
		offHand.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(groupId, UUID.randomUUID()));
		when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(mainHand);
		when(player.getItemInHand(InteractionHand.OFF_HAND)).thenReturn(offHand);
		Level level = mock(Level.class);
		doReturn(List.of(player)).when(level).players();

		wrapper.tick(placed ? null : player, level, BlockPos.ZERO);
		verify(player).getItemInHand(InteractionHand.MAIN_HAND);
		verify(player).getItemInHand(InteractionHand.OFF_HAND);
		verify(player, never()).setItemInHand(any(), any());
	}

	@Test
	void tickSkipsDeniedNeighborAndChecksLaterNeighbor() {
		PumpUpgradeWrapper wrapper = createWrapper();
		Player player = mock(Player.class);
		Level level = mock(Level.class);
		BlockPos pumpPos = new BlockPos(12, 34, 56);
		BlockPos deniedPos = pumpPos.offset(Direction.NORTH.getUnitVec3i());

		try (MockedStatic<WorldHelper> world = mockStatic(WorldHelper.class)) {
			world.when(() -> WorldHelper.playerMayInteract(eq(player), eq(level), any(BlockPos.class))).thenReturn(true);
			world.when(() -> WorldHelper.playerMayInteract(player, level, deniedPos)).thenReturn(false);
			world.when(() -> WorldHelper.getBlockEntity(eq(level), any(BlockPos.class))).thenReturn(Optional.empty());

			wrapper.tick(player, level, pumpPos);

			world.verify(() -> WorldHelper.getBlockEntity(level, deniedPos), never());
			world.verify(() -> WorldHelper.getBlockEntity(level, pumpPos.offset(Direction.SOUTH.getUnitVec3i())));
		}
	}

	@Test
	void tickScansAttachedHandlersWithoutPlayerPermissionWhenHostIsPlayerless() {
		assertUngatedAdjacentAccess(null);
	}

	@Test
	void tickScansAttachedHandlersWithoutPlayerPermissionWhenHostIsNotPlayer() {
		assertUngatedAdjacentAccess(mock(Entity.class));
	}

	private static void assertUngatedAdjacentAccess(@Nullable Entity entity)  {
		PumpUpgradeWrapper wrapper = createWrapper();
		Level level = mock(Level.class);
		BlockPos pumpPos = new BlockPos(12, 34, 56);

		try (MockedStatic<WorldHelper> world = mockStatic(WorldHelper.class)) {
			world.when(() -> WorldHelper.getBlockEntity(eq(level), any(BlockPos.class))).thenReturn(Optional.empty());

			wrapper.tick(entity, level, pumpPos);

			world.verify(() -> WorldHelper.playerMayInteract(any(Player.class), eq(level), any(BlockPos.class)), never());
			world.verify(() -> WorldHelper.getBlockEntity(level, pumpPos.offset(Direction.NORTH.getUnitVec3i())));
		}
	}

	private static PumpUpgradeWrapper createWrapper() {
		IStorageWrapper storageWrapper = mock(IStorageWrapper.class);
		when(storageWrapper.getFluidHandler()).thenReturn(Optional.of(mock(IStorageFluidHandler.class)));
		return createWrapper(storageWrapper, false, true);
	}

	private static PumpUpgradeWrapper createWrapper(IStorageWrapper storageWrapper, boolean interactWithHand, boolean input)
			 {
		ModConfigSpec.Builder configBuilder = new ModConfigSpec.Builder();
		PumpUpgradeConfig config = new PumpUpgradeConfig(configBuilder);
		loadDefaultConfig(configBuilder.build());
		PumpUpgradeItem upgradeItem = mock(PumpUpgradeItem.class);
		when(upgradeItem.getPumpUpgradeConfig()).thenReturn(config);
		when(upgradeItem.getInteractWithHandDefault()).thenReturn(interactWithHand);
		when(upgradeItem.getInteractWithWorldDefault()).thenReturn(false);
		when(upgradeItem.getInteractWithFluidHandlersDefault()).thenReturn(!interactWithHand);

		ItemStack upgrade = mock(ItemStack.class);
		when(upgrade.getItem()).thenReturn(upgradeItem);
		when(upgrade.getOrDefault(anyDataComponentSupplier(), any())).thenAnswer(invocation -> invocation.getArgument(1));
		when(upgrade.getOrDefault(ModCoreDataComponents.IS_INPUT.get(), true)).thenReturn(input);

		return new PumpUpgradeWrapper(storageWrapper, upgrade, stack -> {
		});
	}

	private static void loadDefaultConfig(ModConfigSpec configSpec) {
		CommentedConfig config = CommentedConfig.inMemory();
		configSpec.correct(config);
		configSpec.acceptConfig(new IConfigSpec.ILoadedConfig() {
			@Override
			public CommentedConfig config() {
				return config;
			}

			@Override
			public void save() {
				// in-memory only
			}
		});
	}

	@SuppressWarnings("unchecked")
	private static <T> DataComponentType<? extends T> anyDataComponentSupplier() {
		return (DataComponentType<? extends T>) any(DataComponentType.class);
	}
}

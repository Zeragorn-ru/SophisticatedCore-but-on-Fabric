package net.p3pp3rf1y.sophisticatedcore.upgrades.pump;

import net.p3pp3rf1y.sophisticatedcore.upgrades.IStackableUpgradeWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankContainerHandler;
import net.p3pp3rf1y.sophisticatedcore.util.CapabilityHelper;
import net.p3pp3rf1y.sophisticatedcore.util.CoreFakePlayer;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

public class PumpUpgradeWrapper extends UpgradeWrapperBase<PumpUpgradeWrapper, PumpUpgradeItem> implements ITickableUpgrade, IStackableUpgradeWrapper {
	private int stackCount = 1;

	@Override
	public void setStackCount(int count) {
		stackCount = Math.max(1, count);
	}

	@Override
	public int getStackCount() {
		return stackCount;
	}

	private static final int DID_NOTHING_COOLDOWN_TIME = 40;
	private static final int HAND_INTERACTION_COOLDOWN_TIME = 3;
	private static final int WORLD_INTERACTION_COOLDOWN_TIME = 20;
	private static final int FLUID_HANDLER_INTERACTION_COOLDOWN_TIME = 20;
	private static final int PLAYER_SEARCH_RANGE = 3;
	private static final int PUMP_IN_WORLD_RANGE = 4;
	private static final int PUMP_IN_WORLD_RANGE_SQR = PUMP_IN_WORLD_RANGE * PUMP_IN_WORLD_RANGE;

	private long lastHandActionTime = -1;
	private final FluidFilterLogic fluidFilterLogic;
	private final PumpUpgradeConfig pumpUpgradeConfig;

	protected PumpUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		pumpUpgradeConfig = upgradeItem.getPumpUpgradeConfig();
		fluidFilterLogic = new FluidFilterLogic(pumpUpgradeConfig.filterSlots.get(), upgrade, upgradeSaveHandler);
	}

	@Override
	public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
		if (isInCooldown(level)) {
			return;
		}
		setCooldown(level,
				storageWrapper.getFluidHandler().map(storageFluidHandler -> tick(storageFluidHandler, entity, level, pos)).orElse(DID_NOTHING_COOLDOWN_TIME));
	}

	private int tick(Storage<FluidVariant> storageFluidHandler, @Nullable Entity entity, Level level, BlockPos pos) {
		if (shouldInteractWithHand()) {
			if (entity instanceof Player player) {
				if (handleFluidContainerInHands(player, storageFluidHandler)) {
					lastHandActionTime = level.getGameTime();
					return HAND_INTERACTION_COOLDOWN_TIME;
				}
			} else if (handleFluidContainersInHandsOfNearbyPlayers(level, pos, storageFluidHandler)) {
				lastHandActionTime = level.getGameTime();
				return HAND_INTERACTION_COOLDOWN_TIME;
			}
		}
		return handleInWorldInteractions(storageFluidHandler, entity, level, pos)
				.orElseGet(() -> lastHandActionTime + 10 * HAND_INTERACTION_COOLDOWN_TIME > level.getGameTime()
						? HAND_INTERACTION_COOLDOWN_TIME
						: DID_NOTHING_COOLDOWN_TIME);
	}

	private Optional<Integer> handleInWorldInteractions(Storage<FluidVariant> storageFluidHandler, @Nullable Entity entity, Level level,
			BlockPos pos) {
		if (shouldInteractWithWorld()) {
			Optional<Integer> newCooldown = interactWithWorld(level, pos, storageFluidHandler, entity);
			if (newCooldown.isPresent()) {
				return newCooldown;
			}
		}
		if (shouldInteractWithFluidHandlers()) {
			return interactWithAttachedFluidHandlers(level, pos, storageFluidHandler, entity instanceof Player player ? player : null);
		}
		return Optional.empty();
	}

	private Optional<Integer> interactWithAttachedFluidHandlers(Level level, BlockPos pos, Storage<FluidVariant> storageFluidHandler,
			@Nullable Player player) {
		for (Direction dir : Direction.values()) {
			BlockPos offsetPos = pos.offset(dir.getUnitVec3i());
			if (player != null && !WorldHelper.playerMayInteract(player, level, offsetPos)) {
				continue;
			}

			boolean successful = WorldHelper.getBlockEntity(level, offsetPos)
					.map(be -> CapabilityHelper.<Boolean>getFromFluidHandler(be, dir.getOpposite(), fluidHandler -> {
						if (isInput()) {
							return tryFluidTransfer(fluidHandler, storageFluidHandler, getMaxInOut());
						} else {
							return tryFluidTransfer(storageFluidHandler, fluidHandler, getMaxInOut());
						}
					}, false)).orElse(false);
			if (successful) {
				return Optional.of(FLUID_HANDLER_INTERACTION_COOLDOWN_TIME);
			}
		}

		return Optional.empty();
	}

	private long getMaxInOut() {
		return Math.max(FluidConstants.BUCKET, (long) pumpUpgradeConfig.maxInputOutput.get() * TankContainerHandler.MILLIBUCKET
				* storageWrapper.getFluidTransferScale() * getAdjustedStackMultiplier(storageWrapper)) * stackCount;
	}

	public int getAdjustedStackMultiplier(IStorageWrapper storageWrapper) {
		return 1 + (int) (pumpUpgradeConfig.stackMultiplierRatio.get() * (storageWrapper.getInventoryHandler().getStackSizeMultiplier() - 1));
	}

	private Optional<Integer> interactWithWorld(Level level, BlockPos pos, Storage<FluidVariant> storageFluidHandler, @Nullable Entity entity) {
		Optional<Player> interactingPlayer = getInteractingPlayer(level, pos, entity);
		if (interactingPlayer.isEmpty()) {
			return Optional.empty();
		}

		Player player = interactingPlayer.get();
		if (isInput()) {
			return fillFromBlockInRange(level, pos, storageFluidHandler, player);
		} else {
			for (Direction dir : Direction.values()) {
				BlockPos offsetPos = pos.offset(dir.getUnitVec3i());
				if (placeFluidInWorld(level, storageFluidHandler, dir, offsetPos, player)) {
					return Optional.of(WORLD_INTERACTION_COOLDOWN_TIME);
				}
			}
		}
		return Optional.empty();
	}

	private Optional<Player> getInteractingPlayer(Level level, BlockPos pos, @Nullable Entity entity) {
		if (entity instanceof Player player) {
			return Optional.of(player);
		}

		if (level instanceof ServerLevel serverLevel) {
			CoreFakePlayer fakePlayer = CoreFakePlayer.get(serverLevel);
			fakePlayer.setPosition(Vec3.atCenterOf(pos));
			return Optional.of(fakePlayer);
		}

		return Optional.empty();
	}

	private boolean placeFluidInWorld(Level level, Storage<FluidVariant> storageFluidHandler, Direction dir, BlockPos offsetPos, Player player) {
		if (dir != Direction.UP) {
			try (Transaction tx = Transaction.openOuter()) {
				for (StorageView<FluidVariant> tank : storageFluidHandler) {
					FluidVariant tankFluid = tank.getResource();
					if (!tank.isResourceBlank() && fluidFilterLogic.fluidMatches(tankFluid) && WorldHelper.playerMayInteract(player, offsetPos)
							&& isValidForFluidPlacement(level, offsetPos)
							&& storageFluidHandler.extract(tankFluid, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET
							&& tryPlaceFluid(tankFluid, level, InteractionHand.MAIN_HAND, offsetPos, player)) {
						tx.commit();
						return true;
					}
				}
			}
		}
		return false;
	}

	/**
	 * Equivalent of NeoForge FluidUtil.tryPlaceFluid / vanilla BucketItem#emptyContents: places a source block of the fluid at the position.
	 */
	private static boolean tryPlaceFluid(FluidVariant fluidVariant, Level level, InteractionHand hand, BlockPos pos, Player player) {
		Fluid fluid = fluidVariant.getFluid();
		if (!(fluid instanceof FlowingFluid flowingFluid)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		boolean replaceable = state.canBeReplaced(fluid);
		boolean canPlaceInContainer = state.getBlock() instanceof LiquidBlockContainer container && container.canPlaceLiquid(player, level, pos, state, fluid);
		if (!state.isAir() && !replaceable && !canPlaceInContainer) {
			return false;
		}
		if (level.isClientSide()) {
			return true;
		}
		if (fluid.is(FluidTags.WATER) && Boolean.TRUE.equals(level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos))) {
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
			return true;
		}
		if (state.getBlock() instanceof LiquidBlockContainer container && canPlaceInContainer) {
			container.placeLiquid(level, pos, state, flowingFluid.getSource(false));
			playEmptySound(level, pos, fluid);
			return true;
		}
		if (replaceable && !state.liquid()) {
			level.destroyBlock(pos, true);
		}
		if (level.setBlock(pos, fluid.defaultFluidState().createLegacyBlock(), Block.UPDATE_ALL_IMMEDIATE) || state.getFluidState().isSource()) {
			playEmptySound(level, pos, fluid);
			return true;
		}
		return false;
	}

	private static void playEmptySound(Level level, BlockPos pos, Fluid fluid) {
		level.playSound(null, pos, fluid.is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
	}

	private boolean isValidForFluidPlacement(Level level, BlockPos offsetPos) {
		BlockState blockState = level.getBlockState(offsetPos);
		return blockState.isAir() || (!blockState.getFluidState().isEmpty() && !blockState.getFluidState().isSource());
	}

	private Optional<Integer> fillFromBlockInRange(Level level, BlockPos basePos, Storage<FluidVariant> storageFluidHandler, Player player) {
		LinkedList<BlockPos> nextPositions = new LinkedList<>();
		Set<BlockPos> searchedPositions = new HashSet<>();
		nextPositions.add(basePos);

		while (!nextPositions.isEmpty()) {
			BlockPos pos = nextPositions.poll();
			if (fillFromBlock(level, pos, storageFluidHandler, player)) {
				return Optional.of((int) (Math.max(1, Math.sqrt(basePos.distSqr(pos))) * WORLD_INTERACTION_COOLDOWN_TIME));
			}

			for (Direction dir : Direction.values()) {
				BlockPos offsetPos = pos.offset(dir.getUnitVec3i());
				if (!searchedPositions.contains(offsetPos)) {
					searchedPositions.add(offsetPos);
					if (basePos.distSqr(offsetPos) < PUMP_IN_WORLD_RANGE_SQR) {
						nextPositions.add(offsetPos);
					}
				}
			}
		}
		return Optional.empty();
	}

	private boolean fillFromBlock(Level level, BlockPos pos, Storage<FluidVariant> storageFluidHandler, Player player) {
		if (!WorldHelper.playerMayInteract(player, pos)) {
			return false;
		}

		FluidState fluidState = level.getFluidState(pos);
		if (!fluidState.isEmpty() && fluidState.isSource()) {
			BlockState state = level.getBlockState(pos);
			Block block = state.getBlock();
			if (block instanceof BucketPickup bucketPickup) {
				return pickupBlock(level, pos, storageFluidHandler, bucketPickup, fluidState, state, player);
			}
			Storage<FluidVariant> fluidHandler = FluidStorage.SIDED.find(level, pos, (Direction) null);
			if (fluidHandler == null) {
				return false;
			}
			return tryFluidTransfer(fluidHandler, storageFluidHandler);
		}
		return false;
	}

	private static boolean pickupBlock(Level level, BlockPos pos, Storage<FluidVariant> storageFluidHandler, BucketPickup bucketPickup,
			FluidState fluidState, BlockState state, Player player) {
		Fluid fluid = fluidState.getType();
		try (Transaction tx = Transaction.openOuter()) {
			if (storageFluidHandler.insert(FluidVariant.of(fluid), FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
				bucketPickup.pickupBlock(player, level, pos, state);
				tx.commit();
				return true;
			}
		}
		return false;
	}

	private boolean handleFluidContainersInHandsOfNearbyPlayers(Level level, BlockPos pos, Storage<FluidVariant> storageFluidHandler) {
		AABB searchBox = new AABB(pos).inflate(PLAYER_SEARCH_RANGE);
		for (Player player : level.players()) {
			if (searchBox.contains(player.getX(), player.getY(), player.getZ()) && handleFluidContainerInHands(player, storageFluidHandler)) {
				return true;
			}
		}
		return false;
	}

	private boolean handleFluidContainerInHands(Player player, Storage<FluidVariant> storageFluidHandler) {
		return handleFluidContainerInHand(storageFluidHandler, player, InteractionHand.MAIN_HAND)
				|| handleFluidContainerInHand(storageFluidHandler, player, InteractionHand.OFF_HAND);
	}

	private boolean handleFluidContainerInHand(Storage<FluidVariant> storageFluidHandler, Player player, InteractionHand hand) {
		ItemStack itemInHand = player.getItemInHand(hand);
		if (itemInHand.getCount() != 1 || itemInHand == storageWrapper.getWrappedStorageStack()) {
			return false;
		}
		LinkedStorageEndpointData endpoint = itemInHand.get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());
		if (endpoint != null && storageWrapper.getContentsUuid().filter(endpoint.groupId()::equals).isPresent()) {
			return false;
		}
		// The hand context writes the container item back into the player's hand when the transfer commits.
		Storage<FluidVariant> itemFluidHandler = ContainerItemContext.ofPlayerHand(player, hand).find(FluidStorage.ITEM);
		if (itemFluidHandler == null) {
			return false;
		}
		if (isInput()) {
			return tryFluidTransfer(itemFluidHandler, storageFluidHandler);
		} else {
			return tryFluidTransfer(storageFluidHandler, itemFluidHandler);
		}
	}

	private boolean tryFluidTransfer(Storage<FluidVariant> fluidHandler, Storage<FluidVariant> storageFluidHandler) {
		return tryFluidTransfer(fluidHandler, storageFluidHandler, FluidConstants.BUCKET);
	}

	private boolean tryFluidTransfer(Storage<FluidVariant> source, Storage<FluidVariant> target, long maxDrain) {
		for (StorageView<FluidVariant> sourceView : source) {
			FluidVariant sourceFluid = sourceView.getResource();
			if (!sourceView.isResourceBlank() && fluidFilterLogic.fluidMatches(sourceFluid)) {
				try (Transaction tx = Transaction.openOuter()) {
					long inserted = target.insert(sourceFluid, Math.min(maxDrain, sourceView.getAmount()), tx);
					if (inserted <= 0) {
						continue;
					}
					if (source.extract(sourceFluid, inserted, tx) == inserted) {
						tx.commit();
						return true;
					}
				}
			}
		}
		return false;
	}

	public void setIsInput(boolean input) {
		upgrade.set(ModCoreDataComponents.IS_INPUT.get(), input);
		save();
	}

	public boolean isInput() {
		return upgrade.getOrDefault(ModCoreDataComponents.IS_INPUT.get(), true);
	}

	public FluidFilterLogic getFluidFilterLogic() {
		return fluidFilterLogic;
	}

	public void setInteractWithHand(boolean interactWithHand) {
		upgrade.set(ModCoreDataComponents.INTERACT_WITH_HAND.get(), interactWithHand);
		save();
	}

	public boolean shouldInteractWithHand() {
		return upgrade.getOrDefault(ModCoreDataComponents.INTERACT_WITH_HAND.get(), upgradeItem.getInteractWithHandDefault());
	}

	public void setInteractWithWorld(boolean interactWithWorld) {
		upgrade.set(ModCoreDataComponents.INTERACT_WITH_WORLD.get(), interactWithWorld);
		save();
	}

	public boolean shouldInteractWithWorld() {
		return upgrade.getOrDefault(ModCoreDataComponents.INTERACT_WITH_WORLD.get(), upgradeItem.getInteractWithWorldDefault());
	}

	public void setInteractWithFluidHandlers(boolean interactWithFluidHandlers) {
		upgrade.set(ModCoreDataComponents.INTERACT_WITH_FLUID_HANDLERS.get(), interactWithFluidHandlers);
		save();
	}

	public boolean shouldInteractWithFluidHandlers() {
		return upgrade.getOrDefault(ModCoreDataComponents.INTERACT_WITH_FLUID_HANDLERS.get(), upgradeItem.getInteractWithFluidHandlersDefault());
	}
}

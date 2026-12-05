package net.p3pp3rf1y.sophisticatedcore.upgrades.xppump;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankContainerHandler;
import net.p3pp3rf1y.sophisticatedcore.util.ItemResourceHelper;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class XpPumpUpgradeWrapper extends UpgradeWrapperBase<XpPumpUpgradeWrapper, XpPumpUpgradeItem> implements ITickableUpgrade {
	private static final int DEFAULT_LEVEL = 10;
	private static final int COOLDOWN = 5;
	private static final int ALL_LEVELS = 10000;
	private static final int PLAYER_SEARCH_RANGE = 3;

	private final XpPumpUpgradeConfig xpPumpUpgradeConfig;

	protected XpPumpUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		xpPumpUpgradeConfig = upgradeItem.getXpPumpUpgradeConfig();
	}

	@Override
	public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
		if (isInCooldown(level)) {
			return;
		}

		if (entity instanceof Player player) {
			interactWithPlayer(player);
			mendItems(player);
		} else {
			AABB searchBox = new AABB(pos).inflate(PLAYER_SEARCH_RANGE);
			for (Player player : level.players()) {
				if (searchBox.contains(player.getX(), player.getY(), player.getZ())) {
					interactWithPlayer(player);
					mendItems(player);
				}
			}
		}

		setCooldown(level, COOLDOWN);
	}

	private void mendItems(Player player) {
		if (!xpPumpUpgradeConfig.mendingOn.get() || !shouldMendItems()) {
			return;
		}

		getRandomDamagedItemWithMending(player).ifPresent(itemInfo -> {
			SingleSlotStorage<ItemVariant> handlerSlot = itemInfo.handler.getSlot(itemInfo.slot);
			ItemStack itemStack = handlerSlot.getResource().toStack((int) handlerSlot.getAmount());
			if (!itemStack.isEmpty() && itemStack.isDamaged() && getXpRepairRatio(player, itemStack) > 0) {
				float xpToTryDrain = Math.min(xpPumpUpgradeConfig.maxXpPointsPerMending.get(), itemStack.getDamageValue() / getXpRepairRatio(player, itemStack));
				if (xpToTryDrain > 0) {
					storageWrapper.getFluidHandler().ifPresent(fluidHandler -> {
						long extracted;
						try (Transaction tx = Transaction.openOuter()) {
							extracted = fluidHandler.extract(ModFluids.EXPERIENCE_TAG, experienceToDroplets(xpToTryDrain), tx, false);
							if (extracted == 0) {
								return;
							}
							tx.commit();
						}
						float xpDrained = dropletsToExperience(extracted);
						int durabilityToRepair = (int) (xpDrained * getXpRepairRatio(player, itemStack));
						itemStack.setDamageValue(itemStack.getDamageValue() - durabilityToRepair);
						InventoryHelper.set(itemInfo.handler, itemInfo.slot, ItemVariant.of(itemStack), itemStack.getCount());
					});
				}
			}
		});
	}

	private Optional<DamagedItemInfo> getRandomDamagedItemWithMending(Player player) {
		List<DamagedItemInfo> matchingItems = new ArrayList<>();
		List<SlottedStorage<ItemVariant>> equipmentHandlers = InventoryHelper.getEquipmentItemHandlersFromPlayer(player);

		for (SlottedStorage<ItemVariant> handler : equipmentHandlers) {
			for (int slot = 0; slot < handler.getSlotCount(); slot++) {
				SingleSlotStorage<ItemVariant> handlerSlot = handler.getSlot(slot);
				ItemVariant resource = handlerSlot.getResource();
				long amount = handlerSlot.getAmount();
				if (ItemResourceHelper.isDamageable(resource)) {
					ItemStack stack = resource.toStack((int) amount);
					if (stack.isDamaged()) {
						ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

						for (Object2IntMap.Entry<Holder<Enchantment>> enchantmentEntry : enchantments.entrySet()) {
							Holder<Enchantment> enchantmentHolder = enchantmentEntry.getKey();
							Enchantment enchantment = enchantmentHolder.value();

							if (enchantment.effects().has(EnchantmentEffectComponents.REPAIR_WITH_XP)) {
								matchingItems.add(new DamagedItemInfo(handler, slot));
							}
						}
					}
				}
			}
		}

		return Util.getRandomSafe(matchingItems, player.getRandom());
	}

	private record DamagedItemInfo(SlottedStorage<ItemVariant> handler, int slot) {
	}

	/**
	 * Experience is stored as fluid droplets; XpHelper works in millibuckets.
	 */
	private static long experienceToDroplets(float xp) {
		return (long) XpHelper.experienceToLiquid(xp) * TankContainerHandler.MILLIBUCKET;
	}

	private static float dropletsToExperience(long droplets) {
		return XpHelper.liquidToExperience((int) (droplets / TankContainerHandler.MILLIBUCKET));
	}

	/**
	 * Durability repaired per xp point; vanilla computes it from the stack's repair_with_xp enchantment effects (2 for Mending),
	 * which is what NeoForge's getXpRepairRatio defaulted to.
	 */
	private static float getXpRepairRatio(Player player, ItemStack stack) {
		if (player.level() instanceof ServerLevel serverLevel) {
			return EnchantmentHelper.modifyDurabilityToRepairFromXp(serverLevel, stack, 100) / 100F;
		}
		return 2F;
	}

	private void interactWithPlayer(Player player) {
		storageWrapper.getFluidHandler().ifPresent(fluidHandler -> {
			int level = getLevel();
			AutomationDirection direction = getDirection();
			if (direction == AutomationDirection.OFF) {
				return;
			}

			if ((direction == AutomationDirection.INPUT || direction == AutomationDirection.KEEP)
					&& (level < player.experienceLevel || (level == player.experienceLevel && player.experienceProgress > 0))) {
				tryFillTankWithPlayerExperience(player, fluidHandler, level, false);
			} else if ((direction == AutomationDirection.OUTPUT || direction == AutomationDirection.KEEP) && level > player.experienceLevel) {
				tryGivePlayerExperienceFromTank(player, fluidHandler, level, false);
			}
		});
	}

	private void tryGivePlayerExperienceFromTank(Player player, IStorageFluidHandler fluidHandler, int stopAtLevel) {
		tryGivePlayerExperienceFromTank(player, fluidHandler, stopAtLevel, true);
	}

	private void tryGivePlayerExperienceFromTank(Player player, IStorageFluidHandler fluidHandler, int stopAtLevel, boolean ignoreInOutLimit) {
		int maxXpPointsToGive = XpHelper.getExperienceForLevel(stopAtLevel) - XpHelper.getPlayerTotalExperience(player);
		try (Transaction tx = Transaction.openOuter()) {
			long extracted = fluidHandler.extract(ModFluids.EXPERIENCE_TAG, experienceToDroplets(maxXpPointsToGive), tx, ignoreInOutLimit);
			if (extracted > 0) {
				tx.commit();
				player.giveExperiencePoints((int) dropletsToExperience(extracted));
			}
		}
	}

	private void tryFillTankWithPlayerExperience(Player player, IStorageFluidHandler fluidHandler, int stopAtLevel) {
		tryFillTankWithPlayerExperience(player, fluidHandler, stopAtLevel, true);
	}

	private void tryFillTankWithPlayerExperience(Player player, IStorageFluidHandler fluidHandler, int stopAtLevel, boolean ignoreInOutLimit) {
		int maxXpPointsToTake = XpHelper.getPlayerTotalExperience(player) - XpHelper.getExperienceForLevel(stopAtLevel);
		try (Transaction tx = Transaction.openOuter()) {
			long filled = fluidHandler.insert(ModFluids.EXPERIENCE_TAG, experienceToDroplets(maxXpPointsToTake), ModFluids.XP_STILL.get(), tx,
					ignoreInOutLimit);
			if (filled > 0) {
				tx.commit();
				player.giveExperiencePoints((int) -dropletsToExperience(filled));
			}
		}
	}

	public void takeLevelsFromPlayer(Player player) {
		storageWrapper.getFluidHandler()
				.ifPresent(fluidHandler -> tryFillTankWithPlayerExperience(player, fluidHandler, Math.max(player.experienceLevel - getLevelsToStore(), 0)));
	}

	public void takeAllExperienceFromPlayer(Player player) {
		storageWrapper.getFluidHandler().ifPresent(fluidHandler -> tryFillTankWithPlayerExperience(player, fluidHandler, 0));
	}

	public void giveLevelsToPlayer(Player player) {
		storageWrapper.getFluidHandler()
				.ifPresent(fluidHandler -> tryGivePlayerExperienceFromTank(player, fluidHandler, player.experienceLevel + getLevelsToTake()));
	}

	public void giveAllExperienceToPlayer(Player player) {
		storageWrapper.getFluidHandler().ifPresent(fluidHandler -> tryGivePlayerExperienceFromTank(player, fluidHandler, ALL_LEVELS));
	}

	public AutomationDirection getDirection() {
		return upgrade.getOrDefault(ModCoreDataComponents.AUTOMATION_DIRECTION.get(), AutomationDirection.INPUT);
	}

	public void setDirection(AutomationDirection direction) {
		upgrade.set(ModCoreDataComponents.AUTOMATION_DIRECTION.get(), direction);
		save();
	}

	public void setLevel(int level) {
		upgrade.set(ModCoreDataComponents.LEVEL.get(), level);
		save();
	}

	public int getLevel() {
		return upgrade.getOrDefault(ModCoreDataComponents.LEVEL.get(), DEFAULT_LEVEL);
	}

	public void setLevelsToStore(int levelsToStore) {
		upgrade.set(ModCoreDataComponents.LEVELS_TO_STORE.get(), levelsToStore);
		save();
	}

	public int getLevelsToStore() {
		return upgrade.getOrDefault(ModCoreDataComponents.LEVELS_TO_STORE.get(), 1);
	}

	public void setLevelsToTake(int levelsToTake) {
		upgrade.set(ModCoreDataComponents.LEVELS_TO_TAKE.get(), levelsToTake);
		save();
	}

	public int getLevelsToTake() {
		return upgrade.getOrDefault(ModCoreDataComponents.LEVELS_TO_TAKE.get(), 1);
	}

	public boolean shouldMendItems() {
		return upgrade.getOrDefault(ModCoreDataComponents.MEND_ITEMS.get(), true);
	}

	public void setMendItems(boolean mendItems) {
		upgrade.set(ModCoreDataComponents.MEND_ITEMS.get(), mendItems);
		save();
	}
}

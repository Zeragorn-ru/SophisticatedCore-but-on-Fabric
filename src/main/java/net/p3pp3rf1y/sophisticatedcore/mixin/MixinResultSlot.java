package net.p3pp3rf1y.sophisticatedcore.mixin;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.crafting.ItemCraftedEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge fired PlayerEvent.ItemCraftedEvent from ResultSlot.checkTakeAchievements (via CommonHooks);
 * vanilla 26.2 has no such event, so this mixin re-fires it here. checkTakeAchievements runs for both
 * the single-take and the quick-craft paths.
 */
@Mixin(ResultSlot.class)
public abstract class MixinResultSlot {
	@Accessor("player")
	abstract Player sophisticatedcore$getPlayer();

	@Accessor("craftSlots")
	abstract CraftingContainer sophisticatedcore$getContainer();

	@Inject(method = "checkTakeAchievements", at = @At("TAIL"))
	private void sophisticatedcore$onItemCrafted(ItemStack carried, CallbackInfo ci) {
		if (!carried.isEmpty()) {
			ItemCraftedEvent.onItemCrafted(carried, sophisticatedcore$getPlayer(), sophisticatedcore$getContainer());
		}
	}
}

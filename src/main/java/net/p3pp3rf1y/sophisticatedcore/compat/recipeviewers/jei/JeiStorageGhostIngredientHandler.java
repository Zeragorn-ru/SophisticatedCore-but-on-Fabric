package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.IFilterSlot;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.SetGhostSlotPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JeiStorageGhostIngredientHandler<S extends StorageScreenBase<?>> implements IGhostIngredientHandler<S> {
	@Override
	public <I> List<Target<I>> getTargetsTyped(S gui, ITypedIngredient<I> ingredient, boolean doStart) {
		List<Target<I>> targets = new ArrayList<>();
		// TODO(port): fluid ghost targets for pump/void filters (NeoForge FluidStack / NeoForgeTypes.FLUID_STACK); needs Fabric FluidVariant + JEI fabric FabricTypes
		if (ingredient.getType() == VanillaTypes.ITEM_STACK) {
			StorageContainerMenuBase<?> container = gui.getMenu();
			ingredient.getItemStack().ifPresent(ghostStack -> container.getOpenContainer().ifPresent(c -> c.getSlots().forEach(s -> {
				if (s instanceof IFilterSlot && s.mayPlace(ghostStack)) {
					targets.add(new Target<>() {
						@Override
						public Rect2i getArea() {
							return new Rect2i(gui.getGuiLeft() + s.x, gui.getGuiTop() + s.y, 17, 17);
						}

						@Override
						public void accept(I i) {
							ClientPlayNetworking.send(new SetGhostSlotPayload(ghostStack, s.index));
						}
					});
				}
			})));
		}
		return targets;
	}

	@Override
	public void onComplete() {
		// noop
	}

	@Override
	public <I> boolean quickMove(S gui, ITypedIngredient<I> ingredient) {
		if (ingredient.getType() != VanillaTypes.ITEM_STACK) {
			return false;
		}

		return ingredient.getItemStack().map(stack -> {
			Optional<Slot> target = gui.getMenu().getOpenContainer().flatMap(container -> container.getSlots().stream()
					.filter(slot -> slot instanceof IFilterSlot && slot.isActive() && slot.getItem().isEmpty() && slot.mayPlace(stack)).findFirst());
			target.ifPresent(slot -> ClientPlayNetworking.send(new SetGhostSlotPayload(stack, slot.index)));
			return target.isPresent();
		}).orElse(false);
	}
}

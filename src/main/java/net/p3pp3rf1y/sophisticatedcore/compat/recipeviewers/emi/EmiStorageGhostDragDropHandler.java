package net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.emi;

import com.google.common.collect.Maps;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.IFilterSlot;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.SetGhostSlotPayload;

import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;

public class EmiStorageGhostDragDropHandler<T extends StorageScreenBase<?>> implements EmiDragDropHandler<T> {
	private final BiFunction<T, EmiIngredient, Map<Bounds, Consumer<EmiIngredient>>> bounds;

	public EmiStorageGhostDragDropHandler() {
		this.bounds = (screen, ingredient) -> {
			Map<Bounds, Consumer<EmiIngredient>> map = Maps.newHashMap();
			if (ingredient.getEmiStacks().isEmpty()) {
				return map;
			}

			EmiStack emiGhostStack = ingredient.getEmiStacks().getFirst();
			if (!emiGhostStack.isEmpty()) {
				ItemStack ghostStack = emiGhostStack.getItemStack();
				// TODO(port): fluid ghost targets for pump filters need Fabric FluidVariant support
				screen.getMenu().getOpenContainer().ifPresent(c -> c.getSlots().forEach(s -> {
					if (s instanceof IFilterSlot && s.mayPlace(ghostStack)) {
						map.put(
								new Bounds(screen.getLeftX() + s.x, screen.getTopY() + s.y, 18, 18),
								(i) -> ClientPlayNetworking.send(new SetGhostSlotPayload(ghostStack, s.index)));
					}
				}));
			}
			return map;
		};
	}

	@Override
	public boolean dropStack(T screen, EmiIngredient stack, int x, int y) {
		Map<Bounds, Consumer<EmiIngredient>> bounds = this.bounds.apply(screen, stack);
		for (Bounds b : bounds.keySet()) {
			if (b.contains(x, y)) {
				bounds.get(b).accept(stack);
				return true;
			}
		}
		return false;
	}

	@Override
	public void render(T screen, EmiIngredient dragged, GuiGraphicsExtractor draw, int mouseX, int mouseY, float delta) {
		for (Bounds b : this.bounds.apply(screen, dragged).keySet()) {
			draw.fill(b.x(), b.y(), b.x() + b.width(), b.y() + b.height(), 0x8822BB33);
		}
	}
}

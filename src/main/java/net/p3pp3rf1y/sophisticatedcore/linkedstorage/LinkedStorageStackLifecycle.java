package net.p3pp3rf1y.sophisticatedcore.linkedstorage;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;

import java.util.Optional;

public final class LinkedStorageStackLifecycle {
	private LinkedStorageStackLifecycle() {
	}

	public static EnderLinkerStackState classifyLinker(ItemStack stack) {
		EnderLinkerTargetData linkerTarget = stack.get(ModCoreDataComponents.ENDER_LINKER_TARGET.get());
		EnderLinkPendingCraftData pendingCraft = stack.get(ModCoreDataComponents.ENDER_LINK_PENDING_CRAFT.get());
		if (linkerTarget != null && pendingCraft != null) {
			throw new IllegalStateException("Ender linker cannot be both linked and pending crafting");
		}
		if (linkerTarget != null) {
			return EnderLinkerStackState.TARGET;
		}
		return pendingCraft == null ? EnderLinkerStackState.UNLINKED : EnderLinkerStackState.PENDING_CRAFT;
	}

	public static LinkedStorageEndpointStackState classifyEndpoint(ItemStack stack) {
		return stack.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get()) ? LinkedStorageEndpointStackState.ENDPOINT : LinkedStorageEndpointStackState.UNLINKED;
	}

	public static Optional<LinkedStorageEndpointRole> getEndpointRole(ItemStack stack) {
		if (classifyEndpoint(stack) != LinkedStorageEndpointStackState.ENDPOINT) {
			return Optional.empty();
		}
		return Optional.of(Boolean.TRUE.equals(stack.get(ModCoreDataComponents.LINKED_STORAGE_PRIMARY_ENDPOINT.get()))
				? LinkedStorageEndpointRole.PRIMARY
				: LinkedStorageEndpointRole.SECONDARY);
	}

	public static void clear(ItemStack stack) {
		stack.remove(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());
		stack.remove(ModCoreDataComponents.LINKED_STORAGE_PRIMARY_ENDPOINT.get());
		stack.remove(ModCoreDataComponents.LINKED_STORAGE_RENDER_REVISION.get());
		stack.remove(ModCoreDataComponents.ENDER_LINKER_TARGET.get());
		stack.remove(ModCoreDataComponents.ENDER_LINK_PENDING_CRAFT.get());
		stack.remove(DataComponents.MAX_STACK_SIZE); // undo the stack-size 1 applied to pending-craft stacks
	}
}

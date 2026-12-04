package net.p3pp3rf1y.sophisticatedcore.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.api.IStashStorageItem;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.ContainerScreenAccess;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiSoundHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.TranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.client.init.ModParticles;
import net.p3pp3rf1y.sophisticatedcore.client.render.ItemDisplayPreviewRenderer;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import org.lwjgl.glfw.GLFW;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class ClientEventHandler {
	private ClientEventHandler() {
	}

	private static final int MIDDLE_BUTTON = 2;
	private static final KeyMapping.Category SOPHISTICATEDCORE_CATEGORY = new KeyMapping.Category(SophisticatedCore.getIdentifier("main"));
	// TODO(port): NeoForge KeyConflictContext is not ported; the screen type checks in the handlers below take its place
	public static final KeyMapping SORT_KEYBIND = new KeyMapping(TranslationHelper.INSTANCE.translKeybind("sort"),
			InputConstants.Type.MOUSE, MIDDLE_BUTTON, SOPHISTICATEDCORE_CATEGORY);
	public static final KeyMapping TRANSFER_TO_STORAGE_KEYBIND = new KeyMapping(TranslationHelper.INSTANCE.translKeybind("transfer_to_storage"),
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, SOPHISTICATEDCORE_CATEGORY);
	public static final KeyMapping TRANSFER_TO_INVENTORY_KEYBIND = new KeyMapping(TranslationHelper.INSTANCE.translKeybind("transfer_to_inventory"),
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, SOPHISTICATEDCORE_CATEGORY);

	/**
	 * Registers all client-side handlers. Called from the client entrypoint.
	 */
	public static void register() {
		ModParticles.register();
		registerKeyMappings();
		registerPictureInPictureRenderers();

		net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER.put(SophisticatedCore.getIdentifier("ender_linker_bound"), EnderLinkerBound.MAP_CODEC);
		// TODO(port): XP fluid client rendering (IClientFluidTypeExtensions + RegisterFluidModelsEvent) via Fabric fluid render registry
		// TODO(port): THICK_HIGHLIGHT_PIPELINE registration (was RegisterRenderPipelinesEvent)
		// TODO(port): StorageSoundHandler.tick (was LevelTickEvent.Post) and onWorldUnload (was LevelEvent.Unload) need Fabric hooks
		// TODO(port): RecipesReceivedEvent -> RecipeHelper.setRecipes(RecipeMap); no Fabric event for this yet
		// TODO(port): BlockHighlightRenderer.submit (was SubmitCustomGeometryEvent) needs a Fabric world render hook

		ClientTickEvents.END_CLIENT_TICK.register(client -> ItemStackKey.clearCache());
		ItemTooltipCallback.EVENT.register(ClientEventHandler::onItemTooltip);
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !handleGuiKeyPress(s, event));
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !handleGuiMouseKeyPress(s, event));
			ScreenEvents.afterExtract(screen).register((s, guiGraphics, mouseX, mouseY, partialTick) -> onDrawScreen(s, guiGraphics, mouseX, mouseY));
			ScreenEvents.afterForeground(screen).register((s, guiGraphics, mouseX, mouseY, partialTick) -> onScreenForeground(s, guiGraphics));
		});
	}

	private static void registerKeyMappings() {
		KeyMappingHelper.registerKeyMapping(SORT_KEYBIND);
		KeyMappingHelper.registerKeyMapping(TRANSFER_TO_STORAGE_KEYBIND);
		KeyMappingHelper.registerKeyMapping(TRANSFER_TO_INVENTORY_KEYBIND);
	}

	private static void registerPictureInPictureRenderers() {
		PictureInPictureRendererRegistry.register(context -> new ItemDisplayPreviewRenderer());
	}

	/**
	 * @return true if the key press was handled and should not reach the screen
	 */
	public static boolean handleGuiKeyPress(Screen screen, KeyEvent event) {
		InputConstants.Key key = InputConstants.getKey(event);
		boolean shiftDown = Minecraft.getInstance().hasShiftDown() || (event.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
		if (SORT_KEYBIND.matches(key) && tryCallSort(screen)) {
			GuiSoundHelper.playButtonClickSound();
			return true;
		} else if (isActiveAndMatchesIgnoringShift(TRANSFER_TO_STORAGE_KEYBIND, key) && tryCallTransferToStorage(screen, !shiftDown)) {
			GuiSoundHelper.playButtonClickSound();
			return true;
		} else if (isActiveAndMatchesIgnoringShift(TRANSFER_TO_INVENTORY_KEYBIND, key) && tryCallTransferToInventory(screen, !shiftDown)) {
			GuiSoundHelper.playButtonClickSound();
			return true;
		}
		return false;
	}

	/**
	 * @return true if the mouse click was handled and should not reach the screen
	 */
	public static boolean handleGuiMouseKeyPress(Screen screen, MouseButtonEvent event) {
		InputConstants.Key input = InputConstants.Type.MOUSE.getOrCreate(event.button());
		if (SORT_KEYBIND.matches(input) && tryCallSort(screen)) {
			GuiSoundHelper.playButtonClickSound();
			return true;
		} else if (isActiveAndMatchesIgnoringShift(TRANSFER_TO_STORAGE_KEYBIND, input)
				&& tryCallTransferToStorage(screen, !Minecraft.getInstance().hasShiftDown())) {
			GuiSoundHelper.playButtonClickSound();
			return true;
		} else if (isActiveAndMatchesIgnoringShift(TRANSFER_TO_INVENTORY_KEYBIND, input)
				&& tryCallTransferToInventory(screen, !Minecraft.getInstance().hasShiftDown())) {
			GuiSoundHelper.playButtonClickSound();
			return true;
		}
		return false;
	}

	public static boolean isActiveAndMatchesIgnoringShift(KeyMapping keyMapping, InputConstants.Key key) {
		Minecraft mc = Minecraft.getInstance();
		return keyMapping.matches(key)
				|| key != InputConstants.UNKNOWN && key.equals(KeyMappingHelper.getBoundKeyOf(keyMapping))
						&& mc.hasShiftDown() && !mc.hasControlDown() && !mc.hasAltDown();
	}

	private static boolean tryCallTransferToStorage(Screen gui, boolean transferAll) {
		if (gui instanceof StorageScreenBase<?> screen) {
			screen.getMenu().transferItemsToStorage(transferAll);
			return true;
		}
		return false;
	}

	private static boolean tryCallTransferToInventory(Screen gui, boolean transferAll) {
		if (gui instanceof StorageScreenBase<?> screen) {
			screen.getMenu().transferItemsToPlayerInventory(transferAll);
			return true;
		}
		return false;
	}

	private static boolean tryCallSort(Screen gui) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.containerMenu instanceof StorageContainerMenuBase<?> container && gui instanceof StorageScreenBase<?> screen) {
			MouseHandler mh = mc.mouseHandler;
			double mouseX = mh.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
			double mouseY = mh.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
			Slot selectedSlot = screen.getHoveredSlot(mouseX, mouseY);
			if (selectedSlot == null || container.isNotPlayersInventorySlot(selectedSlot.index)) {
				container.sort();
				return true;
			}
		}
		return false;
	}

	private static void onDrawScreen(Screen gui, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (!(gui instanceof AbstractContainerScreen<?> containerGui) || gui instanceof CreativeModeInventoryScreen || mc.player == null) {
			return;
		}
		ItemStack held = containerGui.getMenu().getCarried();
		if (!held.isEmpty()) {
			renderStashTooltip(guiGraphics, mouseX, mouseY, containerGui, held);
		}
	}

	private static void onScreenForeground(Screen screen, GuiGraphicsExtractor guiGraphics) {
		Minecraft mc = Minecraft.getInstance();
		if (!(screen instanceof AbstractContainerScreen<?> containerGui)) {
			return;
		}
		if (containerGui instanceof CreativeModeInventoryScreen || mc.player == null) {
			return;
		}
		AbstractContainerMenu menu = containerGui.getMenu();
		LinkerCraftingDiagnostics.requestIfChanged(menu);
		renderLinkerCraftingDiagnostics(guiGraphics, menu);
		ItemStack held = menu.getCarried();
		if (held.isEmpty()) {
			return;
		}

		Slot under = ContainerScreenAccess.getSlotUnderMouse(containerGui);
		for (Slot s : menu.slots) {
			ItemStack stack = s.getItem();
			if (s == under || stack.isEmpty()) {
				continue;
			}
			getStashResult(stack, held).filter(stashResult -> s.mayPickup(mc.player))
					.ifPresent(stashResult -> renderStashSign(mc, guiGraphics, containerGui, s, stack, stashResult));
		}
	}

	private static void renderLinkerCraftingDiagnostics(GuiGraphicsExtractor guiGraphics, AbstractContainerMenu menu) {
		for (Slot slot : menu.slots) {
			renderLinkerCraftingDiagnostic(guiGraphics, slot);
		}
		if (menu instanceof StorageContainerMenuBase<?> storageContainer) {
			storageContainer.upgradeSlots.forEach(slot -> renderLinkerCraftingDiagnostic(guiGraphics, slot));
		}
	}

	private static void renderLinkerCraftingDiagnostic(GuiGraphicsExtractor guiGraphics, Slot slot) {
		if (LinkerCraftingDiagnostics.getStatusMessage(slot.index) != null) {
			guiGraphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x80FF0000);
		}
	}

	private static void onItemTooltip(ItemStack itemStack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
		if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> screen)) {
			return;
		}
		Slot slot = ContainerScreenAccess.getSlotUnderMouse(screen);
		if (slot == null || slot.getItem() != itemStack) {
			return;
		}
		String statusMessage = LinkerCraftingDiagnostics.getStatusMessage(slot.index);
		if (statusMessage != null) {
			lines.add(TranslationHelper.INSTANCE.translStatusMessage(statusMessage).withStyle(ChatFormatting.RED));
		}
	}

	private static void renderStashTooltip(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, AbstractContainerScreen<?> containerGui, ItemStack held) {
		Slot under = ContainerScreenAccess.getSlotUnderMouse(containerGui);
		if (under != null) {
			ItemStack inInventory = under.getItem();
			if (inInventory.getCount() == 1 && inInventory.getItem() instanceof IStashStorageItem stashStorageItem) {
				renderSpecialTooltip(guiGraphics, mouseX, mouseY, containerGui, held, getStashTooltip(inInventory, held, stashStorageItem));
			} else if (held.getItem() instanceof IStashStorageItem stashStorageItem) {
				renderSpecialTooltip(guiGraphics, mouseX, mouseY, containerGui, inInventory, getStashTooltip(held, inInventory, stashStorageItem));
			}
		}
	}

	private static void renderStashSign(Minecraft mc, GuiGraphicsExtractor guiGraphics, AbstractContainerScreen<?> containerGui, Slot s, ItemStack stack,
			IStashStorageItem.StashResult stashResult) {
		int x = ContainerScreenAccess.getGuiLeft(containerGui) + s.x;
		int y = ContainerScreenAccess.getGuiTop(containerGui) + s.y;

		int color = ARGB.opaque(stashResult == IStashStorageItem.StashResult.MATCH_AND_SPACE ? TextColor.GREEN.getValue() : 0xFFFF00);
		if (stack.getItem() instanceof IStashStorageItem) {
			guiGraphics.text(mc.font, "+", x + 10, y + 8, color);
		} else {
			guiGraphics.text(mc.font, "-", x + 1, y, color);
		}
	}

	private static void renderSpecialTooltip(GuiGraphicsExtractor guiGraphics, int x, int y, Screen screen, ItemStack stack,
			Optional<TooltipComponent> tooltipComponent) {
		GuiHelper.extractTooltip(screen, guiGraphics, stack,
				Collections.singletonList(Component.translatable(TranslationHelper.INSTANCE.translItemTooltip("storage") + ".right_click_to_add_to_storage")),
				tooltipComponent, x, y);
	}

	private static Optional<IStashStorageItem.StashResult> getStashResult(ItemStack inInventory, ItemStack held) {
		if (inInventory.getCount() == 1 && inInventory.getItem() instanceof IStashStorageItem stashStorageItem) {
			return getStashResult(inInventory, held, stashStorageItem);
		}

		if (held.getItem() instanceof IStashStorageItem stashStorageItem) {
			return getStashResult(held, inInventory, stashStorageItem);
		}
		return Optional.empty();
	}

	private static Optional<IStashStorageItem.StashResult> getStashResult(ItemStack potentialStashStorage, ItemStack potentiallyStashable,
			IStashStorageItem stashStorageItem) {
		IStashStorageItem.StashResult stashResult = stashStorageItem.getItemStashable(Minecraft.getInstance().level.registryAccess(), potentialStashStorage,
				potentiallyStashable);
		if (stashResult == IStashStorageItem.StashResult.NO_SPACE) {
			return Optional.empty();
		}
		return Optional.of(stashResult);
	}

	private static Optional<TooltipComponent> getStashTooltip(ItemStack potentialStashStorage, ItemStack potentiallyStashable,
			IStashStorageItem stashStorageItem) {
		if (stashStorageItem.getItemStashable(Minecraft.getInstance().level.registryAccess(), potentialStashStorage,
				potentiallyStashable) == IStashStorageItem.StashResult.NO_SPACE) {
			return Optional.empty();
		}
		return stashStorageItem.getInventoryTooltip(potentialStashStorage);
	}
}

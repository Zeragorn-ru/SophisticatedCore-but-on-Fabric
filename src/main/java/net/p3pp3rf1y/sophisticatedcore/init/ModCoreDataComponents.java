package net.p3pp3rf1y.sophisticatedcore.init;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.p3pp3rf1y.sophisticatedcore.util.NBTHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Recipe;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SortBy;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.EnderLinkPendingCraftData;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.EnderLinkerTargetData;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.EntityMatch;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterAttributes;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyFilterAttribute;
import net.p3pp3rf1y.sophisticatedcore.upgrades.cooking.CookingLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.HungerLevel;
import net.p3pp3rf1y.sophisticatedcore.upgrades.filter.Direction;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.RepeatMode;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.AutomationDirection;
import net.p3pp3rf1y.sophisticatedcore.util.CodecHelper;
import net.p3pp3rf1y.sophisticatedcore.util.SimpleItemContent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class ModCoreDataComponents {
	public static final Supplier<DataComponentType<Integer>> NUMBER_OF_INVENTORY_SLOTS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "number_of_inventory_slots",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
	public static final Supplier<DataComponentType<Integer>> NUMBER_OF_UPGRADE_SLOTS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "number_of_upgrade_slots",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Integer>> MAIN_COLOR = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "main_color",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
	public static final Supplier<DataComponentType<Integer>> ACCENT_COLOR = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "accent_color",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<UUID>> STORAGE_UUID = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "storage_uuid",
			() -> new DataComponentType.Builder<UUID>().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<LinkedStorageEndpointData>> LINKED_STORAGE_ENDPOINT = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "linked_storage_endpoint", () -> new DataComponentType.Builder<LinkedStorageEndpointData>().persistent(LinkedStorageEndpointData.CODEC)
					.networkSynchronized(LinkedStorageEndpointData.STREAM_CODEC).build());
	public static final Supplier<DataComponentType<Boolean>> LINKED_STORAGE_PRIMARY_ENDPOINT = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "linked_storage_primary_endpoint",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
	public static final Supplier<DataComponentType<Long>> LINKED_STORAGE_RENDER_REVISION = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "linked_storage_render_revision",
			() -> new DataComponentType.Builder<Long>().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
	public static final Supplier<DataComponentType<EnderLinkerTargetData>> ENDER_LINKER_TARGET = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "ender_linker_target",
			() -> new DataComponentType.Builder<EnderLinkerTargetData>().persistent(EnderLinkerTargetData.CODEC)
					.networkSynchronized(EnderLinkerTargetData.STREAM_CODEC).build());
	public static final Supplier<DataComponentType<EnderLinkPendingCraftData>> ENDER_LINK_PENDING_CRAFT = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "ender_link_pending_craft", () -> new DataComponentType.Builder<EnderLinkPendingCraftData>().persistent(EnderLinkPendingCraftData.CODEC)
					.networkSynchronized(EnderLinkPendingCraftData.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Integer>> OPEN_TAB_ID = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "open_tab_id",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<SortBy>> SORT_BY = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "sort_by",
			() -> new DataComponentType.Builder<SortBy>().persistent(SortBy.CODEC).networkSynchronized(SortBy.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<RenderData>> RENDER_DATA = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "render_data",
			() -> new DataComponentType.Builder<RenderData>().persistent(RenderData.CODEC).networkSynchronized(RenderData.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Boolean>> SHIFT_CLICK_INTO_STORAGE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "shift_click_into_storage",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> REFILL_CRAFTING_GRID = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "refill_crafting_grid",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> REFILL_INPUT = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "refill_input",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<SimpleItemContent>> INPUT_ITEM = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "input_item",
			() -> new DataComponentType.Builder<SimpleItemContent>().persistent(SimpleItemContent.CODEC).networkSynchronized(SimpleItemContent.STREAM_CODEC)
					.build());

	public static final Supplier<DataComponentType<SimpleItemContent>> RESULT_ITEM = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "result_item",
			() -> new DataComponentType.Builder<SimpleItemContent>().persistent(SimpleItemContent.CODEC).networkSynchronized(SimpleItemContent.STREAM_CODEC)
					.build());

	public static final Supplier<DataComponentType<Integer>> ENERGY_STORED = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "energy_stored",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Boolean>> COMPACT_NON_UNCRAFTABLE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "compact_non_uncraftable",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> SHOULD_WORK_IN_GUI = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "should_work_in_gui",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<ItemContainerContents>> COOKING_INVENTORY = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "cooking_inventory",
			() -> new DataComponentType.Builder<ItemContainerContents>().persistent(CodecHelper.LENIENT_ITEM_CONTAINER_CONTENTS_CODEC)
					.networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());

	public static final Supplier<DataComponentType<Long>> BURN_TIME_FINISH = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "burn_time_finish",
			() -> new DataComponentType.Builder<Long>().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

	public static final Supplier<DataComponentType<Integer>> BURN_TIME_TOTAL = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "burn_time_total",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Long>> COOK_TIME_FINISH = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "cook_time_finish",
			() -> new DataComponentType.Builder<Long>().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

	public static final Supplier<DataComponentType<Integer>> COOK_TIME_TOTAL = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "cook_time_total",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Boolean>> IS_COOKING = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "is_cooking",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<HungerLevel>> FEED_AT_HUNGER_LEVEL = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "feed_at_hunger_level",
			() -> new DataComponentType.Builder<HungerLevel>().persistent(HungerLevel.CODEC).networkSynchronized(HungerLevel.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Boolean>> FEED_IMMEDIATELY_WHEN_HURT = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "feed_immediately_when_hurt",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Direction>> DIRECTION = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "direction",
			() -> new DataComponentType.Builder<Direction>().persistent(Direction.CODEC).networkSynchronized(Direction.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Boolean>> IS_PLAYING = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "is_playing",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> PICKUP_ITEMS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "pickup_items",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> PICKUP_XP = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "pickup_xp",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> IS_INPUT = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "is_input",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> INTERACT_WITH_HAND = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "interact_with_hand",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> INTERACT_WITH_WORLD = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "interact_with_world",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> INTERACT_WITH_FLUID_HANDLERS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "interact_with_fluid_handler",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<ResourceKey<Recipe<?>>>> RECIPE_ID = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "recipe_id",
			() -> new DataComponentType.Builder<ResourceKey<Recipe<?>>>().persistent(ResourceKey.codec(Registries.RECIPE))
					.networkSynchronized(ResourceKey.streamCodec(Registries.RECIPE)).build());

	@Deprecated
	public static final Supplier<DataComponentType<Boolean>> LEGACY_SHOULD_VOID_OVERFLOW = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "should_void_overflow",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<VoidType>> VOID_TYPE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "void_type",
			() -> new DataComponentType.Builder<VoidType>().persistent(VoidType.CODEC).networkSynchronized(VoidType.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<AutomationDirection>> AUTOMATION_DIRECTION = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "automation_direction",
			() -> new DataComponentType.Builder<AutomationDirection>().persistent(AutomationDirection.CODEC)
					.networkSynchronized(AutomationDirection.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Integer>> LEVEL = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "level",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Integer>> LEVELS_TO_STORE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "levels_to_store",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Integer>> LEVELS_TO_TAKE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "levels_to_take",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Boolean>> MEND_ITEMS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "mend_items",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<FilterAttributes>> FILTER_ATTRIBUTES = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "filter_attributes", () -> new DataComponentType.Builder<FilterAttributes>().persistent(FilterAttributes.CODEC)
					.networkSynchronized(FilterAttributes.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<FilterAttributes>> INPUT_FILTER_ATTRIBUTES = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "input_filter_attributes", () -> new DataComponentType.Builder<FilterAttributes>().persistent(FilterAttributes.CODEC)
					.networkSynchronized(FilterAttributes.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<FilterAttributes>> FUEL_FILTER_ATTRIBUTES = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "fuel_filter_attributes", () -> new DataComponentType.Builder<FilterAttributes>().persistent(FilterAttributes.CODEC)
					.networkSynchronized(FilterAttributes.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<List<AlchemyFilterAttribute>>> ALCHEMY_FILTER_ATTRIBUTES = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, 
			"alchemy_filter_attributes",
			() -> new DataComponentType.Builder<List<AlchemyFilterAttribute>>().persistent(Codec.list(AlchemyFilterAttribute.CODEC))
					.networkSynchronized(AlchemyFilterAttribute.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

	public static final Supplier<DataComponentType<Boolean>> ENABLED = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "enabled",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<RepeatMode>> REPEAT_MODE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "repeat_mode",
			() -> new DataComponentType.Builder<RepeatMode>().persistent(RepeatMode.CODEC).networkSynchronized(RepeatMode.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Boolean>> SHUFFLE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "shuffle",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Integer>> DISC_SLOT_ACTIVE = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "disc_slot_active",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final Supplier<DataComponentType<Long>> DISC_FINISH_TIME = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "disc_finish_time",
			() -> new DataComponentType.Builder<Long>().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

	public static final Supplier<DataComponentType<Boolean>> MATCH_ALL_EFFECTS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "match_all_effects",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> MATCH_EFFECT_DURATION = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "match_effect_duration",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<Boolean>> MATCH_EFFECT_AMPLIFIER = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "match_effect_amplifier",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final Supplier<DataComponentType<EntityMatch>> ENTITY_MATCH = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "entity_match",
			() -> new DataComponentType.Builder<EntityMatch>().persistent(EntityMatch.CODEC).networkSynchronized(EntityMatch.STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Map<ResourceKey<Recipe<?>>, Integer>>> RECIPES_USED = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "recipes_used",
			() -> new DataComponentType.Builder<Map<ResourceKey<Recipe<?>>, Integer>>().persistent(CookingLogic.RECIPES_USED_CODEC)
					.networkSynchronized(CookingLogic.RECIPES_USED_STREAM_CODEC).build());

	public static final Supplier<DataComponentType<Float>> STORED_XP = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "stored_xp",
			() -> new DataComponentType.Builder<Float>().persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());

	public static final Supplier<DataComponentType<ItemContainerContents>> LENIENT_CONTAINER = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "lenient_container",
			() -> new DataComponentType.Builder<ItemContainerContents>().persistent(CodecHelper.LENIENT_ITEM_CONTAINER_CONTENTS_CODEC)
					.networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());

	private static final StreamCodec<RegistryFriendlyByteBuf, ResourceAmount<FluidVariant>> FLUID_AMOUNT_STREAM_CODEC = StreamCodec.composite(
			FluidVariant.PACKET_CODEC, ResourceAmount::resource, ByteBufCodecs.VAR_LONG, ResourceAmount::amount, ResourceAmount::new);

	public static final Supplier<DataComponentType<List<ResourceAmount<FluidVariant>>>> FLUID_FILTERS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "fluid_filters",
			() -> new DataComponentType.Builder<List<ResourceAmount<FluidVariant>>>().persistent(NBTHelper.FLUID_AMOUNT_CODEC.listOf())
					.networkSynchronized(FLUID_AMOUNT_STREAM_CODEC.apply(ByteBufCodecs.list())).build());

	public static final Supplier<DataComponentType<ResourceAmount<FluidVariant>>> FLUID_CONTENTS = ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "fluid_contents",
			() -> new DataComponentType.Builder<ResourceAmount<FluidVariant>>().persistent(NBTHelper.FLUID_AMOUNT_CODEC).networkSynchronized(FLUID_AMOUNT_STREAM_CODEC).build());

	public static void register() {
		// TODO(port): render_info_tag alias for render_data was a NeoForge DeferredRegister alias; Fabric registries have no alias API, re-add if old saves need it.
	}
}

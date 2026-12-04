package net.p3pp3rf1y.sophisticatedcore.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.Item;
import net.p3pp3rf1y.sophisticatedcore.Config;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;

public record ItemEnabledCondition(Identifier itemRegistryName) implements ResourceCondition {
	public static final MapCodec<ItemEnabledCondition> CODEC = RecordCodecBuilder.mapCodec(builder -> builder
			.group(Identifier.CODEC.fieldOf("itemRegistryName").forGetter(ItemEnabledCondition::itemRegistryName)).apply(builder, ItemEnabledCondition::new));
	public static final ResourceConditionType<ItemEnabledCondition> TYPE = ResourceConditionType.create(Identifier.fromNamespaceAndPath(SophisticatedCore.MOD_ID, "item_enabled"), CODEC);

	public ItemEnabledCondition(Item item) {
		this(BuiltInRegistries.ITEM.getKey(item));
	}

	@Override
	public ResourceConditionType<?> getType() {
		return TYPE;
	}

	@Override
	public boolean test(RegistryOps.RegistryInfoLookup registryInfo) {
		return Config.COMMON.enabledItems.isItemEnabled(itemRegistryName);
	}
}

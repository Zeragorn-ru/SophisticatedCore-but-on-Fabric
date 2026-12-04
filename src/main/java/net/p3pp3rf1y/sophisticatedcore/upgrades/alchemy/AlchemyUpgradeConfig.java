package net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy;

import net.p3pp3rf1y.sophisticatedcore.upgrades.PortConfigSpec;

public class AlchemyUpgradeConfig {
	public final PortConfigSpec.IntValue filterSlots;

	public AlchemyUpgradeConfig(PortConfigSpec.Builder builder, String name, String path, int defaultFilterSlots) {
		builder.comment(name + " Settings").push(path);
		filterSlots = builder.comment("Number of " + name + "'s filter slots").defineInRange("filterSlots", defaultFilterSlots, 1, 20);
		builder.pop();
	}
}

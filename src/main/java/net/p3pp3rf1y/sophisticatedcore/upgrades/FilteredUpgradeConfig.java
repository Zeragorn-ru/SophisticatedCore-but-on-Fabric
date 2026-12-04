package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.p3pp3rf1y.sophisticatedcore.upgrades.PortConfigSpec;

public class FilteredUpgradeConfig extends FilteredUpgradeConfigBase {
	public FilteredUpgradeConfig(PortConfigSpec.Builder builder, String name, String path, int defaultFilterSlots, int defaultSlotsInRow) {
		super(builder, name, path, defaultFilterSlots, defaultSlotsInRow);
		builder.pop();
	}
}

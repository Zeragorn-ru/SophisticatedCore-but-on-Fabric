package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;

@FunctionalInterface
public interface ISlotResourceMutator {
	void set(int slot, ItemVariant res, int amount);
}

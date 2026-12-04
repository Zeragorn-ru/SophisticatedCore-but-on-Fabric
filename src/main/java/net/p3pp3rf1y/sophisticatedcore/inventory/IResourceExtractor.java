package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

public interface IResourceExtractor {
	long extract(int slot, ItemVariant resource, long amount, TransactionContext transaction);
}

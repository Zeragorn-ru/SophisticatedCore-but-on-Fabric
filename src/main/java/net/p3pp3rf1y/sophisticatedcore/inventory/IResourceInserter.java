package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

public interface IResourceInserter {
	long insert(int index, ItemVariant resource, long amount, TransactionContext transaction);
}

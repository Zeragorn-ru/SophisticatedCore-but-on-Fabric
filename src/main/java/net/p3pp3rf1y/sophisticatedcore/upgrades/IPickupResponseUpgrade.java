package net.p3pp3rf1y.sophisticatedcore.upgrades;

import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

public interface IPickupResponseUpgrade {
	int pickup(Level level, ItemVariant resource, int amount, TransactionContext tx);
}

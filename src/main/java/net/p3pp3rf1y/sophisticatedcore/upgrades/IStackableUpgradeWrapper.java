package net.p3pp3rf1y.sophisticatedcore.upgrades;

/**
 * Implemented by upgrade wrappers that can be hosted N times in one slot of a nested-upgrade container (omni upgrade) where the single shared state is scaled
 * by N (throughput, capacity, transfer rate...).
 */
public interface IStackableUpgradeWrapper {
	void setStackCount(int count);

	int getStackCount();
}

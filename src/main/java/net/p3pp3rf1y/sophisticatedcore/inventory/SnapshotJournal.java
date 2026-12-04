package net.p3pp3rf1y.sophisticatedcore.inventory;

import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/**
 * Fabric-side replacement for NeoForge's {@code SnapshotJournal}. Same shape: {@link #createSnapshot()} is called once per
 * transaction level before the first modification, {@link #revertToSnapshot(Object)} when that level aborts, and
 * {@link #onRootCommit()} when the outermost transaction commits.
 */
public abstract class SnapshotJournal<S> extends SnapshotParticipant<S> {
	protected abstract void revertToSnapshot(S snapshot);

	protected void onRootCommit() {
		// noop
	}

	@Override
	protected void readSnapshot(S snapshot) {
		revertToSnapshot(snapshot);
	}

	@Override
	protected void onFinalCommit() {
		onRootCommit();
	}
}

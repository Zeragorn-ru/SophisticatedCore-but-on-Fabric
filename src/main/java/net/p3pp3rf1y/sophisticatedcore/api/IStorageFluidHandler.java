package net.p3pp3rf1y.sophisticatedcore.api;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

// Amounts are Fabric droplets (FluidConstants.BUCKET = 81000 per bucket), not NeoForge millibuckets.
public interface IStorageFluidHandler extends SlottedStorage<FluidVariant> {
	default int size() {
		return getSlotCount();
	}

	default FluidVariant getResource(int index) {
		return getSlot(index).getResource();
	}

	default long getAmountAsLong(int index) {
		return getSlot(index).getAmount();
	}

	default long insert(TagKey<Fluid> fluidTag, long amount, Fluid fallbackFluid, TransactionContext tx) {
		return insert(fluidTag, amount, fallbackFluid, tx, false);
	}

	default long insert(TagKey<Fluid> fluidTag, long amount, Fluid fallbackFluid, TransactionContext tx, boolean ignoreInOutLimit) {
		for (int index = 0; index < size(); index++) {
			FluidVariant resource = getResource(index);
			if (isOfTag(resource, fluidTag)) {
				return insert(index, FluidVariant.of(resource.getFluid()), amount, tx, ignoreInOutLimit);
			}
		}
		return insert(FluidVariant.of(fallbackFluid), amount, tx, ignoreInOutLimit);
	}

	default long insert(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		long inserted = 0;
		for (int index = 0; index < size(); index++) {
			inserted += insert(index, resource, amount - inserted, tx, ignoreInOutLimit);
			if (inserted >= amount) {
				return inserted;
			}
		}
		return inserted;
	}

	long insert(int index, FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit);

	default long insert(int index, FluidVariant resource, long amount, TransactionContext tx) {
		return insert(index, resource, amount, tx, false);
	}

	@Override
	default long insert(FluidVariant resource, long amount, TransactionContext tx) {
		return insert(resource, amount, tx, false);
	}

	default long extract(int index, TagKey<Fluid> resourceTag, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		FluidVariant resource = getResource(index);
		if (isOfTag(resource, resourceTag)) {
			return extract(index, resource, amount, tx, ignoreInOutLimit);
		}
		return 0;
	}

	default long extract(TagKey<Fluid> resourceTag, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		long extracted = 0;
		for (int index = 0; index < size(); index++) {
			extracted += extract(index, resourceTag, amount - extracted, tx, ignoreInOutLimit);
			if (extracted >= amount) {
				return extracted;
			}
		}
		return extracted;
	}

	default long extract(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		long extracted = 0;
		for (int index = 0; index < size(); index++) {
			extracted += extract(index, resource, amount - extracted, tx, ignoreInOutLimit);
			if (extracted >= amount) {
				return extracted;
			}
		}
		return extracted;
	}

	long extract(int index, FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit);

	default long extract(int index, FluidVariant resource, long amount, TransactionContext tx) {
		return extract(index, resource, amount, tx, false);
	}

	@Override
	default long extract(FluidVariant resource, long amount, TransactionContext tx) {
		return extract(resource, amount, tx, false);
	}

	private static boolean isOfTag(FluidVariant resource, TagKey<Fluid> tag) {
		Holder<Fluid> holder = resource.typeHolder();
		return !resource.isBlank() && holder.is(tag);
	}
}

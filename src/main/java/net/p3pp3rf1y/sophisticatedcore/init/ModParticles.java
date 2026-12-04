package net.p3pp3rf1y.sophisticatedcore.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.JukeboxUpgradeNoteParticleData;

import java.util.function.Supplier;

public class ModParticles {
	private ModParticles() {
	}

	public static final Supplier<JukeboxUpgradeNoteParticleData> JUKEBOX_NOTE = ModRegistration.register(BuiltInRegistries.PARTICLE_TYPE, "jukebox_note",
			JukeboxUpgradeNoteParticleData::new);

	public static void registerParticles() {
		// registered eagerly in static init
	}
}

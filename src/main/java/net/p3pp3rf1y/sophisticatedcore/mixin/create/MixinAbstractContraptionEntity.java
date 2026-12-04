package net.p3pp3rf1y.sophisticatedcore.mixin.create;

// TODO(port): Create contraption cleanup mixin (on AbstractContraptionEntity.remove, calling MountedStorageBase.onContraptionRemoved / onContraptionDestroyed)
// is disabled until the Create compat is ported to Fabric. Create is not on the Fabric compile classpath, and build.gradle excludes compat/create/**.
// Exclude mixin/create/** from the Fabric build too, or restore this mixin once Create ships a Fabric build.
public class MixinAbstractContraptionEntity {
	private MixinAbstractContraptionEntity() {
	}
}

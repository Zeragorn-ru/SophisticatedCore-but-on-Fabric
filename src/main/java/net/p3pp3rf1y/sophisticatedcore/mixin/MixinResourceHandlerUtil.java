package net.p3pp3rf1y.sophisticatedcore.mixin;

// TODO(port): NeoForge ResourceHandlerUtil.isFull(ResourceHandler, ...) has no Fabric counterpart (Fabric StorageUtil has no isFull).
// The IInsertBlockOverride check must be re-expressed for Fabric Storage (e.g. a mixin on the relevant StorageUtil consumer, or handled at call sites).
// Not registered in sophisticatedcore.mixins.json for now.
public class MixinResourceHandlerUtil {
	private MixinResourceHandlerUtil() {
	}
}

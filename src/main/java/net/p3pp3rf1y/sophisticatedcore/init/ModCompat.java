package net.p3pp3rf1y.sophisticatedcore.init;

import net.p3pp3rf1y.sophisticatedcore.compat.CompatInfo;
import net.p3pp3rf1y.sophisticatedcore.compat.CompatModIds;
import net.p3pp3rf1y.sophisticatedcore.compat.CompatRegistry;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.emi.EmiCompat;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.jei.JeiCompat;

public class ModCompat {
	private ModCompat() {
	}

	public static void register() {
		CompatRegistry.registerCompat(new CompatInfo(CompatModIds.JEI), () -> new JeiCompat());
		CompatRegistry.registerCompat(new CompatInfo(CompatModIds.EMI), () -> new EmiCompat());
		// TODO(port): the remaining compats (craftingtweaks, create, curios, ftbchunks, inventorysorter, iris, itemborders, mousetweaks,
		// openpartiesandclaims, reliquary, trashslot) are excluded from the Fabric build in build.gradle. Re-register each here once it is ported:
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.CRAFTING_TWEAKS), () -> new CraftingTweaksCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.INVENTORY_SORTER), () -> new InventorySorterCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.ITEM_BORDERS), () -> new ItemBordersCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.CURIOS), () -> new CuriosCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.CREATE), () -> new CreateCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.TRASH_SLOT), () -> new TrashSlotCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.RELIQUARY), () -> new ReliquaryCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.MOUSE_TWEAKS), () -> new MouseTweaksCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.FTB_CHUNKS), () -> new FTBChunksCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.OPEN_PARTIES_AND_CLAIMS_CHUNKS), () -> new OpenPACCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.IRIS), () -> new IrisCompat());
		// Disabled until upstream API stabilizes.
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.ACCESSORIES), () -> new AccessoriesCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.QUARK, null), QuarkCompat::new); //TODO readd quark compat
	}
}

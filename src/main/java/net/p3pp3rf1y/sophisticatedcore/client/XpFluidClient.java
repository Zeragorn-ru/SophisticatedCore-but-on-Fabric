package net.p3pp3rf1y.sophisticatedcore.client;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;

public class XpFluidClient {
	private XpFluidClient() {
	}

	private static final int XP_TINT = 0xD9FFFFFF;

	public static void register() {
		FluidModel.Unbaked model = new FluidModel.Unbaked(
				new Material(SophisticatedCore.getIdentifier("block/xp_still")),
				new Material(SophisticatedCore.getIdentifier("block/xp_flowing")),
				null,
				new BlockTintSource() {
					@Override
					public int color(BlockState state) {
						return XP_TINT;
					}
				});
		FluidRenderingRegistry.register(ModFluids.XP_STILL.get(), ModFluids.XP_FLOWING.get(), model);
	}
}

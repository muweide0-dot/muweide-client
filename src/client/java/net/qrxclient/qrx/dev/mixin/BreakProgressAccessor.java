package net.qrxclient.qrx.dev.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Block Break Progress: how far the block you're mining is (0..1), and which block it is. */
//? if <26.1 {
@Mixin(net.minecraft.client.network.ClientPlayerInteractionManager.class)
public interface BreakProgressAccessor {

	@Accessor("currentBreakingProgress")
	float qrx$progress();

	@Accessor("currentBreakingPos")
	net.minecraft.util.math.BlockPos qrx$pos();

	@Accessor("breakingBlock")
	boolean qrx$breaking();
}
//?} else {
/*@Mixin(net.minecraft.client.multiplayer.MultiPlayerGameMode.class)
public interface BreakProgressAccessor {

	@Accessor("destroyProgress")
	float qrx$progress();

	@Accessor("destroyBlockPos")
	net.minecraft.core.BlockPos qrx$pos();

	@Accessor("isDestroying")
	boolean qrx$breaking();
}
*///?}

package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.gen.Accessor;
*///?}
//? if >=1.21.11 && <26.1 {
import org.spongepowered.asm.mixin.gen.Accessor;
//?}

/** The block state Sodium's renderer is meshing (for QRX_ Shaders' swaying plants). */
@Pseudo
//? if >=26.1 {
/*@Mixin(value = net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext.class, remap = false)
public interface QrxBlockRenderContextAccessor {

	@Accessor(value = "state", remap = false)
	net.minecraft.world.level.block.state.BlockState qrx$state();
}
*///?} else if >=1.21.11 {
@Mixin(value = net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext.class, remap = false)
public interface QrxBlockRenderContextAccessor {

	@Accessor(value = "state", remap = false)
	net.minecraft.block.BlockState qrx$state();
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public interface QrxBlockRenderContextAccessor {
}
*///?}

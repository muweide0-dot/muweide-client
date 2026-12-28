package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** GPU cosmetics on 1.21.11: what vanilla's own layer draw uses to find its textures and target. */
//? if >=1.21.11 && <26.1 {
@Mixin(net.minecraft.client.render.RenderLayer.class)
public interface GpuCosmeticsLayerAccessor {

	@org.spongepowered.asm.mixin.gen.Accessor("renderSetup")
	net.minecraft.client.render.RenderSetup qrx$setup();
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public interface GpuCosmeticsLayerAccessor {
	// 1.21.11 only (QrxMixinPlugin skips it elsewhere).
}
*///?}

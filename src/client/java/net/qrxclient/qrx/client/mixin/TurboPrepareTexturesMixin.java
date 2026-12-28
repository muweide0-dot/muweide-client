package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
/**
 * QRX_ Turbo: a render type's texture bindings are resolved once per millisecond window instead of once per draw.
 * Vanilla looks every texture up in the TextureManager (hash lookups) and rebuilds the sampler list for every submit; the
 * bindings of one render type only change when a texture is replaced, so a window of about a millisecond (far below one
 * frame) is invisible. 26.2+.
 */
//? if >=26.3 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Unique;
@Mixin(targets = "net.minecraft.client.renderer.rendertype.RenderSetup")
public abstract class TurboPrepareTexturesMixin {

	@Unique
	private long qrx$stamp;
	@Unique
	private Object qrx$overlay;
	@Unique
	private Object qrx$light;
	@Unique
	private Object qrx$manager;
	@Unique
	private Object qrx$samplers;
	@Unique
	private java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture> qrx$result;

	@WrapMethod(method = "prepareTextures", require = 0)
	private java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture> qrx$memo(
			net.minecraft.client.renderer.texture.TextureManager manager, com.mojang.blaze3d.systems.SamplerCache samplers,
			com.mojang.renderpearl.api.textures.GpuTextureView overlay, com.mojang.renderpearl.api.textures.GpuTextureView light,
			Operation<java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture>> original) {
		long stamp = System.nanoTime() >> 20;
		java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture> r = qrx$result;
		if (r != null && stamp == qrx$stamp && manager == qrx$manager && samplers == qrx$samplers && overlay == qrx$overlay && light == qrx$light) {
			return r;
		}
		r = original.call(manager, samplers, overlay, light);
		qrx$stamp = stamp;
		qrx$manager = manager;
		qrx$samplers = samplers;
		qrx$overlay = overlay;
		qrx$light = light;
		qrx$result = r;
		return r;
	}
}
*///?} else if >=26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Unique;
@Mixin(targets = "net.minecraft.client.renderer.rendertype.RenderSetup")
public abstract class TurboPrepareTexturesMixin {

	@Unique
	private long qrx$stamp;
	@Unique
	private Object qrx$overlay;
	@Unique
	private Object qrx$light;
	@Unique
	private Object qrx$manager;
	@Unique
	private Object qrx$samplers;
	@Unique
	private java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture> qrx$result;

	@WrapMethod(method = "prepareTextures", require = 0)
	private java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture> qrx$memo(
			net.minecraft.client.renderer.texture.TextureManager manager, com.mojang.blaze3d.systems.SamplerCache samplers,
			com.mojang.blaze3d.textures.GpuTextureView overlay, com.mojang.blaze3d.textures.GpuTextureView light,
			Operation<java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture>> original) {
		long stamp = System.nanoTime() >> 20;
		java.util.List<net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture> r = qrx$result;
		if (r != null && stamp == qrx$stamp && manager == qrx$manager && samplers == qrx$samplers && overlay == qrx$overlay && light == qrx$light) {
			return r;
		}
		r = original.call(manager, samplers, overlay, light);
		qrx$stamp = stamp;
		qrx$manager = manager;
		qrx$samplers = samplers;
		qrx$overlay = overlay;
		qrx$light = light;
		qrx$result = r;
		return r;
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboPrepareTexturesMixin {
	// 26.2+ only (QrxMixinPlugin skips it elsewhere).
}
//?}

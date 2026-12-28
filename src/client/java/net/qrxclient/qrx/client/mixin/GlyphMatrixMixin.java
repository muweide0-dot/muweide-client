package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * QRX_ Turbo - no matrix object per GUI glyph per frame. Every letter on screen (HUD, chat, menus) builds its vertices
 * with {@code new Matrix4f().mul(pose)} - a 64-byte object per glyph per frame that is only read while the four corners
 * are written. The render thread reuses one matrix instead (set to identity first, exactly what the constructor gives);
 * any other thread keeps vanilla's fresh one. Off with {@code -Dqrx.noGlyphMatrixReuse=true}. 1.21.10+.
 */
//? if >=1.21.10 && <26.1 {
@Mixin(net.minecraft.client.gui.render.state.GlyphGuiElementRenderState.class)
//?} else if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.state.gui.GlyphRenderState.class)
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
*///?}
public abstract class GlyphMatrixMixin {
	//? if >=1.21.10 {
	@org.spongepowered.asm.mixin.Unique
	private static final boolean QRX_$ON = !Boolean.getBoolean("qrx.noGlyphMatrixReuse");
	@org.spongepowered.asm.mixin.Unique
	private static final org.joml.Matrix4f QRX_$MATRIX = new org.joml.Matrix4f();
	@org.spongepowered.asm.mixin.Unique
	private static volatile Thread qrx$owner;

	//? if <26.1 {
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "setupVertices", require = 0,
			at = @org.spongepowered.asm.mixin.injection.At(value = "NEW", target = "()Lorg/joml/Matrix4f;"))
	//?} else {
	/*@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "buildVertices", require = 0,
			at = @org.spongepowered.asm.mixin.injection.At(value = "NEW", target = "()Lorg/joml/Matrix4f;"))
	*///?}
	private org.joml.Matrix4f qrx$scratchMatrix(com.llamalad7.mixinextras.injector.wrapoperation.Operation<org.joml.Matrix4f> original) {
		Thread me = Thread.currentThread();
		Thread owner = qrx$owner;
		if (QRX_$ON && (owner == me || owner == null && qrx$claim(me))) {
			return QRX_$MATRIX.identity();
		}
		return original.call();
	}

	@org.spongepowered.asm.mixin.Unique
	private static synchronized boolean qrx$claim(Thread me) {
		if (qrx$owner == null && "Render thread".equals(me.getName())) {
			qrx$owner = me;
		}
		return qrx$owner == me;
	}
	//?}
}

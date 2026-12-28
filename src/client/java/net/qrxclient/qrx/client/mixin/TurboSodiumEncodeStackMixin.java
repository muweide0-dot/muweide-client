package net.qrxclient.qrx.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * QRX_ Turbo - Sodium's immediate quad writers (item quads, entity model cuboids) open a MemoryStack frame per quad or
 * cuboid, and {@code MemoryStack.stackPush()} is a ThreadLocal lookup: 1.9% of the render thread in a crystal-PvP report
 * (2026-12-13), more with a crowd. On the render thread the stack is looked up once and pushed directly - the very same
 * object stackPush() returns there, so the frame, its close() and everything written into it behave identically.
 * Other threads take the original call. Off with {@code -Dqrx.noEncodeStackCache=true}.
 */
@Pseudo
@Mixin(targets = {
		"net.caffeinemc.mods.sodium.client.render.immediate.model.BakedModelEncoder",
		"net.caffeinemc.mods.sodium.client.render.immediate.model.EntityRenderer",
		"net.caffeinemc.mods.sodium.client.render.model.QuadEncoder"}, remap = false)
public abstract class TurboSodiumEncodeStackMixin {

	@Unique
	private static final boolean QRX_$ON = !Boolean.getBoolean("qrx.noEncodeStackCache");
	@Unique
	private static Thread qrx$thread;
	@Unique
	private static MemoryStack qrx$stack;

	@WrapOperation(method = {"writeQuadVertices", "renderCuboid"}, remap = false, require = 0,
			at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;stackPush()Lorg/lwjgl/system/MemoryStack;", remap = false))
	private static MemoryStack qrx$renderThreadStack(Operation<MemoryStack> original) {
		if (QRX_$ON) {
			Thread current = Thread.currentThread();
			if (current == qrx$thread) {
				return qrx$stack.push();
			}
			if (qrx$thread == null && com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
				qrx$stack = MemoryStack.stackGet();
				qrx$thread = current;
				return qrx$stack.push();
			}
		}
		return original.call();
	}
}

package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.9 && <26.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderPass;
import net.minecraft.client.particle.BillboardParticleSubmittable;
import net.minecraft.client.render.command.LayeredCustomCommandRenderer;
import net.minecraft.client.texture.TextureManager;
import net.qrxclient.qrx.client.modules.performance.GpuParticles;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
//?}

/**
 * QRX_ Turbo - GPU particles: the frame's particle quads are built by the graphics card. See
 * {@code GpuParticles}; whenever it declines, the game's own path (with QRX_'s direct write) runs unchanged.
 */
//? if >=1.21.9 && <26.1 {
@Mixin(BillboardParticleSubmittable.class)
public abstract class TurboGpuParticleMixin {

	@Shadow
	@Final
	private java.util.Map<?, ?> bufferByType;
	@Shadow
	private int particles;

	@Unique
	private GpuParticles.Frame qrx$frame;

	@WrapMethod(method = "submit(Lnet/minecraft/client/render/command/LayeredCustomCommandRenderer$VerticesCache;)Lnet/minecraft/client/particle/BillboardParticleSubmittable$Buffers;",
			require = 0)
	private BillboardParticleSubmittable.Buffers qrx$gpuSubmit(LayeredCustomCommandRenderer.VerticesCache cache,
			Operation<BillboardParticleSubmittable.Buffers> original) {
		if (particles > 0 && ((Object) this).getClass() == BillboardParticleSubmittable.class && GpuParticles.active()) {
			if (qrx$frame == null) {
				qrx$frame = new GpuParticles.Frame();
			}
			BillboardParticleSubmittable.Buffers ours = qrx$frame.upload(bufferByType);
			if (ours != null) {
				return ours;
			}
		}
		return original.call(cache);
	}

	@WrapMethod(method = "render(Lnet/minecraft/client/particle/BillboardParticleSubmittable$Buffers;Lnet/minecraft/client/render/command/LayeredCustomCommandRenderer$VerticesCache;Lcom/mojang/blaze3d/systems/RenderPass;Lnet/minecraft/client/texture/TextureManager;Z)V",
			require = 0)
	private void qrx$gpuDraw(BillboardParticleSubmittable.Buffers buffers, LayeredCustomCommandRenderer.VerticesCache cache,
			RenderPass pass, TextureManager textures, boolean translucent, Operation<Void> original) {
		if (qrx$frame != null && qrx$frame.owns(buffers)) {
			qrx$frame.draw(pass, textures, translucent);
		} else {
			original.call(buffers, cache, pass, textures, translucent);
		}
	}
}
//?} else if >=26.1 && <26.2 {
/*@Mixin(net.minecraft.client.renderer.state.level.QuadParticleRenderState.class)
public abstract class TurboGpuParticleMixin {

	@org.spongepowered.asm.mixin.Shadow
	@org.spongepowered.asm.mixin.Final
	private java.util.Map<?, ?> particles;
	@org.spongepowered.asm.mixin.Shadow
	private int particleCount;

	// one for the solid pass, one for the see-through pass: both upload and draw in the same frame
	@org.spongepowered.asm.mixin.Unique
	private net.qrxclient.qrx.client.modules.performance.GpuParticles.Frame qrx$solid;
	@org.spongepowered.asm.mixin.Unique
	private net.qrxclient.qrx.client.modules.performance.GpuParticles.Frame qrx$seeThrough;

	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "prepare(Lnet/minecraft/client/renderer/feature/ParticleFeatureRenderer$ParticleBufferCache;Z)Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState$PreparedBuffers;",
			require = 0)
	private net.minecraft.client.renderer.state.level.QuadParticleRenderState.PreparedBuffers qrx$gpuPrepare(
			net.minecraft.client.renderer.feature.ParticleFeatureRenderer.ParticleBufferCache cache, boolean translucent,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<net.minecraft.client.renderer.state.level.QuadParticleRenderState.PreparedBuffers> original) {
		if (particleCount > 0 && ((Object) this).getClass() == net.minecraft.client.renderer.state.level.QuadParticleRenderState.class
				&& net.qrxclient.qrx.client.modules.performance.GpuParticles.active()) {
			var frame = translucent ? qrx$seeThrough : qrx$solid;
			if (frame == null) {
				frame = new net.qrxclient.qrx.client.modules.performance.GpuParticles.Frame();
				if (translucent) {
					qrx$seeThrough = frame;
				} else {
					qrx$solid = frame;
				}
			}
			var ours = frame.upload(particles, translucent);
			if (ours != null) {
				return ours;
			}
		}
		return original.call(cache, translucent);
	}

	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "render(Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState$PreparedBuffers;Lnet/minecraft/client/renderer/feature/ParticleFeatureRenderer$ParticleBufferCache;Lcom/mojang/blaze3d/systems/RenderPass;Lnet/minecraft/client/renderer/texture/TextureManager;)V",
			require = 0)
	private void qrx$gpuDraw(net.minecraft.client.renderer.state.level.QuadParticleRenderState.PreparedBuffers buffers,
			net.minecraft.client.renderer.feature.ParticleFeatureRenderer.ParticleBufferCache cache, com.mojang.blaze3d.systems.RenderPass pass,
			net.minecraft.client.renderer.texture.TextureManager textures, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		if (qrx$solid != null && qrx$solid.owns(buffers)) {
			qrx$solid.draw(pass, textures);
		} else if (qrx$seeThrough != null && qrx$seeThrough.owns(buffers)) {
			qrx$seeThrough.draw(pass, textures);
		} else {
			original.call(buffers, cache, pass, textures);
		}
	}
}
*///?} else if >=26.2 {
/*@Mixin(net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer.class)
public abstract class TurboGpuParticleMixin {

	// vanilla's list of prepared groups and ours share one numbering
	@org.spongepowered.asm.mixin.Unique
	private final java.util.ArrayList<net.qrxclient.qrx.client.modules.performance.GpuParticles.Frame> qrx$frames = new java.util.ArrayList<>();
	@org.spongepowered.asm.mixin.Unique
	private int qrx$groups;
	@org.spongepowered.asm.mixin.Unique
	private boolean qrx$taken;
	@org.spongepowered.asm.mixin.Unique
	private boolean qrx$skipped;

	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "prepareGroup", require = 0)
	private void qrx$gpuPrepare(net.minecraft.client.renderer.feature.FeatureFrameContext context,
			java.util.List<net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer.Submit> submits, boolean flag,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		if (submits.isEmpty()) {
			original.call(context, submits, flag);
			return;
		}
		int group = qrx$groups++;
		while (qrx$frames.size() <= group) {
			qrx$frames.add(new net.qrxclient.qrx.client.modules.performance.GpuParticles.Frame());
		}
		var frame = qrx$frames.get(group);
		frame.discard();
		qrx$taken = net.qrxclient.qrx.client.modules.performance.GpuParticles.active() && frame.upload(submits);
		qrx$skipped = false;
		try {
			original.call(context, submits, flag);
		} finally {
			// vanilla built the quads after all (the hook below is missing): never draw them twice
			if (qrx$taken && !qrx$skipped) {
				frame.discard();
			}
			qrx$taken = false;
		}
	}

	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "prepareGroup", require = 0, at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;layers()Ljava/util/Set;"))
	private java.util.Set<net.minecraft.client.particle.SingleQuadParticle.Layer> qrx$noCpuQuads(net.minecraft.client.renderer.state.level.QuadParticleRenderState state,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<java.util.Set<net.minecraft.client.particle.SingleQuadParticle.Layer>> original) {
		if (qrx$taken) {
			qrx$skipped = true;
			return java.util.Set.of();
		}
		return original.call(state);
	}

	//? if >=26.3 {
	/^@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "executeGroup", require = 0)
	private void qrx$gpuDraw(net.minecraft.client.renderer.feature.FeatureFrameContext context, net.minecraft.client.renderer.oit.OitStage stage,
			com.mojang.renderpearl.api.commands.RenderPass pass, int group,
			java.util.List<net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer.Submit> submits, boolean flag,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		original.call(context, stage, pass, group, submits, flag);
		if (stage == null && group < qrx$groups) {
			qrx$frames.get(group).draw(pass, context.textureManager());
		}
	}
	^///?} else {
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "executeGroup", require = 0, at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/feature/QuadParticleFeatureRenderer;drawLayers(Lnet/minecraft/client/renderer/StagedVertexBuffer;Ljava/util/Map;Lcom/mojang/blaze3d/systems/RenderPass;Lnet/minecraft/client/renderer/texture/TextureManager;)V"))
	private void qrx$gpuDraw(net.minecraft.client.renderer.StagedVertexBuffer buffer, java.util.Map<?, ?> layers, com.mojang.blaze3d.systems.RenderPass pass,
			net.minecraft.client.renderer.texture.TextureManager textures, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original,
			@com.llamalad7.mixinextras.sugar.Local(argsOnly = true) int group) {
		original.call(buffer, layers, pass, textures);
		if (group < qrx$groups) {
			qrx$frames.get(group).draw(pass, textures);
		}
	}
	//?}

	@org.spongepowered.asm.mixin.injection.Inject(method = "finishExecute", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
	private void qrx$forgetGroups(net.minecraft.client.renderer.feature.FeatureFrameContext context, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		qrx$groups = 0;
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboGpuParticleMixin {
	// 1.21.10 and newer only.
}
*///?}

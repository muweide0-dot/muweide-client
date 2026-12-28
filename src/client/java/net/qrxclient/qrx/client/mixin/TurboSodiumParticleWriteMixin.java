package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 && <26.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.api.vertex.format.common.ParticleVertex;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Unique;
//?} else if >=26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.api.vertex.format.common.ParticleVertex;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Unique;
*///?}

/**
 * QRX_ Turbo - particle direct write (Sodium): Sodium writes each particle quad by opening a MemoryStack frame
 * ({@code MemoryStack.stackPush()} = a ThreadLocal lookup), building the 4 vertices in it and pushing them. With the
 * tens of thousands of particles of a TNT array that ThreadLocal lookup alone was ~21% of the render thread (profiled
 * 2026-11-11). This writes the same 4 vertices (same corners, UVs, ABGR colour and light as Sodium) into one reused
 * native scratch and pushes them with a stack owned by the render thread - no per-particle ThreadLocal, no per-particle
 * stack frame. Anything that isn't a Sodium-writable consumer, or not on the render thread, takes the original path.
 * Off with -Dqrx.particleDirectWrite=false.
 */
//? if >=1.21.11 && <26.1 {
@Mixin(net.minecraft.client.particle.BillboardParticleSubmittable.class)
public abstract class TurboSodiumParticleWriteMixin {

	@Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.particleDirectWrite"));
	// -Dqrx.particleLayerRedirect=false: vanilla's per-particle call goes through the @WrapMethod again (old path)
	@Unique
	private static final boolean LAYER_REDIRECT = !"false".equals(System.getProperty("qrx.particleLayerRedirect"));
	@Unique
	private static final Quaternionf QRX_$Q = new Quaternionf();
	@Unique
	private static final Vector3f QRX_$V = new Vector3f();
	@Unique
	private static final float[] QRX_$C = new float[12];
	@Unique
	private static final boolean QUAD_VERIFY = Boolean.getBoolean("qrx.particleQuadVerify");
	@Unique
	private static long qrx$quadChecked;
	@Unique
	private static long qrx$quadBad;
	// -Dqrx.noParticleQuadMath=true / -Dqrx.perfAB=pmath: the old per-corner JOML rotation
	@Unique
	private static final boolean QUAD_MATH = !Boolean.getBoolean("qrx.noParticleQuadMath");
	@Unique
	private static final boolean QUAD_MATH_AB = net.qrxclient.qrx.client.util.PerfAB.listed("pmath");
	// Quads collected before one push: every push reserves buffer space (16% of the render thread when done per quad).
	@Unique
	private static final int BATCH_QUADS = 512;
	@Unique
	private static long qrx$scratch;
	@Unique
	private static MemoryStack qrx$stack;
	// While a layer is being built: its writer and how many quads wait in the scratch.
	@Unique
	private static Object qrx$batchWriter;
	@Unique
	private static VertexConsumer qrx$batchConsumer;
	@Unique
	private static int qrx$batched;
	@Unique
	private static boolean qrx$inLayer;

	// 1.21.11 builds every layer in one submit() (a new BufferBuilder per layer, so a layer change flushes by itself)
	@WrapMethod(method = "submit(Lnet/minecraft/client/render/command/LayeredCustomCommandRenderer$VerticesCache;)Lnet/minecraft/client/particle/BillboardParticleSubmittable$Buffers;",
			require = 0)
	private net.minecraft.client.particle.BillboardParticleSubmittable.Buffers qrx$batchLayer(
			net.minecraft.client.render.command.LayeredCustomCommandRenderer.VerticesCache cache,
			Operation<net.minecraft.client.particle.BillboardParticleSubmittable.Buffers> original) {
		if (!ON || qrx$inLayer || !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
			return original.call(cache);
		}
		qrx$inLayer = true;
		try {
			return original.call(cache);
		} finally {
			qrx$flush();
			qrx$inLayer = false;
			qrx$batchWriter = null;
			qrx$batchConsumer = null;
		}
	}

	// a layer's vertices must all be in the buffer before submit() reads where the layer ends
	@org.spongepowered.asm.mixin.injection.Inject(method = "submit(Lnet/minecraft/client/render/command/LayeredCustomCommandRenderer$VerticesCache;)Lnet/minecraft/client/particle/BillboardParticleSubmittable$Buffers;",
			at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
					target = "Lnet/minecraft/client/particle/BillboardParticleSubmittable$Vertices;render(Lnet/minecraft/client/particle/BillboardParticleSubmittable$Consumer;)V",
					shift = org.spongepowered.asm.mixin.injection.At.Shift.AFTER), require = 0)
	private void qrx$flushAfterLayer(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<?> cir) {
		qrx$flush();
	}

	// a mod calling the quad writer directly
	@WrapMethod(method = "drawFace", require = 0)
	private void qrx$directWrite(VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light, Operation<Void> original) {
		if (!qrx$write(consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light)) {
			original.call(consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light);
		}
	}

	// vanilla's own call for every particle (the layer lambda), wrapped at the call site: QRX_'s direct write skips the
	// call; off or not writable, original (and any other mod's wrap of this call) draws it
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "method_74753", require = 0, at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/BillboardParticleSubmittable;drawFace(Lnet/minecraft/client/render/VertexConsumer;FFFFFFFFFFFFII)V"))
	private void qrx$directWriteLayer(net.minecraft.client.particle.BillboardParticleSubmittable self, VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light, Operation<Void> original) {
		if (!LAYER_REDIRECT || !qrx$write(consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light)) {
			original.call(self, consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light);
		}
	}

	@org.spongepowered.asm.mixin.Shadow
	protected abstract void drawFace(VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light);

	// True = written into the batch; false = not a Sodium-writable consumer / not the render thread (caller draws vanilla).
	@Unique
	private static boolean qrx$write(VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light) {
		// by name: Sodium 0.9.3-beta.5 renamed tryOf/push (sodium$...) and calling the old one crashed every 26.3 player
		Object writer = ON && net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo
				&& com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread() ? net.qrxclient.qrx.client.util.SodiumWriter.tryOf(consumer) : null;
		if (writer == null) {
			qrx$flush();
			return false;
		}
		if (qrx$scratch == 0L) {
			qrx$scratch = MemoryUtil.nmemAlloc((long) BATCH_QUADS * 4L * ParticleVertex.STRIDE);
			qrx$stack = MemoryStack.create(16 * 1024);
		}
		if (consumer != qrx$batchConsumer) {
			qrx$flush();
			qrx$batchConsumer = consumer;
			qrx$batchWriter = writer;
		}
		int abgr = ColorARGB.toABGR(color);
		long p = qrx$scratch + (long) qrx$batched * 4L * ParticleVertex.STRIDE;
		if (QUAD_MATH && !(QUAD_MATH_AB && net.qrxclient.qrx.client.util.PerfAB.offPhase)) {
			// the rotation is built once per quad, the four corners are adds (bit-identical positions)
			float[] c = QRX_$C;
			net.qrxclient.qrx.client.util.ParticleQuadMath.corners(c, qx, qy, qz, qw, size, x, y, z);
			if (QUAD_VERIFY) {
				// dev check (-Dqrx.particleQuadVerify=true): the four corners against JOML's per-corner rotation
				Quaternionf vq = QRX_$Q.set(qx, qy, qz, qw);
				float[][] cs = {{1f, -1f}, {1f, 1f}, {-1f, 1f}, {-1f, -1f}};
				for (int k = 0; k < 4; k++) {
					Vector3f v = QRX_$V.set(cs[k][0], cs[k][1], 0f).rotate(vq).mul(size).add(x, y, z);
					if (Float.floatToIntBits(v.x) != Float.floatToIntBits(c[k * 3]) || Float.floatToIntBits(v.y) != Float.floatToIntBits(c[k * 3 + 1])
							|| Float.floatToIntBits(v.z) != Float.floatToIntBits(c[k * 3 + 2])) {
						qrx$quadBad++;
					}
				}
				if (++qrx$quadChecked % 100000 == 0) {
					net.qrxclient.qrx.QrxClient.LOGGER.info("[Turbo] particle quad verify: {} quads checked, {} corner mismatches", qrx$quadChecked, qrx$quadBad);
				}
			}
			ParticleVertex.put(p, c[0], c[1], c[2], u1, v1, abgr, light);
			ParticleVertex.put(p + ParticleVertex.STRIDE, c[3], c[4], c[5], u1, v0, abgr, light);
			ParticleVertex.put(p + 2L * ParticleVertex.STRIDE, c[6], c[7], c[8], u0, v0, abgr, light);
			ParticleVertex.put(p + 3L * ParticleVertex.STRIDE, c[9], c[10], c[11], u0, v1, abgr, light);
		} else {
			Quaternionf q = QRX_$Q.set(qx, qy, qz, qw);
			qrx$corner(p, q, 1f, -1f, size, x, y, z, u1, v1, abgr, light);
			qrx$corner(p + ParticleVertex.STRIDE, q, 1f, 1f, size, x, y, z, u1, v0, abgr, light);
			qrx$corner(p + 2L * ParticleVertex.STRIDE, q, -1f, 1f, size, x, y, z, u0, v0, abgr, light);
			qrx$corner(p + 3L * ParticleVertex.STRIDE, q, -1f, -1f, size, x, y, z, u0, v1, abgr, light);
		}
		qrx$batched++;
		// outside a layer build (a mod calling in directly) every quad goes out at once, as before
		if (!qrx$inLayer || qrx$batched == BATCH_QUADS) {
			qrx$flush();
		}
		return true;
	}

	@Unique
	private static void qrx$flush() {
		if (qrx$batched > 0 && qrx$batchWriter != null) {
			net.qrxclient.qrx.client.util.SodiumWriter.push(qrx$batchWriter, qrx$stack, qrx$scratch, qrx$batched * 4, ParticleVertex.FORMAT);
		}
		qrx$batched = 0;
	}

	@Unique
	private static void qrx$corner(long ptr, Quaternionf q, float cx, float cy, float size, float x, float y, float z, float u, float v,
			int abgr, int light) {
		Vector3f p = QRX_$V.set(cx, cy, 0f).rotate(q).mul(size).add(x, y, z);
		ParticleVertex.put(ptr, p.x, p.y, p.z, u, v, abgr, light);
	}
}
//?} else if >=26.2 {
/*@Mixin(net.minecraft.client.renderer.state.level.QuadParticleRenderState.class)
public abstract class TurboSodiumParticleWriteMixin {

	@Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.particleDirectWrite"));
	// -Dqrx.particleLayerRedirect=false: vanilla's per-particle call goes through the @WrapMethod again (old path)
	@Unique
	private static final boolean LAYER_REDIRECT = !"false".equals(System.getProperty("qrx.particleLayerRedirect"));
	@Unique
	private static final Quaternionf QRX_$Q = new Quaternionf();
	@Unique
	private static final Vector3f QRX_$V = new Vector3f();
	@Unique
	private static final float[] QRX_$C = new float[12];
	@Unique
	private static final boolean QUAD_VERIFY = Boolean.getBoolean("qrx.particleQuadVerify");
	@Unique
	private static long qrx$quadChecked;
	@Unique
	private static long qrx$quadBad;
	// -Dqrx.noParticleQuadMath=true / -Dqrx.perfAB=pmath: the old per-corner JOML rotation
	@Unique
	private static final boolean QUAD_MATH = !Boolean.getBoolean("qrx.noParticleQuadMath");
	@Unique
	private static final boolean QUAD_MATH_AB = net.qrxclient.qrx.client.util.PerfAB.listed("pmath");
	// Quads collected before one push: every push reserves buffer space (16% of the render thread when done per quad).
	@Unique
	private static final int BATCH_QUADS = 512;
	@Unique
	private static long qrx$scratch;
	@Unique
	private static MemoryStack qrx$stack;
	// While a layer is being built: its writer and how many quads wait in the scratch.
	@Unique
	private static Object qrx$batchWriter;
	@Unique
	private static VertexConsumer qrx$batchConsumer;
	@Unique
	private static int qrx$batched;
	@Unique
	private static boolean qrx$inLayer;

	@WrapMethod(method = "buildLayer", require = 0)
	private void qrx$batchLayer(net.minecraft.client.particle.SingleQuadParticle.Layer layer, VertexConsumer consumer, Operation<Void> original) {
		if (!ON || qrx$inLayer || !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
			original.call(layer, consumer);
			return;
		}
		qrx$inLayer = true;
		try {
			original.call(layer, consumer);
		} finally {
			qrx$flush();
			qrx$inLayer = false;
			qrx$batchWriter = null;
			qrx$batchConsumer = null;
		}
	}

	// a mod calling the quad writer directly
	@WrapMethod(method = "renderRotatedQuad", require = 0)
	private void qrx$directWrite(VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light, Operation<Void> original) {
		if (!qrx$write(consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light)) {
			original.call(consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light);
		}
	}

	// vanilla's own call for every particle (the layer lambda), wrapped at the call site: QRX_'s direct write skips the
	// call; off or not writable, original (and any other mod's wrap of this call) draws it
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "lambda$buildLayer$0", require = 0, at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;renderRotatedQuad(Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFFFFFFFFFII)V"))
	private void qrx$directWriteLayer(net.minecraft.client.renderer.state.level.QuadParticleRenderState self, VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light, Operation<Void> original) {
		if (!LAYER_REDIRECT || !qrx$write(consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light)) {
			original.call(self, consumer, x, y, z, qx, qy, qz, qw, size, u0, u1, v0, v1, color, light);
		}
	}

	@org.spongepowered.asm.mixin.Shadow
	protected abstract void renderRotatedQuad(VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light);

	// True = written into the batch; false = not a Sodium-writable consumer / not the render thread (caller draws vanilla).
	@Unique
	private static boolean qrx$write(VertexConsumer consumer, float x, float y, float z, float qx, float qy, float qz, float qw, float size,
			float u0, float u1, float v0, float v1, int color, int light) {
		// by name: Sodium 0.9.3-beta.5 renamed tryOf/push (sodium$...) and calling the old one crashed every 26.3 player
		Object writer = ON && net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo
				&& com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread() ? net.qrxclient.qrx.client.util.SodiumWriter.tryOf(consumer) : null;
		if (writer == null) {
			qrx$flush();
			return false;
		}
		if (qrx$scratch == 0L) {
			qrx$scratch = MemoryUtil.nmemAlloc((long) BATCH_QUADS * 4L * ParticleVertex.STRIDE);
			qrx$stack = MemoryStack.create(16 * 1024);
		}
		if (consumer != qrx$batchConsumer) {
			qrx$flush();
			qrx$batchConsumer = consumer;
			qrx$batchWriter = writer;
		}
		int abgr = ColorARGB.toABGR(color);
		long p = qrx$scratch + (long) qrx$batched * 4L * ParticleVertex.STRIDE;
		if (QUAD_MATH && !(QUAD_MATH_AB && net.qrxclient.qrx.client.util.PerfAB.offPhase)) {
			// the rotation is built once per quad, the four corners are adds (bit-identical positions)
			float[] c = QRX_$C;
			net.qrxclient.qrx.client.util.ParticleQuadMath.corners(c, qx, qy, qz, qw, size, x, y, z);
			if (QUAD_VERIFY) {
				// dev check (-Dqrx.particleQuadVerify=true): the four corners against JOML's per-corner rotation
				Quaternionf vq = QRX_$Q.set(qx, qy, qz, qw);
				float[][] cs = {{1f, -1f}, {1f, 1f}, {-1f, 1f}, {-1f, -1f}};
				for (int k = 0; k < 4; k++) {
					Vector3f v = QRX_$V.set(cs[k][0], cs[k][1], 0f).rotate(vq).mul(size).add(x, y, z);
					if (Float.floatToIntBits(v.x) != Float.floatToIntBits(c[k * 3]) || Float.floatToIntBits(v.y) != Float.floatToIntBits(c[k * 3 + 1])
							|| Float.floatToIntBits(v.z) != Float.floatToIntBits(c[k * 3 + 2])) {
						qrx$quadBad++;
					}
				}
				if (++qrx$quadChecked % 100000 == 0) {
					net.qrxclient.qrx.QrxClient.LOGGER.info("[Turbo] particle quad verify: {} quads checked, {} corner mismatches", qrx$quadChecked, qrx$quadBad);
				}
			}
			ParticleVertex.put(p, c[0], c[1], c[2], u1, v1, abgr, light);
			ParticleVertex.put(p + ParticleVertex.STRIDE, c[3], c[4], c[5], u1, v0, abgr, light);
			ParticleVertex.put(p + 2L * ParticleVertex.STRIDE, c[6], c[7], c[8], u0, v0, abgr, light);
			ParticleVertex.put(p + 3L * ParticleVertex.STRIDE, c[9], c[10], c[11], u0, v1, abgr, light);
		} else {
			Quaternionf q = QRX_$Q.set(qx, qy, qz, qw);
			qrx$corner(p, q, 1f, -1f, size, x, y, z, u1, v1, abgr, light);
			qrx$corner(p + ParticleVertex.STRIDE, q, 1f, 1f, size, x, y, z, u1, v0, abgr, light);
			qrx$corner(p + 2L * ParticleVertex.STRIDE, q, -1f, 1f, size, x, y, z, u0, v0, abgr, light);
			qrx$corner(p + 3L * ParticleVertex.STRIDE, q, -1f, -1f, size, x, y, z, u0, v1, abgr, light);
		}
		qrx$batched++;
		// outside a layer build (a mod calling in directly) every quad goes out at once, as before
		if (!qrx$inLayer || qrx$batched == BATCH_QUADS) {
			qrx$flush();
		}
		return true;
	}

	@Unique
	private static void qrx$flush() {
		if (qrx$batched > 0 && qrx$batchWriter != null) {
			net.qrxclient.qrx.client.util.SodiumWriter.push(qrx$batchWriter, qrx$stack, qrx$scratch, qrx$batched * 4, ParticleVertex.FORMAT);
		}
		qrx$batched = 0;
	}

	@Unique
	private static void qrx$corner(long ptr, Quaternionf q, float cx, float cy, float size, float x, float y, float z, float u, float v,
			int abgr, int light) {
		Vector3f p = QRX_$V.set(cx, cy, 0f).rotate(q).mul(size).add(x, y, z);
		ParticleVertex.put(ptr, p.x, p.y, p.z, u, v, abgr, light);
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboSodiumParticleWriteMixin {
	// 26.2+ with Sodium only (QrxMixinPlugin skips it elsewhere).
}
*///?}

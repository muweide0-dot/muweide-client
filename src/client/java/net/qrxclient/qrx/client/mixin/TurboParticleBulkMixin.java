package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Turbo - particle quads written in one go (vanilla vertex builder, i.e. without Sodium's own writer). Vanilla
 * builds every particle quad from four new vectors, four full quaternion rotations and, per vertex, four builder calls
 * (position, uv, colour, light), each with its own begin/validate step: ~12% of the render thread with 9k particles on
 * screen. Here the quad's four vertices are reserved at once and written straight into the buffer in the builder's own
 * layout - the same bytes (the corner positions are bit-identical, see ParticleQuadMath). With Sodium its writer (and
 * QRX_'s direct write in front of it) takes the call first. Anything unusual (another layout, an unfinished vertex,
 * another thread) takes vanilla's path. 26.2+. Off with {@code -Dqrx.noParticleBulk=true}.
 */
//? if >=26.2 {
/*@Mixin(net.minecraft.client.renderer.state.level.QuadParticleRenderState.class)
public abstract class TurboParticleBulkMixin {

	@Unique
	private static final boolean qrx$OFF = Boolean.getBoolean("qrx.noParticleBulk");
	@Unique
	private static final boolean qrx$AB = net.qrxclient.qrx.client.util.PerfAB.listed("pbulk");
	@Unique
	private static final float[] qrx$C = new float[12];
	// {vertex size in bytes, position, color, uv0, uv2 offsets}; the particle format is the same quad after quad
	@Unique
	private static Object qrx$lastFormat;
	@Unique
	private static int[] qrx$lastLayout = new int[0];

	@org.spongepowered.asm.mixin.Shadow
	protected abstract void renderRotatedQuad(com.mojang.blaze3d.vertex.VertexConsumer buffer, float x, float y, float z, float rx, float ry,
			float rz, float rw, float size, float u0, float u1, float v0, float v1, int color, int light);

	// -Dqrx.particleBulkVerify=true (dev): every quad is also drawn through vanilla into a scratch builder and the bytes compared
	@Unique
	private static final boolean qrx$VERIFY = Boolean.getBoolean("qrx.particleBulkVerify");
	@Unique
	private static boolean qrx$verifying;
	@Unique
	private static long qrx$checked;
	@Unique
	private static long qrx$bad;

	@Inject(method = "renderRotatedQuad", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$bulk(com.mojang.blaze3d.vertex.VertexConsumer buffer, float x, float y, float z, float rx, float ry, float rz, float rw,
			float size, float u0, float u1, float v0, float v1, int color, int light, CallbackInfo ci) {
		if (qrx$OFF || qrx$verifying || qrx$AB && net.qrxclient.qrx.client.util.PerfAB.offPhase
				|| !(buffer instanceof com.mojang.blaze3d.vertex.BufferBuilder builder)
				|| !(buffer instanceof net.qrxclient.qrx.client.util.BulkVertexSink sink) || !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
			return;
		}
		if (qrx$VERIFY && qrx$checked < 200000) {
			qrx$verify(builder, x, y, z, rx, ry, rz, rw, size, u0, u1, v0, v1, color, light);
		}
		if (qrx$write(builder, sink, x, y, z, rx, ry, rz, rw, size, u0, u1, v0, v1, color, light)) {
			ci.cancel();
		}
	}

	// true = the four vertices are in the buffer; false = nothing written, vanilla draws it
	@Unique
	private static boolean qrx$write(com.mojang.blaze3d.vertex.BufferBuilder builder, net.qrxclient.qrx.client.util.BulkVertexSink sink,
			float x, float y, float z, float rx, float ry, float rz, float rw, float size, float u0, float u1, float v0, float v1, int color, int light) {
		var format = ((TurboGlyphFormatAccessor) builder).qrx$format();
		int[] layout;
		if (format == qrx$lastFormat) {
			layout = qrx$lastLayout;
		} else {
			layout = new int[] {format.getVertexSize(), -1, -1, -1, -1};
			for (var element : format.getElements()) {
				switch (element.name()) {
					case "Position" -> layout[1] = element.offset();
					case "Color" -> layout[2] = element.offset();
					case "UV0" -> layout[3] = element.offset();
					case "UV2" -> layout[4] = element.offset();
					default -> layout = new int[0];
				}
				if (layout.length == 0) {
					break;
				}
			}
			if (layout.length != 0 && (layout[1] < 0 || layout[3] < 0 || layout[2] < 0 || layout[4] < 0)) {
				layout = new int[0];
			}
			qrx$lastFormat = format;
			qrx$lastLayout = layout;
		}
		if (layout.length == 0) {
			return false;
		}
		long p = sink.qrx$reserveRawVertices(4);
		if (p == -1L) {
			return false;
		}
		float[] c = qrx$C;
		net.qrxclient.qrx.client.util.ParticleQuadMath.corners(c, rx, ry, rz, rw, size, x, y, z);
		int abgr = color & 0xFF00FF00 | (color >>> 16) & 0xFF | (color & 0xFF) << 16;
		int stride = layout[0];
		qrx$vertex(p, layout, c[0], c[1], c[2], u1, v1, abgr, light);
		qrx$vertex(p + stride, layout, c[3], c[4], c[5], u1, v0, abgr, light);
		qrx$vertex(p + stride * 2L, layout, c[6], c[7], c[8], u0, v0, abgr, light);
		qrx$vertex(p + stride * 3L, layout, c[9], c[10], c[11], u0, v1, abgr, light);
		return true;
	}

	@Unique
	private void qrx$verify(com.mojang.blaze3d.vertex.BufferBuilder live, float x, float y, float z, float rx, float ry, float rz, float rw,
			float size, float u0, float u1, float v0, float v1, int color, int light) {
		qrx$verifying = true;
		try (var memoryA = new com.mojang.blaze3d.vertex.ByteBufferBuilder(2048); var memoryB = new com.mojang.blaze3d.vertex.ByteBufferBuilder(2048)) {
			var format = ((TurboGlyphFormatAccessor) live).qrx$format();
			java.lang.reflect.Field topologyField;
			try {
				topologyField = live.getClass().getDeclaredField("primitiveTopology");
			} catch (NoSuchFieldException e) {
				topologyField = live.getClass().getDeclaredField("mode");
			}
			topologyField.setAccessible(true);
			Object topology = topologyField.get(live);
			var constructor = com.mojang.blaze3d.vertex.BufferBuilder.class.getConstructors()[0];
			var a = (com.mojang.blaze3d.vertex.BufferBuilder) constructor.newInstance(memoryA, topology, format);
			var b = (com.mojang.blaze3d.vertex.BufferBuilder) constructor.newInstance(memoryB, topology, format);
			this.renderRotatedQuad(a, x, y, z, rx, ry, rz, rw, size, u0, u1, v0, v1, color, light);
			boolean wrote = qrx$write(b, (net.qrxclient.qrx.client.util.BulkVertexSink) b, x, y, z, rx, ry, rz, rw, size, u0, u1, v0, v1, color, light);
			try (var meshA = a.buildOrThrow(); var meshB = b.buildOrThrow()) {
				java.nio.ByteBuffer va = meshA.vertexBuffer();
				java.nio.ByteBuffer vb = meshB.vertexBuffer();
				qrx$checked++;
				if (!wrote || !va.equals(vb)) {
					qrx$bad++;
					if (qrx$bad <= 3) {
						net.qrxclient.qrx.QrxClient.LOGGER.warn("[Turbo] particle bulk verify: MISMATCH wrote={} vanilla {} bytes, bulk {} bytes", wrote, va.remaining(), vb.remaining());
					}
				}
				if (qrx$checked % 50000 == 0 || qrx$checked == 1000) {
					net.qrxclient.qrx.QrxClient.LOGGER.info("[Turbo] particle bulk verify: {} quads checked, {} mismatches", qrx$checked, qrx$bad);
				}
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			qrx$checked = Long.MAX_VALUE;
			net.qrxclient.qrx.QrxClient.LOGGER.warn("[Turbo] particle bulk verify failed to run", e);
		} finally {
			qrx$verifying = false;
		}
	}

	@Unique
	private static void qrx$vertex(long p, int[] layout, float x, float y, float z, float u, float v, int abgr, int light) {
		long at = p + layout[1];
		MemoryUtil.memPutFloat(at, x);
		MemoryUtil.memPutFloat(at + 4, y);
		MemoryUtil.memPutFloat(at + 8, z);
		MemoryUtil.memPutInt(p + layout[2], abgr);
		MemoryUtil.memPutFloat(p + layout[3], u);
		MemoryUtil.memPutFloat(p + layout[3] + 4, v);
		MemoryUtil.memPutInt(p + layout[4], light);
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboParticleBulkMixin {
	// 26.2+ only (26.1's vertex format API is another one: vanilla path there).
}
//?}

package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.buffers.Std140Builder;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.world.phys.Vec3;
import net.qrxclient.qrx.client.modules.rendering.QrxShaderLights;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import net.qrxclient.qrx.client.modules.rendering.QrxShadowMap;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Unique;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;
*///?}
//? if >=1.21.10 && <26.1 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.buffers.Std140Builder;
import net.qrxclient.qrx.client.modules.rendering.QrxShaderLights;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import net.qrxclient.qrx.client.modules.rendering.QrxShadowMap;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Unique;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;
//?}

/**
 * QRX_ Shaders: grows vanilla's Globals uniform block (bound to terrain, sky, post and most other
 * pipelines) by {@link QrxShadersModule#GLOBALS_EXTRA} bytes and fills them every frame - sun
 * direction, camera position, time, sky colour, rain and the packed settings. Shaders that declare
 * the shorter vanilla block are unaffected (std140 lets a buffer be larger than the block).
 */
//? if >=26.2 {
/*@Mixin(GlobalSettingsUniform.class)
public abstract class QrxShadersGlobalsMixin {

	@Unique
	private static final float[] QRX_INFO = new float[16];

	@ModifyExpressionValue(method = {"<init>", "update"}, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/renderer/GlobalSettingsUniform;UBO_SIZE:I", opcode = Opcodes.GETSTATIC))
	private int qrx$growBlock(int vanilla) {
		return ((vanilla + 15) & ~15) + QrxShadersModule.GLOBALS_EXTRA;
	}

	@WrapOperation(method = "update", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;get()Ljava/nio/ByteBuffer;"))
	private ByteBuffer qrx$appendShaderData(Std140Builder builder, Operation<ByteBuffer> original, @Local(argsOnly = true) Vec3 camera) {
		if (!QrxShadersModule.active()) {
			// Shaders off: no per-frame work at all (vanilla's shaders only read their own part of the block).
			QrxShadowMap.valid = false;
			return original.call(builder);
		}
		var level = net.minecraft.client.Minecraft.getInstance().level;
		float rain = level == null ? 0f : level.getRainLevel(1f);
		QrxShadersModule.writeGlobals(QrxShadersModule.FRAME_FLOATS, QrxShadersModule.FRAME_PACKS, camera.x, camera.y, camera.z, rain);
		float[] f = QrxShadersModule.FRAME_FLOATS;
		int[] p = QrxShadersModule.FRAME_PACKS;
		builder.putVec4(f[0], f[1], f[2], f[3]).putVec4(f[4], f[5], f[6], f[7]).putVec4(f[8], f[9], f[10], f[11])
				.putIVec4(p[0], p[1], p[2], p[3]).putIVec4(p[4], p[5], p[6], p[7]).putIVec4(p[8], p[9], p[10], p[11])
				.putIVec4(p[12], p[13], p[14], p[15]);
		// Camera matrices for the post lighting pass (rebuilding positions from depth). The camera
		// state is already extracted for this frame when Globals is written.
		var cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
		Matrix4f proj = cam == null || cam.projectionMatrix == null ? new Matrix4f() : cam.projectionMatrix;
		Matrix4f view = cam == null || cam.viewRotationMatrix == null ? new Matrix4f() : cam.viewRotationMatrix;
		builder.putMat4f(proj).putMat4f(new Matrix4f(proj).invert()).putMat4f(view).putMat4f(new Matrix4f(view).invert());
		boolean zZeroToOne = com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
		// The sun camera for this frame's shadow pass (sun by day, moon by night). The sun moves in the x/y plane;
		// FRAME_FLOATS[2] carries packed settings (qrx_extra), never a direction - it used to tip the sun flat along z.
		float[] f2 = QrxShadersModule.FRAME_FLOATS;
		float sign = f2[1] > -0.08f ? 1f : -1f;
		QrxShadowMap.update(f2[0] * sign, f2[1] * sign, 0f, camera.x, camera.y, camera.z, zZeroToOne,
				net.minecraft.client.Minecraft.getInstance().getFps());
		builder.putMat4f(QrxShadowMap.SHADER);
		float[] info = QRX_INFO;
		QrxShadersModule.writeLightInfo(info, camera.x, camera.y, camera.z, zZeroToOne);
		// QrxLightInfo3.z: what the camera is in (1 water, 2 lava, 3 powder snow) for the underwater look.
		var fog = cam == null ? null : cam.fogType;
		info[10] = !QrxShadersModule.active() || fog == null ? 0f : fog == net.minecraft.world.level.material.FogType.WATER ? 1f
				: fog == net.minecraft.world.level.material.FogType.LAVA ? 2f : fog == net.minecraft.world.level.material.FogType.POWDER_SNOW ? 3f : 0f;
		builder.putVec4(info[0], info[1], info[2], info[3]).putVec4(info[4], info[5], info[6], info[7]).putVec4(info[8], info[9], info[10], info[11])
				.putVec4(info[12], info[13], info[14], info[15]);
		float[] l = QrxShadersModule.FRAME_LIGHTS;
		int count = (int) info[0];
		for (int i = 0; i < QrxShaderLights.MAX; i++) {
			if (i < count) {
				int o = i * 8;
				builder.putVec4(l[o], l[o + 1], l[o + 2], l[o + 3]).putVec4(l[o + 4], l[o + 5], l[o + 6], l[o + 7]);
			} else {
				builder.putVec4(0f, 0f, 0f, 0f).putVec4(0f, 0f, 0f, 0f);
			}
		}
		float[] ents = QrxShadersModule.FRAME_ENTITIES;
		for (int i = 0; i < QrxShaderLights.MAX_ENTITIES; i++) {
			if (i < QrxShadersModule.frameEntityCount) {
				int o = i * 8;
				builder.putVec4(ents[o], ents[o + 1], ents[o + 2], ents[o + 3]).putVec4(ents[o + 4], 0f, 0f, 0f);
			} else {
				builder.putVec4(0f, 0f, 0f, 0f).putVec4(0f, 0f, 0f, 0f);
			}
		}
		builder.putMat4f(QrxShadowMap.NEAR_SHADOW);
		return original.call(builder);
	}
}
*///?} else if >=26.1 {
/*@Mixin(GlobalSettingsUniform.class)
public abstract class QrxShadersGlobalsMixin {

	@Unique
	private static final float[] QRX_INFO = new float[16];

	@ModifyExpressionValue(method = {"<init>", "update"}, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/renderer/GlobalSettingsUniform;UBO_SIZE:I", opcode = Opcodes.GETSTATIC))
	private int qrx$growBlock(int vanilla) {
		return ((vanilla + 15) & ~15) + QrxShadersModule.GLOBALS_EXTRA;
	}

	// 26.1: QRX_ Shaders' screen passes only (QrxShadersModule.SCREEN_PASSES_ONLY) - no sun shadow map, GL clip depth
	@WrapOperation(method = "update", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;get()Ljava/nio/ByteBuffer;"))
	private ByteBuffer qrx$appendShaderData(Std140Builder builder, Operation<ByteBuffer> original, @Local(argsOnly = true) Vec3 camera) {
		QrxShadowMap.valid = false;
		if (!QrxShadersModule.active()) {
			return original.call(builder);
		}
		var level = net.minecraft.client.Minecraft.getInstance().level;
		float rain = level == null ? 0f : level.getRainLevel(1f);
		QrxShadersModule.writeGlobals(QrxShadersModule.FRAME_FLOATS, QrxShadersModule.FRAME_PACKS, camera.x, camera.y, camera.z, rain);
		float[] f = QrxShadersModule.FRAME_FLOATS;
		int[] p = QrxShadersModule.FRAME_PACKS;
		builder.putVec4(f[0], f[1], f[2], f[3]).putVec4(f[4], f[5], f[6], f[7]).putVec4(f[8], f[9], f[10], f[11])
				.putIVec4(p[0], p[1], p[2], p[3]).putIVec4(p[4], p[5], p[6], p[7]).putIVec4(p[8], p[9], p[10], p[11])
				.putIVec4(p[12], p[13], p[14], p[15]);
		var cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
		Matrix4f proj = cam == null || cam.projectionMatrix == null ? new Matrix4f() : new Matrix4f(cam.projectionMatrix);
		Matrix4f view = cam == null || cam.viewRotationMatrix == null ? new Matrix4f() : new Matrix4f(cam.viewRotationMatrix);
		builder.putMat4f(proj).putMat4f(new Matrix4f(proj).invert()).putMat4f(view).putMat4f(new Matrix4f(view).invert());
		boolean zZeroToOne = false;
		builder.putMat4f(QrxShadowMap.SHADER);
		float[] info = QRX_INFO;
		QrxShadersModule.writeLightInfo(info, camera.x, camera.y, camera.z, zZeroToOne);
		var fog = cam == null ? null : cam.fogType;
		info[10] = fog == null ? 0f : fog == net.minecraft.world.level.material.FogType.WATER ? 1f
				: fog == net.minecraft.world.level.material.FogType.LAVA ? 2f : fog == net.minecraft.world.level.material.FogType.POWDER_SNOW ? 3f : 0f;
		builder.putVec4(info[0], info[1], info[2], info[3]).putVec4(info[4], info[5], info[6], info[7]).putVec4(info[8], info[9], info[10], info[11])
				.putVec4(info[12], info[13], info[14], info[15]);
		float[] l = QrxShadersModule.FRAME_LIGHTS;
		int count = (int) info[0];
		for (int i = 0; i < QrxShaderLights.MAX; i++) {
			if (i < count) {
				int o = i * 8;
				builder.putVec4(l[o], l[o + 1], l[o + 2], l[o + 3]).putVec4(l[o + 4], l[o + 5], l[o + 6], l[o + 7]);
			} else {
				builder.putVec4(0f, 0f, 0f, 0f).putVec4(0f, 0f, 0f, 0f);
			}
		}
		float[] ents = QrxShadersModule.FRAME_ENTITIES;
		for (int i = 0; i < QrxShaderLights.MAX_ENTITIES; i++) {
			if (i < QrxShadersModule.frameEntityCount) {
				int o = i * 8;
				builder.putVec4(ents[o], ents[o + 1], ents[o + 2], ents[o + 3]).putVec4(ents[o + 4], 0f, 0f, 0f);
			} else {
				builder.putVec4(0f, 0f, 0f, 0f).putVec4(0f, 0f, 0f, 0f);
			}
		}
		builder.putMat4f(QrxShadowMap.NEAR_SHADOW);
		return original.call(builder);
	}
}
*///?} else if >=1.21.11 {
@Mixin(net.minecraft.client.gl.GlobalSettings.class)
public abstract class QrxShadersGlobalsMixin {

	@Unique
	private static final float[] QRX_INFO = new float[16];

	@ModifyExpressionValue(method = {"<init>", "set"}, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/gl/GlobalSettings;SIZE:I", opcode = Opcodes.GETSTATIC))
	private int qrx$growBlock(int vanilla) {
		return ((vanilla + 15) & ~15) + QrxShadersModule.GLOBALS_EXTRA;
	}

	// 1.21.11: as on 26.1 (screen passes only). The projection is the last level draw's (VkPackFramesMixin); the view
	// rotation comes from the camera
	@WrapOperation(method = "set", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;get()Ljava/nio/ByteBuffer;"))
	private ByteBuffer qrx$appendShaderData(Std140Builder builder, Operation<ByteBuffer> original,
			@Local(argsOnly = true) net.minecraft.client.render.Camera cameraObj) {
		QrxShadowMap.valid = false;
		if (!QrxShadersModule.active()) {
			return original.call(builder);
		}
		net.minecraft.util.math.Vec3d camera = cameraObj.getCameraPos();
		var level = net.minecraft.client.MinecraftClient.getInstance().world;
		float rain = level == null ? 0f : level.getRainGradient(1f);
		QrxShadersModule.writeGlobals(QrxShadersModule.FRAME_FLOATS, QrxShadersModule.FRAME_PACKS, camera.x, camera.y, camera.z, rain);
		float[] f = QrxShadersModule.FRAME_FLOATS;
		int[] p = QrxShadersModule.FRAME_PACKS;
		builder.putVec4(f[0], f[1], f[2], f[3]).putVec4(f[4], f[5], f[6], f[7]).putVec4(f[8], f[9], f[10], f[11])
				.putIVec4(p[0], p[1], p[2], p[3]).putIVec4(p[4], p[5], p[6], p[7]).putIVec4(p[8], p[9], p[10], p[11])
				.putIVec4(p[12], p[13], p[14], p[15]);
		Matrix4f proj = new Matrix4f(net.qrxclient.qrx.client.modules.rendering.VkPackFrame.PROJECTION);
		Matrix4f view = new Matrix4f().rotation(new org.joml.Quaternionf(cameraObj.getRotation()).conjugate());
		builder.putMat4f(proj).putMat4f(new Matrix4f(proj).invert()).putMat4f(view).putMat4f(new Matrix4f(view).invert());
		boolean zZeroToOne = false;
		builder.putMat4f(QrxShadowMap.SHADER);
		float[] info = QRX_INFO;
		QrxShadersModule.writeLightInfo(info, camera.x, camera.y, camera.z, zZeroToOne);
		var fog = cameraObj.getSubmersionType();
		info[10] = fog == null ? 0f : fog == net.minecraft.block.enums.CameraSubmersionType.WATER ? 1f
				: fog == net.minecraft.block.enums.CameraSubmersionType.LAVA ? 2f
				: fog == net.minecraft.block.enums.CameraSubmersionType.POWDER_SNOW ? 3f : 0f;
		builder.putVec4(info[0], info[1], info[2], info[3]).putVec4(info[4], info[5], info[6], info[7]).putVec4(info[8], info[9], info[10], info[11])
				.putVec4(info[12], info[13], info[14], info[15]);
		float[] l = QrxShadersModule.FRAME_LIGHTS;
		int count = (int) info[0];
		for (int i = 0; i < QrxShaderLights.MAX; i++) {
			if (i < count) {
				int o = i * 8;
				builder.putVec4(l[o], l[o + 1], l[o + 2], l[o + 3]).putVec4(l[o + 4], l[o + 5], l[o + 6], l[o + 7]);
			} else {
				builder.putVec4(0f, 0f, 0f, 0f).putVec4(0f, 0f, 0f, 0f);
			}
		}
		float[] ents = QrxShadersModule.FRAME_ENTITIES;
		for (int i = 0; i < QrxShaderLights.MAX_ENTITIES; i++) {
			if (i < QrxShadersModule.frameEntityCount) {
				int o = i * 8;
				builder.putVec4(ents[o], ents[o + 1], ents[o + 2], ents[o + 3]).putVec4(ents[o + 4], 0f, 0f, 0f);
			} else {
				builder.putVec4(0f, 0f, 0f, 0f).putVec4(0f, 0f, 0f, 0f);
			}
		}
		builder.putMat4f(QrxShadowMap.NEAR_SHADOW);
		return original.call(builder);
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadersGlobalsMixin {
	// QRX_ Shaders: 26.1 and newer, and 1.21.11 (QrxMixinPlugin skips it elsewhere).
}
*///?}

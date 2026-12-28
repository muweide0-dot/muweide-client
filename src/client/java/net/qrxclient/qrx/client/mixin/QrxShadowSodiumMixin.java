package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
//? if >=26.2 && <26.3 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuSampler;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.qrxclient.qrx.QrxClient;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import net.qrxclient.qrx.client.modules.rendering.QrxShadowLists;
import net.qrxclient.qrx.client.modules.rendering.QrxShadowMap;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Shaders' shadow pass: right before Sodium draws the frame's solid terrain, the solid and
 * cutout layers are drawn once more from the sun into {@link QrxShadowMap} - same meshes, same
 * draw batches, same pipeline, only the matrices (Sodium's globals) and the target change
 * ({@code QrxShadowTargetMixin}). Sodium writes its globals once per frame, so its "already
 * updated" flag is reset around the extra write.
 */
@Pseudo
//? if >=26.3 {
/*@Mixin(value = net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer.class, remap = false)
public abstract class QrxShadowSodiumMixin implements net.qrxclient.qrx.client.modules.rendering.QrxShadowPassHook {

	@org.spongepowered.asm.mixin.Shadow(remap = false)
	private net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager renderSectionManager;
	@org.spongepowered.asm.mixin.Shadow(remap = false)
	private net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager uniformBufferManager;
	@org.spongepowered.asm.mixin.Shadow(remap = false)
	private boolean useTranslucencySorting;
	@org.spongepowered.asm.mixin.Shadow(remap = false)
	private net.caffeinemc.mods.sodium.client.util.FogParameters lastFogParameters;

	@org.spongepowered.asm.mixin.Unique
	private static boolean qrx$failed;

	@org.spongepowered.asm.mixin.Unique
	private static java.lang.reflect.Method qrx$updateMethod;

	// Sodium 0.9.3-beta.5 added the camera to update(matrices, fog[, camera]) - call whichever this Sodium has.
	@org.spongepowered.asm.mixin.Unique
	private static void qrx$update(Object manager, Object matrices, Object fog, Object camera) throws Exception {
		java.lang.reflect.Method m = qrx$updateMethod;
		if (m == null) {
			for (java.lang.reflect.Method c : manager.getClass().getMethods()) {
				if (c.getName().equals("update") && (c.getParameterCount() == 2 || c.getParameterCount() == 3)) {
					m = c;
					if (c.getParameterCount() == 3) {
						break;
					}
				}
			}
			if (m == null) {
				throw new NoSuchMethodException("UniformBufferManager.update");
			}
			qrx$updateMethod = m;
		}
		if (m.getParameterCount() == 3) {
			m.invoke(manager, matrices, fog, camera);
		} else {
			m.invoke(manager, matrices, fog);
		}
	}

	// 26.3: called before the frame graph runs (Sodium has prepared the camera's batches; the terrain pass isn't open yet).
	@Override
	public void qrx$shadowPass(double x, double y, double z) {
		if (net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.rendering || qrx$failed
				|| !net.qrxclient.qrx.client.modules.rendering.QrxShadersModule.shadowMapActive()
				|| !net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.valid
				|| !net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.renderThisFrame
				|| renderSectionManager == null || uniformBufferManager == null || lastFogParameters == null) {
			return;
		}
		var renderer = renderSectionManager.getChunkRenderer();
		boolean[] cameraFlags = renderer instanceof net.qrxclient.qrx.client.modules.rendering.QrxShouldDrawAccess access
				? access.qrx$shouldDraw().clone() : null;
		net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.rendering = true;
		try {
			var target = net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.target();
			var device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
			device.createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), new org.joml.Vector4f(0f, 0f, 0f, 0f),
					target.getDepthTexture(), 0.0); // reversed Z: 0 = far
			var shadow = new net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices(
					net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.PROJECTION, net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.VIEW);
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
			var camera = new net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform(x, y, z);
			qrx$update(uniformBufferManager, shadow, lastFogParameters, camera);
			// Its own sections: everything around the player, not just what the camera sees.
			net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE.rebuild(renderSectionManager.regions, x, y, z,
					net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.RADIUS + 8f);
			renderer.prepare(net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE, camera, useTranslucencySorting);
			var sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache()
					.getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.NEAREST);
			var pass = device.createCommandEncoder().createRenderPass(() -> "QRX_ shadow map", target.getColorTextureView(),
					java.util.Optional.empty(), target.getDepthTextureView(), java.util.OptionalDouble.empty());
			try {
				for (var layer : new net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass[] {
						net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID,
						net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.CUTOUT}) {
					renderer.render(shadow, net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE, layer, camera, lastFogParameters,
							useTranslucencySorting, pass, sampler, uniformBufferManager.getUniformBuffer(), uniformBufferManager.getSectionTimeInfo(), null);
				}
			} finally {
				pass.close();
			}
		} catch (Throwable t) {
			qrx$failed = true;
			net.qrxclient.qrx.QrxClient.LOGGER.error("QRX_ Shaders: shadow pass failed - shadow map off for this session", t);
		} finally {
			net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.rendering = false;
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
			if (cameraFlags != null) {
				System.arraycopy(cameraFlags, 0, ((net.qrxclient.qrx.client.modules.rendering.QrxShouldDrawAccess) renderer).qrx$shouldDraw(), 0,
						cameraFlags.length);
			}
		}
	}

	// A running shader pack drew the terrain into its own passes this frame (QrxShadowPackTerrainMixin): the game's own
	// opaque and translucent terrain draws are skipped (also the OIT stages' translucent ones).
	@org.spongepowered.asm.mixin.injection.Inject(method = "drawChunkLayer", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true, require = 0)
	private void qrx$packReplacesTerrain(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.terrainReplaced
				&& !net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.packDrawing) {
			ci.cancel();
		}
	}

	@org.spongepowered.asm.mixin.Unique
	private static boolean qrx$packShadowFailed;

	// The pack's shadow program (26.3): the same meshes once more, with the pack's shadow matrices and pipeline, into the
	// pack's own shadow map - before the frame graph runs, like QRX_ Shaders' shadow map above.
	@Override
	public void qrx$packShadowPass(double x, double y, double z) {
		var hook = net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.hook;
		if (hook == null || qrx$packShadowFailed || net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.rendering || renderSectionManager == null
				|| uniformBufferManager == null || lastFogParameters == null || !hook.shadowWanted()) {
			return;
		}
		var renderer = renderSectionManager.getChunkRenderer();
		boolean[] cameraFlags = renderer instanceof net.qrxclient.qrx.client.modules.rendering.QrxShouldDrawAccess access
				? access.qrx$shouldDraw().clone() : null;
		boolean ok = false;
		net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = true;
		net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.rendering = true;
		try {
			var device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
			org.joml.Matrix4f projection = new org.joml.Matrix4f();
			org.joml.Matrix4f view = new org.joml.Matrix4f();
			hook.shadowBegin(device.createCommandEncoder(), projection, view);
			var shadow = new net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices(projection, view);
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
			var camera = new net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform(x, y, z);
			qrx$update(uniformBufferManager, shadow, lastFogParameters, camera);
			net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE.rebuild(renderSectionManager.regions, x, y, z, hook.shadowRadius() + 8f);
			renderer.prepare(net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE, camera, useTranslucencySorting);
			var sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache()
					.getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.NEAREST);
			var pass = (com.mojang.renderpearl.api.commands.RenderPass) hook.openShadowPass(device.createCommandEncoder(),
					net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID);
			if (pass != null) {
				try {
					for (var layer : new net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass[] {
							net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID,
							net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.CUTOUT}) {
						renderer.render(shadow, net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE, layer, camera, lastFogParameters,
								useTranslucencySorting, pass, sampler, uniformBufferManager.getUniformBuffer(), uniformBufferManager.getSectionTimeInfo(), null);
					}
					ok = true;
				} finally {
					pass.close();
				}
			}
		} catch (Throwable t) {
			qrx$packShadowFailed = true;
			net.qrxclient.qrx.QrxClient.LOGGER.error("Shader packs: the pack's shadow pass failed - no pack shadows this session", t);
		} finally {
			net.qrxclient.qrx.client.modules.rendering.QrxShadowMap.rendering = false;
			net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = false;
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
			if (cameraFlags != null) {
				System.arraycopy(cameraFlags, 0, ((net.qrxclient.qrx.client.modules.rendering.QrxShouldDrawAccess) renderer).qrx$shouldDraw(), 0,
						cameraFlags.length);
			}
			hook.shadowEnd(ok);
		}
	}
}
*///?} else if >=26.2 {
/*@Mixin(value = SodiumWorldRenderer.class, remap = false)
public abstract class QrxShadowSodiumMixin {

	@Shadow
	private RenderSectionManager renderSectionManager;
	@Shadow
	private UniformBufferManager uniformBufferManager;
	@Shadow
	private boolean useTranslucencySorting;

	@Unique
	private static boolean qrx$failed;

	@Inject(method = "renderLayer", at = @At("HEAD"), require = 0)
	private void qrx$shadowPass(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z,
			FogParameters fog, GpuSampler sampler, CallbackInfo ci) {
		if (pass == DefaultTerrainRenderPasses.SOLID) {
			qrx$packShadowPass(x, y, z, fog, sampler);
		}
		if (pass != DefaultTerrainRenderPasses.SOLID || QrxShadowMap.rendering || qrx$failed
				|| !QrxShadersModule.shadowMapActive() || !QrxShadowMap.valid || !QrxShadowMap.renderThisFrame || renderSectionManager == null) {
			return;
		}
		QrxShadowMap.rendering = true;
		try {
			var target = QrxShadowMap.target();
			RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(),
					new Vector4f(0f, 0f, 0f, 0f), target.getDepthTexture(), 0.0); // reversed Z: 0 = far
			var shadow = new ChunkRenderMatrices(QrxShadowMap.PROJECTION, QrxShadowMap.VIEW);
			var uniforms = (QrxSodiumUniformsAccessor) uniformBufferManager;
			uniforms.qrx$setUpdatedThisFrame(false);
			uniformBufferManager.update(shadow, fog);
			var renderer = renderSectionManager.getChunkRenderer();
			var camera = new CameraTransform(x, y, z);
			// Its own sections: everything around the player, not just what the camera sees.
			QrxShadowLists.INSTANCE.rebuild(renderSectionManager.regions, x, y, z, QrxShadowMap.RADIUS + 8f);
			for (TerrainRenderPass layer : new TerrainRenderPass[] {DefaultTerrainRenderPasses.SOLID, DefaultTerrainRenderPasses.CUTOUT}) {
				renderer.render(shadow, QrxShadowLists.INSTANCE, layer, camera, fog, useTranslucencySorting, sampler,
						uniformBufferManager.getUniformBuffer(), uniformBufferManager.getSectionTimeInfo());
			}
		} catch (Throwable t) {
			qrx$failed = true;
			QrxClient.LOGGER.error("QRX_ Shaders: shadow pass failed - shadow map off for this session", t);
		} finally {
			QrxShadowMap.rendering = false;
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
		}
	}

	@Unique
	private static boolean qrx$packShadowFailed;

	// A running shader pack's shadow program: the same meshes once more, with the pack's shadow matrices and pipeline,
	// into the pack's own shadow map (ShaderPackTerrain.Hook does the pack side).
	@Unique
	private void qrx$packShadowPass(double x, double y, double z, FogParameters fog, GpuSampler sampler) {
		var hook = net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.hook;
		if (hook == null || qrx$packShadowFailed || QrxShadowMap.rendering || renderSectionManager == null || !hook.shadowWanted()) {
			return;
		}
		boolean ok = false;
		net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = true;
		QrxShadowMap.rendering = true;
		try {
			org.joml.Matrix4f projection = new org.joml.Matrix4f();
			org.joml.Matrix4f view = new org.joml.Matrix4f();
			hook.shadowBegin(RenderSystem.getDevice().createCommandEncoder(), projection, view);
			var shadow = new ChunkRenderMatrices(projection, view);
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
			uniformBufferManager.update(shadow, fog);
			var renderer = renderSectionManager.getChunkRenderer();
			var camera = new CameraTransform(x, y, z);
			QrxShadowLists.INSTANCE.rebuild(renderSectionManager.regions, x, y, z, hook.shadowRadius() + 8f);
			for (TerrainRenderPass layer : new TerrainRenderPass[] {DefaultTerrainRenderPasses.SOLID, DefaultTerrainRenderPasses.CUTOUT}) {
				renderer.render(shadow, QrxShadowLists.INSTANCE, layer, camera, fog, useTranslucencySorting, sampler,
						uniformBufferManager.getUniformBuffer(), uniformBufferManager.getSectionTimeInfo());
			}
			ok = true;
		} catch (Throwable t) {
			qrx$packShadowFailed = true;
			QrxClient.LOGGER.error("Shader packs: the pack's shadow pass failed - no pack shadows this session", t);
		} finally {
			QrxShadowMap.rendering = false;
			net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = false;
			((QrxSodiumUniformsAccessor) uniformBufferManager).qrx$setUpdatedThisFrame(false);
			hook.shadowEnd(ok);
		}
	}
}
*///?} else if >=26.1 {
/*@Mixin(value = net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager.class, remap = false)
public abstract class QrxShadowSodiumMixin {

	@org.spongepowered.asm.mixin.Shadow(remap = false)
	@org.spongepowered.asm.mixin.Final
	private net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager regions;
	@org.spongepowered.asm.mixin.Shadow(remap = false)
	@org.spongepowered.asm.mixin.Final
	private net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderer chunkRenderer;

	@org.spongepowered.asm.mixin.Unique
	private static boolean qrx$packShadowFailed;

	// 26.1 (Sodium 0.8 on QRX_'s Vulkan): before the solid layer, the pack's shadow program - Sodium's meshes once more with
	// the pack's shadow matrices; QRX_'s Vulkan terrain (SodiumTerrain.shadowPass) draws them into the pack's shadow map.
	@org.spongepowered.asm.mixin.injection.Inject(method = "renderLayer", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
	private void qrx$packShadowPass(net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices matrices,
			net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass pass, double x, double y, double z,
			net.caffeinemc.mods.sodium.client.util.FogParameters fog, com.mojang.blaze3d.textures.GpuSampler sampler,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		var hook = net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.hook;
		if (pass != net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID || hook == null || qrx$packShadowFailed
				|| net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering || regions == null || chunkRenderer == null
				|| !hook.shadowWanted()) {
			return;
		}
		boolean ok = false;
		net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = true;
		try {
			org.joml.Matrix4f projection = new org.joml.Matrix4f();
			org.joml.Matrix4f view = new org.joml.Matrix4f();
			hook.shadowBegin(null, projection, view);
			var shadow = new net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices(projection, view);
			net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE.rebuild(regions, x, y, z, hook.shadowRadius() + 8f);
			var camera = new net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform(x, y, z);
			var commands = net.caffeinemc.mods.sodium.client.gl.device.RenderDevice.INSTANCE.createCommandList();
			try {
				for (var layer : new net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass[] {
						net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID,
						net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.CUTOUT}) {
					chunkRenderer.render(shadow, commands, net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE, layer, camera, fog,
							false, sampler);
				}
			} finally {
				commands.flush();
			}
			ok = true;
		} catch (Throwable t) {
			qrx$packShadowFailed = true;
			net.qrxclient.qrx.QrxClient.LOGGER.error("Shader packs: the pack's shadow pass failed - no pack shadows this session", t);
		} finally {
			net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = false;
			hook.shadowEnd(ok);
		}
	}
}
*///?} else if >=1.21.11 {
@Mixin(value = net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager.class, remap = false)
public abstract class QrxShadowSodiumMixin {

	@org.spongepowered.asm.mixin.Shadow(remap = false)
	@org.spongepowered.asm.mixin.Final
	private net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager regions;
	@org.spongepowered.asm.mixin.Shadow(remap = false)
	@org.spongepowered.asm.mixin.Final
	private net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderer chunkRenderer;

	@org.spongepowered.asm.mixin.Unique
	private static boolean qrx$packShadowFailed;

	// 26.1 (Sodium 0.8 on QRX_'s Vulkan): before the solid layer, the pack's shadow program - Sodium's meshes once more with
	// the pack's shadow matrices; QRX_'s Vulkan terrain (SodiumTerrain.shadowPass) draws them into the pack's shadow map.
	@org.spongepowered.asm.mixin.injection.Inject(method = "renderLayer", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
	private void qrx$packShadowPass(net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices matrices,
			net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass pass, double x, double y, double z,
			net.caffeinemc.mods.sodium.client.util.FogParameters fog, net.minecraft.client.gl.GpuSampler sampler,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		var hook = net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.hook;
		if (pass != net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID || hook == null || qrx$packShadowFailed
				|| net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering || regions == null || chunkRenderer == null
				|| !hook.shadowWanted()) {
			return;
		}
		boolean ok = false;
		net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = true;
		try {
			org.joml.Matrix4f projection = new org.joml.Matrix4f();
			org.joml.Matrix4f view = new org.joml.Matrix4f();
			hook.shadowBegin(null, projection, view);
			var shadow = new net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices(projection, view);
			net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE.rebuild(regions, x, y, z, hook.shadowRadius() + 8f);
			var camera = new net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform(x, y, z);
			var commands = net.caffeinemc.mods.sodium.client.gl.device.RenderDevice.INSTANCE.createCommandList();
			try {
				for (var layer : new net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass[] {
						net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID,
						net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.CUTOUT}) {
					chunkRenderer.render(shadow, commands, net.qrxclient.qrx.client.modules.rendering.QrxShadowLists.INSTANCE, layer, camera, fog,
							false, sampler);
				}
			} finally {
				commands.flush();
			}
			ok = true;
		} catch (Throwable t) {
			qrx$packShadowFailed = true;
			net.qrxclient.qrx.QrxClient.LOGGER.error("Shader packs: the pack's shadow pass failed - no pack shadows this session", t);
		} finally {
			net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.shadowRendering = false;
			hook.shadowEnd(ok);
		}
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxShadowSodiumMixin {
	// QRX_ Shaders' shadow pass: 26.2 with Sodium only (QrxMixinPlugin skips it elsewhere).
}
*///?}

package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
//? if >=26.1 {
/*import net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}
//? if >=1.21.11 && <26.1 {
import net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.fluid.FluidState;
import net.qrxclient.qrx.client.modules.rendering.QrxShadersModule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/**
 * QRX_ Shaders: marks fluid vertices for the chunk shader (colour alpha, like the plant codes):
 * 250 = still water, 249 = lava, 239..224 = flowing water in one of 16 directions - so water and
 * lava get their own procedural look, and flowing water streams the way Minecraft says it flows.
 */
@Pseudo
//? if >=26.1 {
/*@Mixin(value = DefaultFluidRenderer.class, remap = false)
public abstract class QrxFluidSodiumMixin {

	@Shadow
	@Final
	private ChunkVertexEncoder.Vertex[] vertices;

	@Unique
	private int qrx$code;
	@Unique
	private boolean qrx$water;

	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void qrx$fluidType(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) FluidState fluidState) {
		qrx$water = fluidState.is(FluidTags.WATER);
		qrx$code = !QrxShadersModule.active() && !net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.encodeFaces ? 0 : qrx$water ? 5 : fluidState.is(FluidTags.LAVA) && QrxShadersModule.shaderLava() ? 6 : 0;
	}

	// The flow Sodium samples for the top face: flowing water gets its direction (16 steps) in the code.
	// method as an array: Stonecutter's PlayerListHud rule rewrites the plain form `method = "render", at = @At(value = "INVOKE",`
	// into extractRenderState (the wrap then never applied - VerifyError under -Dmixin.debug.countInjections)
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = {"render"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/material/FluidState;getFlow(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;"),
			require = 0)
	private net.minecraft.world.phys.Vec3 qrx$flow(FluidState state, net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<net.minecraft.world.phys.Vec3> original) {
		net.minecraft.world.phys.Vec3 flow = original.call(state, level, pos);
		if (qrx$water && qrx$code != 0 && (flow.x != 0.0 || flow.z != 0.0)) {
			int dir = Math.floorMod(Math.round((float) (Math.atan2(flow.z, flow.x) / (Math.PI * 2.0) * 16.0)), 16);
			qrx$code = 16 + dir;
		}
		return flow;
	}


	@Inject(method = "writeQuad", at = @At(value = "INVOKE",
			target = "Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;getSprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"),
			require = 0)
	private void qrx$markFluid(CallbackInfo ci) {
		if (qrx$code == 0) {
			return;
		}
		for (ChunkVertexEncoder.Vertex v : vertices) {
			v.color = (v.color & 0x00FFFFFF) | ((255 - qrx$code) << 24);
		}
	}
}
*///?} else if >=1.21.11 {
@Mixin(value = DefaultFluidRenderer.class, remap = false)
public abstract class QrxFluidSodiumMixin {

	@Shadow
	@Final
	private ChunkVertexEncoder.Vertex[] vertices;

	@Unique
	private int qrx$code;
	@Unique
	private boolean qrx$water;

	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void qrx$fluidType(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) FluidState fluidState) {
		qrx$water = fluidState.isIn(FluidTags.WATER);
		qrx$code = !QrxShadersModule.active() && !net.qrxclient.qrx.client.modules.rendering.ShaderPackTerrain.encodeFaces ? 0 : qrx$water ? 5 : fluidState.isIn(FluidTags.LAVA) && QrxShadersModule.shaderLava() ? 6 : 0;
	}



	@Inject(method = "writeQuad", at = @At(value = "INVOKE",
			target = "Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;getSprite()Lnet/minecraft/class_1058;"),
			require = 0)
	private void qrx$markFluid(CallbackInfo ci) {
		if (qrx$code == 0) {
			return;
		}
		for (ChunkVertexEncoder.Vertex v : vertices) {
			v.color = (v.color & 0x00FFFFFF) | ((255 - qrx$code) << 24);
		}
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class QrxFluidSodiumMixin {
	// QRX_ Shaders' fluid marks: 26.2 with Sodium only (QrxMixinPlugin skips it elsewhere).
}
*///?}

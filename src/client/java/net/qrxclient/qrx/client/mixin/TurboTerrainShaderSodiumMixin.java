package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.qrxclient.qrx.client.modules.performance.TerrainSampling;
import org.spongepowered.asm.mixin.injection.At;
//?}

/**
 * Sodium builds that read their shaders with their own loader (1.21.11, 26.1): the same {@link TerrainSampling} edit as
 * {@link TurboTerrainShaderMixin}. Only with Sodium (QrxMixinPlugin).
 */
//? if >=1.21.11 {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", remap = false)
public abstract class TurboTerrainShaderSodiumMixin {

	@ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"), require = 0)
	private static String qrx$terrainSampling(String source) {
		return TerrainSampling.patch(source);
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class TurboTerrainShaderSodiumMixin {
	// no RGSS texture filtering before 1.21.11
}
*///?}

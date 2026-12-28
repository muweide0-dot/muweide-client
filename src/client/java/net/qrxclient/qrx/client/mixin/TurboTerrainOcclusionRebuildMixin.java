package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 {
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.qrxclient.qrx.client.modules.performance.TerrainOcclusion;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}

/** Tells {@code TerrainOcclusion} about new section meshes. Only with Sodium (QrxMixinPlugin). */
//? if >=1.21.11 {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class TurboTerrainOcclusionRebuildMixin {

	@Inject(method = "updateSectionInfo", at = @At("HEAD"), require = 0)
	private void qrx$terrainChanged(RenderSection section, net.caffeinemc.mods.sodium.client.render.chunk.data.BuiltSectionInfo info,
			CallbackInfoReturnable<?> cir) {
		if (TerrainOcclusion.ON) {
			TerrainOcclusion.sectionChanged(section.getCenterX(), section.getCenterY(), section.getCenterZ());
		}
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class TurboTerrainOcclusionRebuildMixin {
	// no hidden-section culling on this version
}
*///?}

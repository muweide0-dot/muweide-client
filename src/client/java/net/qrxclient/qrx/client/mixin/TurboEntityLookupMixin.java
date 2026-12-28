package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * QRX_ Turbo (26.2+): tells StaticDisplays when an entity joined or left a level's lookup, so the list of entities the extraction
 * loop visits (frozen displays left out) is rebuilt. Any thread (the integrated server has lookups too): one atomic counter.
 */
//? if >=26.2 {
/*@Mixin(net.minecraft.world.level.entity.EntityLookup.class)
public abstract class TurboEntityLookupMixin {

	@Inject(method = "add", at = @At("HEAD"), require = 0)
	private void qrx$added(net.minecraft.world.level.entity.EntityAccess entity, CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.StaticDisplays.entitySetChanged();
	}

	@Inject(method = "remove", at = @At("HEAD"), require = 0)
	private void qrx$removed(net.minecraft.world.level.entity.EntityAccess entity, CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.StaticDisplays.entitySetChanged();
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboEntityLookupMixin {
}
//?}

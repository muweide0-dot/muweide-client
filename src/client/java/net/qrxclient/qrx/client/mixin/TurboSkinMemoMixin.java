package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * QRX_ Turbo (26.1+): lookup half of the per-player skin memo ({@link net.qrxclient.qrx.client.util.PlayerSkinMemo}).
 * Priority 500: runs before every other mod's getSkin hook, and a hit skips them all. The store half is
 * {@link TurboSkinMemoStoreMixin} (priority 5000: sees the answer after all of them).
 */
//? if >=26.1 {
/*@Mixin(value = net.minecraft.client.player.AbstractClientPlayer.class, priority = 500)
public abstract class TurboSkinMemoMixin implements net.qrxclient.qrx.client.util.PlayerSkinMemo {

	@Unique
	private volatile net.qrxclient.qrx.client.util.PlayerSkinMemo.Kept qrx$kept;

	@Override
	public net.qrxclient.qrx.client.util.PlayerSkinMemo.Kept qrx$skinKept() {
		return qrx$kept;
	}

	@Override
	public void qrx$skinKept(net.qrxclient.qrx.client.util.PlayerSkinMemo.Kept kept) {
		qrx$kept = kept;
	}

	@Inject(method = "getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$skinHead(CallbackInfoReturnable<net.minecraft.world.entity.player.PlayerSkin> cir) {
		if (!ON || !net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo) {
			return;
		}
		net.qrxclient.qrx.client.util.PlayerSkinMemo.Kept kept = qrx$kept;
		if (kept != null && System.nanoTime() - kept.until() < 0
				&& kept.skin() instanceof net.minecraft.world.entity.player.PlayerSkin skin) {
			cir.setReturnValue(skin);
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboSkinMemoMixin {
	// 26.1+ only
}
//?}

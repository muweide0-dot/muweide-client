package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** QRX_ Turbo entity replay: every handled packet makes the kept entity states stale ({@code EntityReplay}). */
//? if >=26.2 && <26.3 {
/*@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
public abstract class EntityReplayPacketMixin {

	@org.spongepowered.asm.mixin.injection.Inject(method = "handle", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
	private void qrx$packet(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		net.qrxclient.qrx.client.modules.performance.EntityReplay.bump();
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class EntityReplayPacketMixin {
}
//?}

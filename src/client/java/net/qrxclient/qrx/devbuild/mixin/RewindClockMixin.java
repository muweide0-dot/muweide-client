package net.qrxclient.qrx.devbuild.mixin;

import org.spongepowered.asm.mixin.Mixin;

// QRX_ Rewind exact export: the game clock moves exactly one video frame per captured frame (RewindExport.clock).
//? if >=1.21.11 && <26.1 {
import org.spongepowered.asm.mixin.Mixin;

// QRX_ Rewind exact export: the game clock moves exactly one video frame per captured frame (RewindExport.clock).
@Mixin(net.minecraft.client.MinecraftClient.class)
public abstract class RewindClockMixin {

	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "render", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/render/RenderTickCounter$Dynamic;beginRenderTick(JZ)I"), index = 0)
	private long qrx$rewindExportClock(long realMs) {
		return net.qrxclient.qrx.devbuild.rewind.RewindExport.clock(realMs);
	}
}
//?} else if <1.21.11 {
/*@Mixin(net.minecraft.client.MinecraftClient.class)
public abstract class RewindClockMixin {
}
*///?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public abstract class RewindClockMixin {

	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "runTick", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
			target = "Lnet/minecraft/client/DeltaTracker$Timer;advanceGameTime(J)I"))
	private long qrx$rewindExportClock(long realMs) {
		return net.qrxclient.qrx.devbuild.rewind.RewindExport.clock(realMs);
	}
}
*///?}

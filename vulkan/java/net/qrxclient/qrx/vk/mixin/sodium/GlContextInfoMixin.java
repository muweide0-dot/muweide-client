package net.qrxclient.qrx.vk.mixin.sodium;

import net.caffeinemc.mods.sodium.client.compatibility.environment.GlContextInfo;
import net.qrxclient.qrx.vk.VkBoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GlContextInfo.class, remap = false)
public class GlContextInfoMixin {

	@Inject(method = "create", at = @At("HEAD"), cancellable = true)
	private static void qrx$describeVulkan(CallbackInfoReturnable<GlContextInfo> cir) {
		var device = VkBoot.device();
		if (device != null) {
			cir.setReturnValue(new GlContextInfo(device.getVendor(), device.getRenderer(), "Vulkan " + device.getVersion()));
		}
	}
}

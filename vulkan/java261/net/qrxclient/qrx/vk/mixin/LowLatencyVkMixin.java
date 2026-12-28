package net.qrxclient.qrx.vk.mixin;

import net.qrxclient.qrx.client.modules.performance.LowLatencyModule;
import net.qrxclient.qrx.vk.VkBoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** "Reduce Render Queue" waits on the Vulkan renderer's own work. */
@Mixin(value = LowLatencyModule.class, remap = false)
public class LowLatencyVkMixin {

	@Inject(method = "waitForGpu", at = @At("HEAD"), cancellable = true)
	private static void qrx$waitForVulkan(CallbackInfoReturnable<Boolean> cir) {
		if (VkBoot.device() != null) {
			VkBoot.device().waitForGpu();
			cir.setReturnValue(true);
		}
	}
}

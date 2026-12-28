package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 && <26.3 {
/*import com.mojang.blaze3d.vulkan.VulkanCommandEncoder;
import net.qrxclient.qrx.client.devtools.RenderProfiler;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * Dev-only probe (-Dqrx.renderProfile=true): counts vanilla's full ALL_COMMANDS -> ALL_COMMANDS
 * memory barriers per frame (one before every render pass, clear, upload and copy), and with
 * -Dqrx.experimentNoBarrier=true skips them - unsafe, only to measure what they cost the GPU.
 */
//? if >=26.2 && <26.3 {
/*@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanBarrierProbeMixin {

	private static final boolean PROFILE_OPS = Boolean.getBoolean("qrx.profileOps");
	private static final boolean QRX_SKIP = Boolean.getBoolean("qrx.experimentNoBarrier");

	@Inject(method = "memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V", at = @At("HEAD"), cancellable = true)
	private void qrx$probe(MemoryStack stack, CallbackInfo ci) {
		if (RenderProfiler.ENABLED) {
			RenderProfiler.barriers++;
			if (PROFILE_OPS) RenderProfiler.barrierFrom(StackWalker.getInstance().walk(f -> f.skip(1)
					.filter(fr -> !fr.getMethodName().contains("memoryBarrier") && !fr.getMethodName().contains("qrx$"))
					.findFirst().map(fr -> fr.getMethodName()).orElse("?")));
			if (QRX_SKIP) {
				ci.cancel();
			}
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class VulkanBarrierProbeMixin {
	// 26.2 dev probe only (QrxMixinPlugin skips it elsewhere).
}
//?}

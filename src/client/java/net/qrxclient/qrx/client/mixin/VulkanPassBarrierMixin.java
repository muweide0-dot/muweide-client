package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 && <26.3 {
/*import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.vulkan.VulkanCommandEncoder;
import net.qrxclient.qrx.client.modules.performance.PassBarriers;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRDynamicRendering;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * Cheaper render pass boundaries (Vulkan, 26.2). Vanilla ends EVERY render pass with a full
 * ALL_COMMANDS -> ALL_COMMANDS memory barrier, which drains the GPU completely ~14 times a frame -
 * dropping them all (unsafely, as an experiment) was worth +22% FPS. Two things replace them:
 * <ul>
 * <li><b>Pass merging.</b> Most of a frame is consecutive passes drawing into the main render
 * target. When the next pass draws into exactly the same attachments and area without clearing,
 * and nothing else was recorded in between, the dynamic-rendering instance simply stays open: the
 * GPU keeps the draws in order on its own (rasterization order), so no end, no barrier, no begin.
 * Anything else that records into the command buffer (an upload, a clear, a copy, the end of the
 * command buffer for submit or the screen blit) first closes the open instance properly.</li>
 * <li><b>Precise barriers</b> where an instance does end ({@link PassBarriers}): after main-target
 * passes the barrier the following work actually needs; after clears, uploads and copies a barrier
 * sourced from that transfer only. Passes into anything else keep vanilla's full barrier.</li>
 * </ul>
 * A pass that sampled the attachments it draws into would be a feedback loop in vanilla already,
 * so merging adds no new hazard. {@code -Dqrx.fullPassBarriers=true} turns both off.
 */
//? if >=26.2 && <26.3 {
/*@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanPassBarrierMixin {

	@Unique
	private boolean qrx$mainTargetPass;
	// An ended main-target pass whose dynamic rendering is still open, and what it was drawing into.
	@Unique
	private boolean qrx$open;
	@Unique
	private PassBarriers.OpenKey qrx$openKey;
	@Unique
	private PassBarriers.OpenKey qrx$keyStore;
	@Unique
	private boolean qrx$mergeNext;
	// Inside createRenderPass / submitRenderPass, whose own commandBuffer() calls must not close it.
	@Unique
	private boolean qrx$inPassOp;

	@Shadow
	private VkCommandBuffer currentCommandBuffer;

	@Shadow
	@org.spongepowered.asm.mixin.Final
	private com.mojang.blaze3d.vulkan.VulkanDevice device;

	@Shadow
	private void memoryBarrier(MemoryStack stack) {
		throw new AssertionError();
	}

	@Shadow
	private VkCommandBuffer commandBuffer() {
		throw new AssertionError();
	}

	@Unique
	private void qrx$closeOpen() {
		if (!qrx$open) {
			return;
		}
		qrx$open = false;
		qrx$openKey = null;
		try (MemoryStack stack = MemoryStack.stackPush()) {
			KHRDynamicRendering.vkCmdEndRenderingKHR(currentCommandBuffer);
			PassBarriers.afterMainTargetPass(currentCommandBuffer, stack);
		}
	}

	@Inject(method = "createRenderPass(Lcom/mojang/blaze3d/systems/RenderPassDescriptor;)Lcom/mojang/blaze3d/systems/RenderPassBackend;", at = @At("HEAD"))
	private void qrx$beginPass(RenderPassDescriptor descriptor, CallbackInfoReturnable<?> cir) {
		qrx$mainTargetPass = PassBarriers.onlyMainTarget(descriptor);
		qrx$mergeNext = false;
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.op("pass:" + descriptor.label().get() + (qrx$mainTargetPass ? "[main]" : "[other]")
					+ (qrx$open ? (PassBarriers.canContinue(descriptor, qrx$openKey) ? "+merge" : "+close") : ""));
		}
		if (net.qrxclient.qrx.client.devtools.GpuPassTimer.ENABLED) {
			net.qrxclient.qrx.client.devtools.GpuPassTimer.mark(device.vkDevice(), currentCommandBuffer, "pass:" + descriptor.label().get());
		}
		if (qrx$open) {
			if (qrx$mainTargetPass && PassBarriers.canContinue(descriptor, qrx$openKey)) {
				qrx$mergeNext = true;
				qrx$open = false;
			} else {
				qrx$closeOpen();
			}
		}
		qrx$inPassOp = true;
	}

	@Inject(method = "createRenderPass(Lcom/mojang/blaze3d/systems/RenderPassDescriptor;)Lcom/mojang/blaze3d/systems/RenderPassBackend;", at = @At("RETURN"))
	private void qrx$beginPassDone(RenderPassDescriptor descriptor, CallbackInfoReturnable<?> cir) {
		qrx$inPassOp = false;
		if (qrx$mainTargetPass) {
			if (qrx$keyStore == null) {
				qrx$keyStore = new PassBarriers.OpenKey();
			}
			qrx$openKey = PassBarriers.key(descriptor, qrx$keyStore);
		}
	}

	@WrapOperation(method = "createRenderPass(Lcom/mojang/blaze3d/systems/RenderPassDescriptor;)Lcom/mojang/blaze3d/systems/RenderPassBackend;", at = @At(value = "INVOKE",
			target = "Lorg/lwjgl/vulkan/KHRDynamicRendering;vkCmdBeginRenderingKHR(Lorg/lwjgl/vulkan/VkCommandBuffer;Lorg/lwjgl/vulkan/VkRenderingInfo;)V"))
	private void qrx$maybeContinue(VkCommandBuffer commandBuffer, VkRenderingInfo info, Operation<Void> original) {
		if (qrx$mergeNext) {
			qrx$mergeNext = false;
			PassBarriers.countMerged();
			return; // still inside the previous pass's rendering instance
		}
		original.call(commandBuffer, info);
	}

	@Inject(method = "submitRenderPass", at = @At("HEAD"))
	private void qrx$endPass(CallbackInfo ci) {
		qrx$inPassOp = true;
	}

	@Inject(method = "submitRenderPass", at = @At("RETURN"))
	private void qrx$endPassDone(CallbackInfo ci) {
		qrx$inPassOp = false;
	}

	@WrapOperation(method = "submitRenderPass", at = @At(value = "INVOKE",
			target = "Lorg/lwjgl/vulkan/KHRDynamicRendering;vkCmdEndRenderingKHR(Lorg/lwjgl/vulkan/VkCommandBuffer;)V"))
	private void qrx$maybeKeepOpen(VkCommandBuffer commandBuffer, Operation<Void> original) {
		if (qrx$mainTargetPass && PassBarriers.enabled() && qrx$openKey != null) {
			qrx$open = true; // closed (end + barrier) by whatever records next, unless it's a mergeable pass
			return;
		}
		original.call(commandBuffer);
	}

	@WrapOperation(method = "submitRenderPass", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
	private void qrx$preciseBarrier(VulkanCommandEncoder self, MemoryStack stack, Operation<Void> original) {
		if (qrx$open) {
			return; // deferred to qrx$closeOpen
		}
		if (qrx$mainTargetPass && PassBarriers.enabled()) {
			PassBarriers.afterMainTargetPass(commandBuffer(), stack);
		} else {
			original.call(self, stack);
		}
	}

	@Inject(method = "commandBuffer", at = @At("HEAD"))
	private void qrx$closeBeforeOtherWork(CallbackInfoReturnable<VkCommandBuffer> cir) {
		if (qrx$open && !qrx$inPassOp) {
			qrx$closeOpen();
		}
	}

	@Inject(method = "endCommandBuffer", at = @At("HEAD"))
	private void qrx$closeBeforeEnd(CallbackInfo ci) {
		qrx$closeOpen();
		if (net.qrxclient.qrx.client.devtools.GpuPassTimer.ENABLED) {
			net.qrxclient.qrx.client.devtools.GpuPassTimer.endCommandBuffer(device.vkDevice(), currentCommandBuffer);
		}
	}

	private static final boolean PROFILE_OPS = Boolean.getBoolean("qrx.profileOps");

	@WrapOperation(method = {"clearColorTexture", "clearColorAndDepthTextures", "clearDepthTexture", "writeToBuffer", "copyToBuffer",
			"writeToTexture", "copyBufferToTexture", "copyTextureToBuffer", "copyTextureToTexture"}, at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"), require = 0)
	private void qrx$transferBarrier(VulkanCommandEncoder self, MemoryStack stack, Operation<Void> original) {
		// Stack-walk labels cost ~6% of the render thread, which skewed every profile run: only with -Dqrx.profileOps.
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED && PROFILE_OPS) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.op("xfer:" + StackWalker.getInstance().walk(f -> f.skip(1).findFirst().map(StackWalker.StackFrame::getMethodName).orElse("?"))
					+ "<-" + StackWalker.getInstance().walk(f -> f.skip(2).filter(fr -> !fr.getClassName().contains("VulkanCommandEncoder") && !fr.getClassName().contains("CommandEncoder"))
					.findFirst().map(fr -> fr.getClassName().substring(fr.getClassName().lastIndexOf('.') + 1) + "." + fr.getMethodName()).orElse("?")));
		}
		if (net.qrxclient.qrx.client.devtools.GpuPassTimer.ENABLED) {
			net.qrxclient.qrx.client.devtools.GpuPassTimer.mark(device.vkDevice(), currentCommandBuffer, "xfer:"
					+ StackWalker.getInstance().walk(f -> f.skip(1).filter(fr -> !fr.getClassName().contains("CommandEncoder"))
							.findFirst().map(fr -> fr.getClassName().substring(fr.getClassName().lastIndexOf('.') + 1) + "." + fr.getMethodName()).orElse("?")));
		}
		if (PassBarriers.enabled()) {
			PassBarriers.afterTransfer(commandBuffer(), stack);
		} else {
			original.call(self, stack);
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class VulkanPassBarrierMixin {
	// 26.2 only for now (QrxMixinPlugin skips it elsewhere).
}
//?}

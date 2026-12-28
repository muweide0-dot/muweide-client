package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** Shader packs (dev builds, 26.2): the command buffer the game records into, for compute dispatches and 3D uploads. */
//? if >=26.2 && <26.3 {
/*@Mixin(com.mojang.blaze3d.vulkan.VulkanCommandEncoder.class)
public interface QrxShadersVkEncoderAccessor {

	@org.spongepowered.asm.mixin.gen.Invoker("commandBuffer")
	org.lwjgl.vulkan.VkCommandBuffer qrx$commandBuffer();
}
*///?} else {
@Mixin(targets = "net.minecraft.client.Minecraft")
public interface QrxShadersVkEncoderAccessor {
	// Shader pack compute: 26.2 only.
}
//?}

package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.2 && <26.3 {
/*import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vulkan.VulkanBindGroupLayout;
import com.mojang.blaze3d.vulkan.VulkanGpuBuffer;
import com.mojang.blaze3d.vulkan.VulkanRenderPass;
import com.mojang.blaze3d.vulkan.VulkanRenderPipeline;
import net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRPushDescriptor;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkWriteDescriptorSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.List;
*///?}
//? if >=26.3 {
/*import net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * Removes redundant per-draw work from 26.2's Vulkan render pass (Sodium doesn't run on Vulkan, so
 * nothing else touches this path).
 *
 * Vanilla re-pushes the pipeline's WHOLE descriptor set - every uniform buffer and sampler, each
 * found by a string HashMap lookup and written into freshly allocated native structs - whenever
 * any single uniform changes. Terrain changes exactly one ("ChunkSection") before every section
 * draw, so a frame pays that full rebuild ~1000+ times. Push descriptors can be updated
 * incrementally (they stay valid until the pipeline layout changes), so while the pipeline is
 * unchanged this pushes only the uniform buffers that actually changed. Pipeline or texture
 * changes still take vanilla's full push. Setting a uniform to the slice it already holds no
 * longer dirties anything, and vertex/index buffer binds identical to the current binding are
 * skipped (bindings survive pipeline switches in Vulkan).
 */
//? if >=26.2 && <26.3 {
/*@Mixin(VulkanRenderPass.class)
public abstract class VulkanDrawStateMixin {

	@Unique
	private static final int QRX_MAX_TRACKED = 8;
	@Unique
	private static final int QRX_VERTEX_SLOTS = 4;

	@Shadow
	@Final
	private VkCommandBuffer commandBuffer;
	@Shadow
	protected @Nullable VulkanRenderPipeline pipeline;
	@Shadow
	private boolean anyDescriptorDirty;
	@Shadow
	@Final
	protected HashMap<String, GpuBufferSlice> uniforms;
	// What this pass last bound per sampler name (vanilla's map holds a protected record type).
	@Unique
	private final String[] qrx$texNames = new String[6];
	@Unique
	private final Object[] qrx$texViews = new Object[6];
	@Unique
	private final Object[] qrx$texSamplers = new Object[6];
	@Unique
	private int qrx$texNext;

	@Unique
	private boolean qrx$needsFullPush = true;
	@Unique
	private @Nullable VulkanRenderPipeline qrx$pushedPipeline;
	@Unique
	private final String[] qrx$changed = new String[QRX_MAX_TRACKED];
	@Unique
	private int qrx$changedCount;
	@Unique
	private final long[] qrx$vertexHandle = {-1L, -1L, -1L, -1L};
	@Unique
	private final long[] qrx$vertexOffset = new long[QRX_VERTEX_SLOTS];
	// The last few uniform slices set, by name identity - a cheap "is this the value it already
	// has" check without hashing the name into the uniforms map on every draw.
	@Unique
	private final String[] qrx$recentNames = new String[4];
	@Unique
	private final GpuBufferSlice[] qrx$recentValues = new GpuBufferSlice[4];
	@Unique
	private int qrx$recentNext;
	@Unique
	private long qrx$indexHandle = -1L;
	@Unique
	private @Nullable IndexType qrx$indexType;

	@Inject(method = "setPipeline", at = @At("HEAD"))
	private void qrx$pipelineChanged(com.mojang.blaze3d.pipeline.RenderPipeline renderPipeline, CallbackInfo ci) {
		qrx$needsFullPush = true;
	}

	@Inject(method = "bindTexture", at = @At("HEAD"), cancellable = true)
	private void qrx$textureChanged(String name, @Nullable GpuTextureView view, @Nullable GpuSampler sampler, CallbackInfo ci) {
		// Sodium binds the same block atlas + sampler again for every region and layer; vanilla still marks the whole
		// descriptor set dirty each time, so the partial push never got a chance (0% partial pushes with Sodium).
		// Re-binding exactly what is bound changes nothing - skip it, dirty flag included.
		int slot = -1;
		for (int i = 0; i < qrx$texNames.length; i++) {
			if (qrx$texNames[i] != null && (qrx$texNames[i] == name || qrx$texNames[i].equals(name))) {
				slot = i;
				break;
			}
		}
		if (PerformanceBoostModule.fastDrawPath && view != null && sampler != null && slot >= 0
				&& qrx$texViews[slot] == view && qrx$texSamplers[slot] == sampler) {
			ci.cancel();
			return;
		}
		if (slot < 0) {
			slot = qrx$texNext;
			qrx$texNext = (slot + 1) % qrx$texNames.length;
		}
		qrx$texNames[slot] = name;
		qrx$texViews[slot] = view;
		qrx$texSamplers[slot] = sampler;
		qrx$needsFullPush = true;
	}

	@Inject(method = "setUniform(Ljava/lang/String;Lcom/mojang/blaze3d/buffers/GpuBuffer;)V", at = @At("HEAD"))
	private void qrx$uniformBufferChanged(String name, GpuBuffer value, CallbackInfo ci) {
		qrx$forgetRecent(name);
		qrx$noteChanged(name);
	}

	@Inject(method = "setUniform(Ljava/lang/String;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", at = @At("HEAD"), cancellable = true)
	private void qrx$uniformSliceChanged(String name, GpuBufferSlice value, CallbackInfo ci) {
		if (!PerformanceBoostModule.fastDrawPath) {
			java.util.Arrays.fill(qrx$recentNames, null); // vanilla writes the map behind the cache's back now
			qrx$noteChanged(name);
			return;
		}
		for (int i = 0; i < qrx$recentNames.length; i++) {
			if (qrx$recentNames[i] == name) {
				GpuBufferSlice current = qrx$recentValues[i];
				if (current.buffer() == value.buffer() && current.offset() == value.offset() && current.length() == value.length()) {
					ci.cancel();
					return;
				}
				qrx$recentValues[i] = value;
				qrx$noteChanged(name);
				return;
			}
		}
		// Another String instance with the same name may be cached - it's about to be overwritten.
		qrx$forgetRecent(name);
		int slot = qrx$recentNext;
		qrx$recentNext = (slot + 1) & 3;
		qrx$recentNames[slot] = name;
		qrx$recentValues[slot] = value;
		qrx$noteChanged(name);
	}

	// The map's value for this name; the recent cache always matches the map while the fast path is on.
	@Unique
	private GpuBufferSlice qrx$currentUniform(String name) {
		for (int i = 0; i < qrx$recentNames.length; i++) {
			if (qrx$recentNames[i] == name) {
				return qrx$recentValues[i];
			}
		}
		return uniforms.get(name);
	}

	@Unique
	private void qrx$forgetRecent(String name) {
		for (int i = 0; i < qrx$recentNames.length; i++) {
			if (qrx$recentNames[i] != null && qrx$recentNames[i].equals(name)) {
				qrx$recentNames[i] = null;
			}
		}
	}

	@Unique
	private void qrx$noteChanged(String name) {
		if (qrx$needsFullPush) {
			return;
		}
		for (int i = 0; i < qrx$changedCount; i++) {
			if (qrx$changed[i] == name || qrx$changed[i].equals(name)) {
				return;
			}
		}
		if (qrx$changedCount == QRX_MAX_TRACKED) {
			qrx$needsFullPush = true;
			return;
		}
		qrx$changed[qrx$changedCount++] = name;
	}

	// The hook itself stays tiny (it's inlined into every draw, so its CallbackInfo never reaches the heap); the work is
	// in qrx$pushChanged. Before, the CallbackInfo escaped into the big handler: one object per draw call.
	@Inject(method = "pushDescriptors", at = @At("HEAD"), cancellable = true)
	private void qrx$pushChangedOnly(CallbackInfo ci) {
		if (anyDescriptorDirty && pipeline != null && qrx$pushChanged()) {
			ci.cancel();
		}
	}

	// True = only the changed bindings were pushed, vanilla's full push is skipped.
	@Unique
	private boolean qrx$pushChanged() {
		if (!PerformanceBoostModule.fastDrawPath || qrx$needsFullPush || pipeline != qrx$pushedPipeline
				|| PerformanceBoostModule.NO_PUSH_DESCRIPTORS || qrx$changedCount == 0 || VulkanRenderPass.VALIDATION || !qrx$pushPartial()) {
			// Vanilla's full push runs next; it re-establishes every binding for this pipeline.
			if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
				net.qrxclient.qrx.client.devtools.RenderProfiler.fullPushes++;
			}
			qrx$pushedPipeline = pipeline;
			qrx$needsFullPush = !PerformanceBoostModule.fastDrawPath;
			qrx$changedCount = 0;
			return false;
		}
		anyDescriptorDirty = false;
		qrx$changedCount = 0;
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.partialPushes++;
		}
		return true;
	}

	// Pushes just the changed uniform buffers. False (nothing pushed) when any of them isn't a plain uniform buffer.
	@Unique
	private boolean qrx$pushPartial() {
		List<VulkanBindGroupLayout.Entry> entries = pipeline.layout().entries();
		try (MemoryStack stack = MemoryStack.stackPush()) {
			VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(qrx$changedCount, stack);
			int count = 0;
			for (int c = 0; c < qrx$changedCount; c++) {
				String name = qrx$changed[c];
				int binding = -1;
				for (int i = 0; i < entries.size(); i++) {
					String entryName = entries.get(i).name();
					if (entryName == name || entryName.equals(name)) { // mostly the same interned constant: skip the char compare
						binding = i;
						break;
					}
				}
				if (binding < 0) {
					continue; // not used by this pipeline
				}
				if (entries.get(binding).type() != VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER) {
					return false;
				}
				GpuBufferSlice slice = qrx$currentUniform(name);
				if (slice == null) {
					return false; // let vanilla report the missing uniform
				}
				VkDescriptorBufferInfo.Buffer bufferInfo = VkDescriptorBufferInfo.calloc(1, stack);
				bufferInfo.buffer(((VulkanGpuBuffer) slice.buffer()).vkBuffer());
				bufferInfo.offset(slice.offset());
				bufferInfo.range(slice.length());
				VkWriteDescriptorSet write = writes.get(count++).sType$Default();
				write.dstBinding(binding);
				write.dstArrayElement(0);
				write.descriptorCount(1);
				write.descriptorType(6); // VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, as vanilla
				write.pBufferInfo(bufferInfo);
			}
			if (count > 0) {
				writes.limit(count);
				KHRPushDescriptor.vkCmdPushDescriptorSetKHR(commandBuffer, 0, pipeline.pipelineLayout(), 0, writes);
			}
			return true;
		}
	}

	@Inject(method = "setVertexBuffer", at = @At("HEAD"), cancellable = true)
	private void qrx$skipSameVertexBuffer(int slot, @Nullable GpuBufferSlice vertexBuffer, CallbackInfo ci) {
		if (slot < 0 || slot >= QRX_VERTEX_SLOTS) {
			return;
		}
		long handle = vertexBuffer != null ? ((VulkanGpuBuffer) vertexBuffer.buffer()).vkBuffer() : 0L;
		long offset = vertexBuffer != null ? vertexBuffer.offset() : 0L;
		if (PerformanceBoostModule.fastDrawPath && qrx$vertexHandle[slot] == handle && qrx$vertexOffset[slot] == offset) {
			if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
				net.qrxclient.qrx.client.devtools.RenderProfiler.skippedBinds++;
			}
			ci.cancel();
			return;
		}
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.binds++;
		}
		qrx$vertexHandle[slot] = handle;
		qrx$vertexOffset[slot] = offset;
	}

	@Inject(method = "setIndexBuffer", at = @At("HEAD"), cancellable = true)
	private void qrx$skipSameIndexBuffer(GpuBuffer indexBuffer, IndexType indexType, CallbackInfo ci) {
		long handle = ((VulkanGpuBuffer) indexBuffer).vkBuffer();
		if (PerformanceBoostModule.fastDrawPath && qrx$indexHandle == handle && qrx$indexType == indexType) {
			if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
				net.qrxclient.qrx.client.devtools.RenderProfiler.skippedBinds++;
			}
			ci.cancel();
			return;
		}
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.binds++;
		}
		qrx$indexHandle = handle;
		qrx$indexType = indexType;
	}
}
*///?} else if >=26.3 {
/*@Mixin(com.mojang.renderpearl.backend.vulkan.VulkanRenderPass.class)
public abstract class VulkanDrawStateMixin {

	// 26.3 port: uniforms are an index-based list now (no more name lookups), but a change to any
	// single uniform still re-pushes the whole descriptor set before the next draw. Same idea as the
	// 26.2 version: track which uniform slots changed and push only those uniform buffers.

	@Unique
	private static final int QRX_MAX_TRACKED = 8;
	@Unique
	private static final int QRX_VERTEX_SLOTS = 4;

	@Shadow
	@Final
	private org.lwjgl.vulkan.VkCommandBuffer commandBuffer;
	@Shadow
	protected com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline pipeline;
	@Shadow
	private boolean anyDescriptorDirty;
	@Shadow
	@Final
	protected it.unimi.dsi.fastutil.objects.ReferenceList<Object> uniforms;

	@Unique
	private boolean qrx$needsFullPush = true;
	@Unique
	private com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline qrx$pushedPipeline;
	@Unique
	private final int[] qrx$changed = new int[QRX_MAX_TRACKED];
	@Unique
	private int qrx$changedCount;
	@Unique
	private final long[] qrx$vertexHandle = {-1L, -1L, -1L, -1L};
	@Unique
	private final long[] qrx$vertexOffset = new long[QRX_VERTEX_SLOTS];
	@Unique
	private long qrx$indexHandle = -1L;
	@Unique
	private Object qrx$indexType;

	@Inject(method = "setPipeline", at = @At("HEAD"))
	private void qrx$pipelineChanged(com.mojang.renderpearl.backend.api.BackendRenderPipeline renderPipeline, CallbackInfo ci) {
		qrx$needsFullPush = true;
	}

	@Inject(method = "setUniform(ILjava/lang/Object;)V", at = @At("HEAD"), cancellable = true)
	private void qrx$uniformChanged(int index, Object value, CallbackInfo ci) {
		Object current = index >= 0 && index < uniforms.size() ? uniforms.get(index) : null;
		if (PerformanceBoostModule.fastDrawPath && current != null && qrx$same(current, value)) {
			ci.cancel();
			return;
		}
		if (!(value instanceof com.mojang.renderpearl.api.buffers.GpuBufferSlice)) {
			qrx$needsFullPush = true; // textures/samplers/texel buffers: let vanilla push everything
			return;
		}
		qrx$noteChanged(index);
	}

	@Unique
	private static boolean qrx$same(Object current, Object value) {
		if (current == value) {
			return true;
		}
		return current instanceof com.mojang.renderpearl.api.buffers.GpuBufferSlice a
				&& value instanceof com.mojang.renderpearl.api.buffers.GpuBufferSlice b
				&& a.buffer() == b.buffer() && a.offset() == b.offset() && a.length() == b.length();
	}

	@Unique
	private void qrx$noteChanged(int index) {
		if (qrx$needsFullPush) {
			return;
		}
		for (int i = 0; i < qrx$changedCount; i++) {
			if (qrx$changed[i] == index) {
				return;
			}
		}
		if (qrx$changedCount == QRX_MAX_TRACKED) {
			qrx$needsFullPush = true;
			return;
		}
		qrx$changed[qrx$changedCount++] = index;
	}

	// The hook itself stays tiny (it's inlined into every draw, so its CallbackInfo never reaches the heap); the work is
	// in qrx$pushChanged. Before, the CallbackInfo escaped into the big handler: one object per draw call.
	@Inject(method = "pushDescriptors", at = @At("HEAD"), cancellable = true)
	private void qrx$pushChangedOnly(CallbackInfo ci) {
		if (anyDescriptorDirty && pipeline != null && qrx$pushChanged()) {
			ci.cancel();
		}
	}

	// True = only the changed bindings were pushed, vanilla's full push is skipped.
	@Unique
	private boolean qrx$pushChanged() {
		if (!PerformanceBoostModule.fastDrawPath || PerformanceBoostModule.NO_PUSH_DESCRIPTORS || qrx$needsFullPush || pipeline != qrx$pushedPipeline
				|| qrx$changedCount == 0 || !qrx$pushPartial()) {
			// Vanilla's full push runs next; it re-establishes every binding for this pipeline.
			if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
				net.qrxclient.qrx.client.devtools.RenderProfiler.fullPushes++;
			}
			qrx$pushedPipeline = pipeline;
			qrx$needsFullPush = !PerformanceBoostModule.fastDrawPath;
			qrx$changedCount = 0;
			return false;
		}
		anyDescriptorDirty = false;
		qrx$changedCount = 0;
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.partialPushes++;
		}
		return true;
	}

	// Pushes just the changed uniform buffers. False (nothing pushed) when any of them isn't a plain uniform buffer.
	@Unique
	private boolean qrx$pushPartial() {
		var descriptions = pipeline.uniforms();
		try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
			org.lwjgl.vulkan.VkWriteDescriptorSet.Buffer writes = org.lwjgl.vulkan.VkWriteDescriptorSet.calloc(qrx$changedCount, stack);
			int count = 0;
			for (int c = 0; c < qrx$changedCount; c++) {
				int binding = qrx$changed[c];
				if (binding < 0 || binding >= descriptions.size()) {
					continue;
				}
				if (descriptions.get(binding).type() != com.mojang.renderpearl.api.pipeline.UniformType.UNIFORM_BUFFER) {
					return false;
				}
				if (!(uniforms.get(binding) instanceof com.mojang.renderpearl.api.buffers.GpuBufferSlice slice)) {
					return false; // let vanilla report the missing uniform
				}
				org.lwjgl.vulkan.VkDescriptorBufferInfo.Buffer bufferInfo = org.lwjgl.vulkan.VkDescriptorBufferInfo.calloc(1, stack);
				bufferInfo.buffer(((com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer) slice.buffer()).vkBuffer());
				bufferInfo.offset(slice.offset());
				bufferInfo.range(slice.length());
				org.lwjgl.vulkan.VkWriteDescriptorSet write = writes.get(count++).sType$Default();
				write.dstBinding(binding);
				write.dstArrayElement(0);
				write.descriptorCount(1);
				write.descriptorType(6); // VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, as vanilla
				write.pBufferInfo(bufferInfo);
			}
			if (count > 0) {
				writes.limit(count);
				org.lwjgl.vulkan.KHRPushDescriptor.vkCmdPushDescriptorSetKHR(commandBuffer, 0, pipeline.pipelineLayout(), 0, writes);
			}
			return true;
		}
	}

	@Inject(method = {"drawIndexed", "multiDrawIndexed", "draw", "multiDraw"}, at = @At("HEAD"))
	private void qrx$countDraw(CallbackInfo ci) {
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.drawCalls++;
		}
	}

	@Inject(method = "setVertexBuffer", at = @At("HEAD"), cancellable = true)
	private void qrx$skipSameVertexBuffer(int slot, com.mojang.renderpearl.api.buffers.GpuBufferSlice vertexBuffer, CallbackInfo ci) {
		if (slot < 0 || slot >= QRX_VERTEX_SLOTS) {
			return;
		}
		long handle = vertexBuffer != null ? ((com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer) vertexBuffer.buffer()).vkBuffer() : 0L;
		long offset = vertexBuffer != null ? vertexBuffer.offset() : 0L;
		if (PerformanceBoostModule.fastDrawPath && qrx$vertexHandle[slot] == handle && qrx$vertexOffset[slot] == offset) {
			if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
				net.qrxclient.qrx.client.devtools.RenderProfiler.skippedBinds++;
			}
			ci.cancel();
			return;
		}
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.binds++;
		}
		qrx$vertexHandle[slot] = handle;
		qrx$vertexOffset[slot] = offset;
	}

	@Inject(method = "setIndexBuffer", at = @At("HEAD"), cancellable = true)
	private void qrx$skipSameIndexBuffer(com.mojang.renderpearl.api.buffers.GpuBuffer indexBuffer,
			com.mojang.renderpearl.api.pipeline.IndexType indexType, CallbackInfo ci) {
		long handle = ((com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer) indexBuffer).vkBuffer();
		if (PerformanceBoostModule.fastDrawPath && qrx$indexHandle == handle && qrx$indexType == indexType) {
			if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
				net.qrxclient.qrx.client.devtools.RenderProfiler.skippedBinds++;
			}
			ci.cancel();
			return;
		}
		if (net.qrxclient.qrx.client.devtools.RenderProfiler.ENABLED) {
			net.qrxclient.qrx.client.devtools.RenderProfiler.binds++;
		}
		qrx$indexHandle = handle;
		qrx$indexType = indexType;
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkSectionsToRender")
public abstract class VulkanDrawStateMixin {
}
//?}

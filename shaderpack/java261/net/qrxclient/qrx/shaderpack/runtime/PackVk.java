package net.qrxclient.qrx.shaderpack.runtime;

import java.nio.ByteBuffer;

import com.mojang.blaze3d.textures.GpuTexture;
import net.qrxclient.qrx.shaderpack.runtime.compat.GpuFormat;
import net.qrxclient.qrx.shaderpack.runtime.compat.RenderSystem;
import net.qrxclient.qrx.vk.mc.QrxVkExtras;

/**
 * 26.1 and 1.21.11 (QRX_'s Vulkan): what packs need beyond the game's GPU API - 3D images, storage images, raw uploads and
 * (PackCompute) compute dispatches - through {@link QrxVkExtras}, recorded in order with the game's own commands.
 */
final class PackVk {
	private PackVk() {
	}

	/** Everything before is visible to everything after. */
	static void barrier() {
		if (QrxVkExtras.active()) {
			QrxVkExtras.barrier();
		}
	}

	/** A 2D texture (depth 1) or 3D texture, optionally usable as a storage image. */
	static GpuTexture createTexture(String label, GpuFormat format, int w, int h, int d, boolean storage, int extraUsage) {
		int usage = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC | extraUsage;
		if (!QrxVkExtras.active()) {
			if (d > 1 || storage) {
				throw new UnsupportedOperationException("3D / storage images need QRX_'s Vulkan (" + label + ")");
			}
			return RenderSystem.getDevice().createTexture(label, usage, format, w, h, 1, 1);
		}
		boolean attachment = (usage & GpuTexture.USAGE_RENDER_ATTACHMENT) != 0;
		String name = attachment ? QrxVkExtras.usable(format.glName, false) : format.glName;
		return QrxVkExtras.createTexture(label, usage, name, w, h, d, 1, storage);
	}

	/** Zeroes the whole image (2D or 3D, any format). */
	static void clear(GpuTexture texture) {
		barrier();
		QrxVkExtras.clearColor(texture, new float[] {0, 0, 0, 0});
		barrier();
	}

	/** Tightly packed texel data (already in the texture's format) into the whole texture, 2D or 3D. */
	static void upload(GpuTexture texture, ByteBuffer data, int w, int h, int d) {
		if (!QrxVkExtras.active()) {
			throw new UnsupportedOperationException("raw pack textures need QRX_'s Vulkan");
		}
		QrxVkExtras.upload(texture, data, w, h, d);
	}
}

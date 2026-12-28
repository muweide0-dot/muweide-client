package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 {
import net.qrxclient.qrx.client.modules.performance.OcclusionRegion;
import org.spongepowered.asm.mixin.Unique;
//?}

/** The per-region bits of {@code TerrainOcclusion}. Only with Sodium (QrxMixinPlugin). */
//? if >=1.21.11 {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion", remap = false)
public abstract class TurboTerrainOcclusionRegionMixin implements OcclusionRegion {

	@Unique
	private final long[] qrx$bits = new long[4];
	@Unique
	private boolean qrx$any;
	@Unique
	private int qrx$seen;

	@Override
	public long[] qrx$hidden() {
		return qrx$any ? qrx$bits : null;
	}

	@Override
	public boolean qrx$hide(long a, long b, long c, long d, int epoch) {
		qrx$seen = epoch;
		if (qrx$bits[0] == a && qrx$bits[1] == b && qrx$bits[2] == c && qrx$bits[3] == d) {
			return false;
		}
		qrx$bits[0] = a;
		qrx$bits[1] = b;
		qrx$bits[2] = c;
		qrx$bits[3] = d;
		qrx$any = (a | b | c | d) != 0L;
		return true;
	}

	@Override
	public int qrx$epoch() {
		return qrx$seen;
	}
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
public abstract class TurboTerrainOcclusionRegionMixin {
	// no hidden-section culling on this version
}
*///?}

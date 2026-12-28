package net.qrxclient.qrx.client.modules.performance;

/** What {@link TerrainOcclusion} keeps on a Sodium render region: one bit per section that is left out. */
public interface OcclusionRegion {

	/** The 256 section bits, or null if nothing in this region is left out. */
	long[] qrx$hidden();

	/** Sets the bits; true if they differ from before, so the region's draw batches have to be filled again. */
	boolean qrx$hide(long a, long b, long c, long d, int epoch);

	int qrx$epoch();
}

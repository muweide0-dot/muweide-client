package net.qrxclient.qrx.client.modules.performance;

/** The game's per-layer particle arrays (1.21.11: BillboardParticleSubmittable$Vertices), for {@link GpuParticles}. */
public interface ParticleStore {

	/** 12 per particle: x, y, z, the quaternion, size, u0, u1, v0, v1. */
	float[] qrx$floats();

	/** 2 per particle: colour, light. */
	int[] qrx$ints();

	int qrx$count();

	/** Arrays that can take over more particles at their end (1.21.x, ParallelParticles). */
	interface Growable {
		void qrx$append(float[] floats, int[] ints, int count);
	}
}

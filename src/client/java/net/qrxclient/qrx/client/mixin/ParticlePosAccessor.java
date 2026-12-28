package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A particle's position (protected in vanilla), for QRX_'s allocation-free particle hooks. */
@Mixin(net.minecraft.client.particle.Particle.class)
public interface ParticlePosAccessor {

	@Accessor("x")
	double qrx$x();

	@Accessor("y")
	double qrx$y();

	@Accessor("z")
	double qrx$z();
}

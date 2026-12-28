package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** QRX_ Turbo - mob data once per tick ({@code MobTickCache}): where an entity's answers are kept. */
//? if >=1.21.4 && <26.1 {
@Mixin(net.minecraft.entity.Entity.class)
public abstract class MobTickCacheEntityMixin implements net.qrxclient.qrx.client.modules.performance.MobTickCache.Owner {

	@org.spongepowered.asm.mixin.Unique
	private net.qrxclient.qrx.client.modules.performance.MobTickCache.Kept qrx$kept;

	@Override
	public net.qrxclient.qrx.client.modules.performance.MobTickCache.Kept qrx$kept() {
		if (qrx$kept == null) {
			qrx$kept = new net.qrxclient.qrx.client.modules.performance.MobTickCache.Kept();
		}
		return qrx$kept;
	}
}
//?} else if >=26.1 {
/*@Mixin(net.minecraft.world.entity.Entity.class)
public abstract class MobTickCacheEntityMixin implements net.qrxclient.qrx.client.modules.performance.MobTickCache.Owner {

	@org.spongepowered.asm.mixin.Unique
	private net.qrxclient.qrx.client.modules.performance.MobTickCache.Kept qrx$kept;

	@Override
	public net.qrxclient.qrx.client.modules.performance.MobTickCache.Kept qrx$kept() {
		if (qrx$kept == null) {
			qrx$kept = new net.qrxclient.qrx.client.modules.performance.MobTickCache.Kept();
		}
		return qrx$kept;
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class MobTickCacheEntityMixin {
	// no render states on 1.21.1
}
*///?}

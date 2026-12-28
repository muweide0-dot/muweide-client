package net.qrxclient.legacy.mixin;

import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import net.qrxclient.legacy.cape.Capes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A QRX_ cloak replaces the vanilla cape texture (the vanilla cape model and physics draw it). */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

	@Inject(method = "getCapeTextureLocation", at = @At("HEAD"), cancellable = true)
	private void qrx$cape(CallbackInfoReturnable<Identifier> cir) {
		Identifier qrx = Capes.textureFor((ClientPlayerEntity) (Object) this);
		if (qrx != null) {
			cir.setReturnValue(qrx);
		}
	}
}

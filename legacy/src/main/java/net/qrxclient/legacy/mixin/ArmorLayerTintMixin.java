package net.qrxclient.legacy.mixin;

import net.minecraft.client.render.entity.layer.AbstractArmorLayer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.resource.Identifier;
import net.qrxclient.legacy.feature.OpponentArmor;
import net.qrxclient.legacy.feature.PvpFeatures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.7 armour: worn armour flashes with the hit colour like the body does.
 * Opponent Armor: each piece is drawn in its durability colour (solid look: on the plain leather texture).
 */
@Mixin(AbstractArmorLayer.class)
public abstract class ArmorLayerTintMixin {

	@Unique
	private static final Identifier QRX_PLAIN_OUTER = new Identifier("textures/models/armor/leather_layer_1.png");
	@Unique
	private static final Identifier QRX_PLAIN_INNER = new Identifier("textures/models/armor/leather_layer_2.png");
	/** Durability colour of the piece being drawn (0xRRGGBB), -1 = vanilla. Render thread only. */
	@Unique
	private static int qrx$color = -1;
	@Unique
	private static boolean qrx$inner;

	@Inject(method = "colorsWhenDamaged", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$tintArmor(CallbackInfoReturnable<Boolean> cir) {
		if (PvpFeatures.HitColor.tintArmor()) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "renderArmor", at = @At("HEAD"), require = 0)
	private void qrx$beginPiece(LivingEntity entity, float walk, float walkSpeed, float tickDelta, float bob, float yaw, float pitch,
			float scale, int equipmentSlot, CallbackInfo ci) {
		qrx$color = OpponentArmor.colorFor(entity, entity.getArmor(equipmentSlot - 1));
		qrx$inner = equipmentSlot == 2;
	}

	@ModifyArg(method = "renderArmor", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/render/entity/LivingEntityRenderer;bindTexture(Lnet/minecraft/resource/Identifier;)V"))
	private Identifier qrx$plainTexture(Identifier texture) {
		if (qrx$color != -1 && OpponentArmor.solidLook()) {
			return qrx$inner ? QRX_PLAIN_INNER : QRX_PLAIN_OUTER;
		}
		return texture;
	}

	@Redirect(method = "renderArmor", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/render/platform/GlStateManager;color4f(FFFF)V"))
	private void qrx$pieceColor(float r, float g, float b, float a) {
		int c = qrx$color;
		if (c == -1) {
			GlStateManager.color4f(r, g, b, a);
			return;
		}
		float cr = (c >> 16 & 0xFF) / 255f, cg = (c >> 8 & 0xFF) / 255f, cb = (c & 0xFF) / 255f;
		if (OpponentArmor.solidLook()) {
			GlStateManager.color4f(cr, cg, cb, a);
		} else {
			GlStateManager.color4f(r * cr, g * cg, b * cb, a);
		}
	}

	@Inject(method = "renderArmor", at = @At("RETURN"), require = 0)
	private void qrx$endPiece(CallbackInfo ci) {
		if (qrx$color != -1) {
			qrx$color = -1;
			GlStateManager.color4f(1f, 1f, 1f, 1f); // what vanilla leaves - the layers after armor mustn't get the tint
		}
	}
}

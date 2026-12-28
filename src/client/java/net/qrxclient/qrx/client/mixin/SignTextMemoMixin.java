package net.qrxclient.qrx.client.mixin;

import net.qrxclient.qrx.client.util.SignTextMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Holds {@link SignTextMemo}. */
//? if <26.1 {
@Mixin(net.minecraft.block.entity.SignText.class)
//?} else {
/*@Mixin(net.minecraft.world.level.block.entity.SignText.class)
*///?}
public abstract class SignTextMemoMixin implements SignTextMemo {

	@Unique
	private Boolean qrx$plain;
	@Unique
	private Boolean qrx$filtered;

	@Override
	public Boolean qrx$hasText(boolean filtered) {
		return filtered ? qrx$filtered : qrx$plain;
	}

	@Override
	public void qrx$setHasText(boolean filtered, boolean hasText) {
		if (filtered) {
			qrx$filtered = hasText;
		} else {
			qrx$plain = hasText;
		}
	}
}

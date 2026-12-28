package net.qrxclient.qrx.client.mixin;

import net.qrxclient.qrx.client.report.SessionEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bug reports: which game option changed and who changed it (see {@link SessionEvents}). Only looks. */
//? if <26.1 {
@Mixin(net.minecraft.client.option.SimpleOption.class)
//?} else {
/*@Mixin(net.minecraft.client.OptionInstance.class)
*///?}
public abstract class OptionChangeMixin {

	@Shadow
	Object value;

	//? if <26.1 {
	@Inject(method = "setValue", at = @At("HEAD"), require = 0)
	//?} else {
	/*@Inject(method = "set", at = @At("HEAD"), require = 0)
	*///?}
	private void qrx$optionSet(Object now, CallbackInfo ci) {
		SessionEvents.optionSet(this, this.value, now);
	}
}

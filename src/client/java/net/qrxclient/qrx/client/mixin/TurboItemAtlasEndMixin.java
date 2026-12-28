package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.qrxclient.qrx.client.util.ItemAtlasPersist;
import org.spongepowered.asm.mixin.Pseudo;
*///?}

/**
 * ImmediatelyFast's animated item atlas clears its whole texture at the end of every frame, which would wipe the animated
 * item pictures TurboItemAtlasMixin keeps between frames. While slots are kept, its end of frame is ours instead.
 */
//? if >=26.1 {
/*@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.batch_animated_item_updates.AnimatedItemAtlas")
public abstract class TurboItemAtlasEndMixin {

	@WrapMethod(method = "endFrame", require = 0)
	private void qrx$keepPictures(Operation<Void> original) {
		if (this instanceof ItemAtlasPersist persist && persist.qrx$persisting()) {
			persist.qrx$endFramePersist();
			return;
		}
		original.call();
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboItemAtlasEndMixin {
	// 26.1+ only (QrxMixinPlugin skips it elsewhere).
}
//?}

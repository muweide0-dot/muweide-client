package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.10 && <26.1 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.At;
//?} else if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.At;
*///?}

/**
 * QRX_ Turbo: a stable name tag object. Every frame vanilla builds each player's name tag anew (team prefix/suffix,
 * copy, hover style) - a new component object each time, so its laid-out text (FontPrepareMemo) and its cached visual
 * order were thrown away and rebuilt for every name tag, every frame (LuckySMP spawn, ~55 players: ~3% of the frame).
 * When the new name is equal in content, style and parts to last frame's, last frame's object is handed on instead - so
 * it draws exactly the same, and any real change (rank, team, prefix) is a different component and shows at once.
 * Off with -Dqrx.nameMemo=false or Turbo off. 26.2+ (QrxMixinPlugin).
 */
//? if >=1.21.10 && <26.1 {
@Mixin(net.minecraft.client.render.entity.EntityRenderer.class)
public abstract class TurboEntityNameTagMixin {

	@org.spongepowered.asm.mixin.Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.nameMemo"));

	// where the render state takes the name - after every getNameTag decoration (badges, name styles) has run
	@ModifyExpressionValue(method = "updateRenderState(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;F)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderer;getDisplayName(Lnet/minecraft/entity/Entity;)Lnet/minecraft/text/Text;"),
			require = 0)
	private net.minecraft.text.Text qrx$stableName(net.minecraft.text.Text name,
			@Local(argsOnly = true) net.minecraft.entity.Entity entity) {
		if (!ON || name == null || !net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo
				|| !(entity instanceof net.qrxclient.qrx.client.util.StableName memo)) {
			return name;
		}
		Object last = memo.qrx$lastName();
		if (last instanceof net.minecraft.text.Text previous && previous != name && previous.equals(name)) {
			return previous;
		}
		memo.qrx$lastName(name);
		return name;
	}
}
//?} else if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
public abstract class TurboEntityNameTagMixin {

	@org.spongepowered.asm.mixin.Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.nameMemo"));
	@org.spongepowered.asm.mixin.Unique
	private static final boolean TICK_CACHE = !"false".equals(System.getProperty("qrx.nameTickCache"));

	// where the render state takes the name - after every getNameTag decoration (badges, name styles) has run. A name built
	// this game tick is handed on as it is: team, custom name, rank and badges only change on a tick or a packet, and the
	// name-style animation runs at draw time on the markers inside the component, so nothing is lost (at most 50 ms late).
	@WrapOperation(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;getNameTag(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/chat/Component;"),
			require = 0)
	private net.minecraft.network.chat.Component qrx$stableName(net.minecraft.client.renderer.entity.EntityRenderer<?, ?> renderer,
			net.minecraft.world.entity.Entity entity, Operation<net.minecraft.network.chat.Component> original) {
		if (!ON || !net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo
				|| !(entity instanceof net.qrxclient.qrx.client.util.StableName memo)) {
			return original.call(renderer, entity);
		}
		long stamp = entity.level().getGameTime();
		Object last = memo.qrx$lastName();
		if (TICK_CACHE && stamp == memo.qrx$nameStamp() && last instanceof net.minecraft.network.chat.Component kept) {
			return kept;
		}
		net.minecraft.network.chat.Component name = original.call(renderer, entity);
		if (name == null) {
			return null;
		}
		memo.qrx$nameStamp(stamp);
		if (last instanceof net.minecraft.network.chat.Component previous && previous != name && previous.equals(name)) {
			return previous;
		}
		memo.qrx$lastName(name);
		return name;
	}

	// the scoreboard line under the name (objective + score lookup): per tick, like the name itself
	@WrapOperation(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;belowNameDisplay()Lnet/minecraft/network/chat/Component;"),
			require = 0)
	private net.minecraft.network.chat.Component qrx$belowName(net.minecraft.world.entity.Entity entity,
			Operation<net.minecraft.network.chat.Component> original) {
		if (!ON || !TICK_CACHE || !net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo
				|| !(entity instanceof net.qrxclient.qrx.client.util.StableName memo)) {
			return original.call(entity);
		}
		long stamp = entity.level().getGameTime();
		if (stamp == memo.qrx$belowStamp()) {
			return (net.minecraft.network.chat.Component) memo.qrx$below();
		}
		net.minecraft.network.chat.Component below = original.call(entity);
		memo.qrx$below(stamp, below);
		return below;
	}
}
*///?} else {
/*@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboEntityNameTagMixin {
	// 26.2+ only (QrxMixinPlugin skips it elsewhere).
}
*///?}

package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Raw cooldown entries (start/end tick per cooldown group) for the Cooldowns HUD's exact timers. */
//? if <26.1 {
@Mixin(net.minecraft.entity.player.ItemCooldownManager.class)
public interface ItemCooldownsAccessor {

	@Accessor("entries")
	java.util.Map<net.minecraft.util.Identifier, ?> qrx$entries();

	@Accessor("tick")
	int qrx$tick();
}
//?} else {
/*@Mixin(net.minecraft.world.item.ItemCooldowns.class)
public interface ItemCooldownsAccessor {

	@Accessor("cooldowns")
	java.util.Map<net.minecraft.resources.Identifier, ?> qrx$entries();

	@Accessor("tickCount")
	int qrx$tick();
}
*///?}

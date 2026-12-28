package net.qrxclient.legacy;

import net.ornithemc.osl.entrypoints.api.client.ClientModInitializer;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.qrxclient.legacy.net.QrxNetwork;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** QRX_ Client on 1.8.9: the R-Shift menu with HUD/PvP/performance modules, QRX_ cloaks, badges and QRX_ Network. */
public final class QrxLegacy implements ClientModInitializer {

	public static final Logger LOGGER = LogManager.getLogger("QRX_ Client");
	private static boolean menuKeyDown;

	@Override
	public void initClient() {
		MinecraftClientEvents.READY.register(minecraft -> {
			net.qrxclient.legacy.feature.Modules.register();
			QrxNetwork.start();
			if (Boolean.getBoolean("qrx.mixinAudit")) {
				org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
				LOGGER.info("QRX_ mixin audit done");
			}
		});
		net.qrxclient.legacy.dev.LegacyTour.install();
		MinecraftClientEvents.TICK_END.register(minecraft -> {
			net.qrxclient.legacy.net.Social.tick(minecraft);
			net.qrxclient.legacy.perf.RendererStatus.tick();
			net.qrxclient.legacy.feature.Modules.tick(minecraft);
			net.qrxclient.legacy.lobby.LobbyCapture.tick(minecraft);
			// Right Shift opens the QRX_ menu (edge-triggered; only in game, no other screen open)
			boolean down = org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT);
			if (down && !menuKeyDown && minecraft.screen == null && minecraft.world != null && !net.qrxclient.legacy.feature.Modules.all().isEmpty()) {
				minecraft.openScreen(new net.qrxclient.legacy.menu.DrawerScreen());
			}
			menuKeyDown = down;
		});
		MinecraftClientEvents.STOP.register(minecraft -> {
			QrxNetwork.stop();
			net.qrxclient.legacy.feature.Modules.saveNow();
		});
		LOGGER.info("QRX_ Client for 1.8.9 loaded");
	}
}

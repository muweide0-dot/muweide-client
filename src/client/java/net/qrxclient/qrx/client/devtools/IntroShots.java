package net.qrxclient.qrx.client.devtools;

/** Dev-only, 26.x: {@code -Dqrx.uiShots.only=title} - the Glass title's intro at a few points, then the menu, then quit. */
public final class IntroShots {

	private static int ticks;

	private IntroShots() {
	}

	public static void register() {
		//? if >=26.1 {
		/*if (!Boolean.getBoolean("qrx.uiShots") || !"title".equals(System.getProperty("qrx.uiShots.only"))) {
			return;
		}
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (ticks == 0 && !net.qrxclient.qrx.client.lobby.Lobby.ready()) {
				net.qrxclient.qrx.client.gui.glass.MenuTheme.tourOverride("glass");
				return;
			}
			int t = ++ticks;
			if (t >= 60 && t <= 160 && (t - 60) % 25 == 0) {
				net.qrxclient.qrx.client.lobby.Intro.freeze = new float[] {0.15f, 0.3f, 0.45f, 0.58f, 0.7f}[(t - 60) / 25];
			} else if (t >= 80 && t <= 180 && (t - 80) % 25 == 0) {
				shot(client, "intro" + ((t - 80) / 25 + 1));
			} else if (t == 190) {
				net.qrxclient.qrx.client.lobby.Intro.freeze = -1;
			} else if (t == 240) {
				shot(client, "title");
			} else if (t == 250 || t == 330 || t == 410) {
				// the place from the sides and from above: no holes may show
				net.qrxclient.qrx.client.lobby.Lobby.drag(t == 410 ? 0 : 230, t == 250 ? 90 : t == 330 ? 40 : 200);
			} else if (t == 320 || t == 400 || t == 480) {
				shot(client, "orbit" + (t - 240) / 80);
			} else if (t == 500) {
				client.stop();
			}
		});
		*///?}
	}

	//? if >=26.1 {
	/*private static void shot(net.minecraft.client.Minecraft client, String name) {
		java.io.File dir = new java.io.File(client.gameDirectory, "screenshots");
		dir.mkdirs();
		net.minecraft.client.Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(), image -> {
			try (image) {
				image.writeToFile(new java.io.File(dir, "ui-" + name + ".png").toPath());
			} catch (java.io.IOException e) {
				net.qrxclient.qrx.QrxClient.LOGGER.warn("title shot failed", e);
			}
		});
	}
	*///?}
}

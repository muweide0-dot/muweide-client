package net.qrxclient.qrx.client.gui.window;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

/** The side navigation on a page of the menu: which entry is marked, and where a click on it leads. */
final class QrxDock {

	private QrxDock() {
	}

	/** The navigation entry this window belongs to, "" for a page without its own, null for windows outside the menu. */
	static String active(QrxWindow window) {
		if (window instanceof net.qrxclient.qrx.client.gui.CapeEquipScreen || window instanceof net.qrxclient.qrx.client.gui.EmoteLockerScreen
				|| window instanceof net.qrxclient.qrx.client.gui.KillFxLockerScreen) {
			return "skins";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.store.StoreScreen) {
			return "store";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.FriendsScreen) {
			return "friends";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.media.MediaScreen
				|| window instanceof net.qrxclient.qrx.client.gui.media.FightRecapScreen) {
			return "clips";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.QrxModsScreen || window instanceof net.qrxclient.qrx.client.gui.packs.QrxPacksScreen
				|| window instanceof net.qrxclient.qrx.client.gui.shaders.ShaderPacksScreen
				|| window instanceof net.qrxclient.qrx.client.gui.SchematicsScreen
				|| window instanceof net.qrxclient.qrx.client.gui.QrxSwitchboardScreen) {
			return "mods";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.WaypointsScreen || window instanceof net.qrxclient.qrx.client.worldmap.WorldMapScreen) {
			return "map";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.QrxKeybindsScreen) {
			return "keys";
		}
		if (window instanceof net.qrxclient.qrx.client.gui.SettingsTabScreen) {
			return "settings";
		}
		return window instanceof MenuPage ? "" : null;
	}

	/** A click beside the page, gui px; true when it was on the navigation. */
	static boolean click(QrxWindow window, double x, double y) {
		String id = net.qrxclient.qrx.client.gui.drawer.QrxDrawerScreen.navAt(x, y);
		if (id == null) {
			return false;
		}
		if (id.startsWith("account") || id.equals("rejoin")) {
			net.qrxclient.qrx.client.gui.drawer.QrxDrawerScreen.navAccount(id);
		} else if (!id.equals(active(window))) {
			open(window, id);
		}
		return true;
	}

	private static void open(QrxWindow window, String id) {
		MinecraftClient client = MinecraftClient.getInstance();
		Screen back = window.returnScreen();
		if (id.equals("modules") && back instanceof net.qrxclient.qrx.client.gui.drawer.QrxDrawerScreen) {
			window.requestClose();   // the menu morphs back out of this window
			return;
		}
		if (id.equals("hud")) {
			client.setScreen(net.qrxclient.qrx.client.gui.drawer.QrxDrawerScreen.hudEditor());
			return;
		}
		Screen next = null;
		if (id.equals("store")) {
			next = new net.qrxclient.qrx.client.gui.store.StoreScreen(back);
		} else if (id.equals("keys")) {
			next = new net.qrxclient.qrx.client.gui.QrxKeybindsScreen(back);
		} else {
			for (MenuShell.Entry entry : MenuShell.entries()) {
				if (entry.id().equals(id)) {
					next = entry.open().apply(back);
					break;
				}
			}
		}
		if (next == null) {
			return;
		}
		if (next instanceof QrxWindow page) {
			page.returnTo(back);
		}
		net.qrxclient.qrx.client.sound.QrxUiSounds.tab();
		QrxWindow.markHandoff();
		client.setScreen(next);
	}
}

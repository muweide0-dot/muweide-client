package net.qrxclient.qrx.client.gui.window;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

import java.util.function.Function;

/** Pages that belong together and share one entry in the menu: their header tabs switch between them. */
public enum PageTabs {
	CONTENT(new String[] {"Mods", "Resource Packs", "Shaders", "Schematics"},
			PageTabs::modsPage, net.qrxclient.qrx.client.gui.packs.QrxPacksScreen::new,
			net.qrxclient.qrx.client.gui.shaders.ShaderPacksScreen::new, net.qrxclient.qrx.client.gui.SchematicsScreen::new),
	MAP(new String[] {"Waypoints", "Map"},
			net.qrxclient.qrx.client.gui.WaypointsScreen::new, net.qrxclient.qrx.client.worldmap.WorldMapScreen::new),
	CLIPS(new String[] {"Clips", "Screenshots", "Fight Recaps"},
			net.qrxclient.qrx.client.gui.media.MediaScreen::new, net.qrxclient.qrx.client.gui.media.MediaScreen::screenshots,
			net.qrxclient.qrx.client.gui.media.FightRecapScreen::new);

	private final String[] labels;
	private final Function<Screen, QrxWindow>[] pages;

	@SafeVarargs
	PageTabs(String[] labels, Function<Screen, QrxWindow>... pages) {
		this.labels = labels;
		this.pages = pages;
	}

	/** The Mods tab: the live switchboard where mods can be switched while playing, else the list. */
	public static QrxWindow modsPage(Screen parent) {
		return net.qrxclient.qrx.client.mods.LiveSwitchBridge.usable()
				? new net.qrxclient.qrx.client.gui.QrxSwitchboardScreen(parent)
				: new net.qrxclient.qrx.client.gui.QrxModsScreen(parent);
	}

	public String[] labels() {
		return labels;
	}

	public QrxWindow page(int index, Screen parent) {
		return pages[index].apply(parent);
	}

	/** Swaps {@code from} for tab {@code index}; closing the new page goes where closing {@code from} would have. */
	public void open(QrxWindow from, int index) {
		QrxWindow.switchingTabs = true;   // the window stays standing however long the new page takes to build
		MinecraftClient.getInstance().setScreen(page(index, from.returnScreen()));
	}
}

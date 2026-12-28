package net.qrxclient.qrx.client.gui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.gui.widget.QrxDraw;
import net.qrxclient.qrx.client.gui.widget.QrxStyle;
import net.qrxclient.qrx.client.gui.widget.QrxValueRow;
import net.qrxclient.qrx.client.gui.window.QrxWindow;

/**
 * Catch-all "Settings" tab (gear icon) grouping actions that don't belong to
 * any particular module - previously two of their own standalone sidebar
 * rows in {@link ModMenuScreen} (Theme Editor, Open Mods Folder), folded in
 * here to cut down on side-nav clutter.
 */
public final class SettingsTabScreen extends QrxWindow implements net.qrxclient.qrx.client.gui.window.MenuPage {

	@Override
	public String railId() {
		return "settings";
	}

	@Override
	public int shellMaxContentWidth() {
		return 440;
	}


	private static final int ROW_HEIGHT = 22;
	private static final int CARD_PAD = 8;
	private static final int SECTION_GAP = 22;

	private Text status = Text.literal("");
	/** Card rectangles + their section titles, computed in layout and drawn behind the rows. */
	private final java.util.List<int[]> cards = new java.util.ArrayList<>();
	private final java.util.List<String> cardTitles = new java.util.ArrayList<>();

	public SettingsTabScreen(Screen parent) {
		super(Text.literal("Settings"), 340, 384);
		returnTo(parent);
	}

	@Override
	protected void layoutContent() {
		this.clearChildren();
		cards.clear();
		cardTitles.clear();
		int x = contentX() + CARD_PAD;
		int width = contentWidth() - CARD_PAD * 2;
		int y = contentY() + 12 - settingsScroll;

		y = section("Appearance", y, 2);
		// Glass (frosted, the default) or Classic (the solid look from before the glass redesign) - same menus either way
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Menu look"), QrxValueRow.Kind.CHOICE,
				net.qrxclient.qrx.client.gui.glass.MenuTheme::name, null,
				b -> net.qrxclient.qrx.client.gui.glass.MenuTheme.set(!net.qrxclient.qrx.client.gui.glass.MenuTheme.classic())));
		y += ROW_HEIGHT;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Theme"), QrxValueRow.Kind.LINK,
				() -> net.qrxclient.qrx.client.gui.widget.QrxStyle.glass() ? net.qrxclient.qrx.client.gui.glass.GlassPrefs.accentName()
						: net.qrxclient.qrx.client.theme.ThemeManager.active().name(), null,
				b -> this.client.setScreen(net.qrxclient.qrx.client.gui.widget.QrxStyle.glass()
						? new net.qrxclient.qrx.client.gui.glass.ThemeScreen(this) : new ThemeEditorScreen(this))));
		y += ROW_HEIGHT + CARD_PAD + SECTION_GAP;


		if (net.qrxclient.qrx.client.Preview.ON) {
			y = section("Sound", y, 2);
			addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Interface sounds"), QrxValueRow.Kind.CHOICE,
					() -> net.qrxclient.qrx.client.sound.UiPrefs.sounds() ? "On" : "Off", null,
					b -> net.qrxclient.qrx.client.sound.UiPrefs.setSounds(!net.qrxclient.qrx.client.sound.UiPrefs.sounds())));
			y += ROW_HEIGHT;
			addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Title screen music"), QrxValueRow.Kind.CHOICE,
					() -> net.qrxclient.qrx.client.sound.UiPrefs.titleMusic() ? "On" : "Off", null,
					b -> net.qrxclient.qrx.client.sound.UiPrefs.setTitleMusic(!net.qrxclient.qrx.client.sound.UiPrefs.titleMusic())));
			y += ROW_HEIGHT + CARD_PAD + SECTION_GAP;
		}

		y = section("Controls", y, 5);
		var menuKey = net.qrxclient.qrx.client.keybind.QrxKeybinds.OPEN_MOD_MENU;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Open QRX_ menu"), QrxValueRow.Kind.KEY,
				() -> menuKey.getBoundKeyLocalizedText().getString(), null,
				b -> {
					listeningForMenuKey = true;
					layoutContent();
				}).listening(listeningForMenuKey));
		y += ROW_HEIGHT;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("The menu key opens"), QrxValueRow.Kind.CHOICE,
				net.qrxclient.qrx.client.gui.drawer.DrawerPrefs::mode, null, b -> net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.cycleMode()));
		y += ROW_HEIGHT;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Menu tour"), QrxValueRow.Kind.CHOICE,
				() -> net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.toured() ? "Show again" : "Next time the menu opens", null,
				b -> net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.setToured(!net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.toured())));
		y += ROW_HEIGHT;
		// 2026-11-28: some players find the menu too small - 100 % stays the designed size
		addDrawableChild(new net.qrxclient.qrx.client.gui.widget.QrxSlider(x, y + 2, width, ROW_HEIGHT - 4, "Menu size", 100, 140,
				() -> net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.size() * 100.0,
				v -> net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.setSize((float) (v / 100.0)),
				v -> Math.round(v / 5.0) * 5.0, v -> Math.round(v) + " %").strongLabel());
		y += ROW_HEIGHT;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Module tiles"), QrxValueRow.Kind.CHOICE,
				net.qrxclient.qrx.client.gui.drawer.DrawerPrefs::tilesName, null, b -> net.qrxclient.qrx.client.gui.drawer.DrawerPrefs.cycleTiles()));
		y += ROW_HEIGHT + CARD_PAD + SECTION_GAP;

		// One "all" switch, then two columns of single screens.
		boolean lobby = net.qrxclient.qrx.client.lobby.Lobby.supported();
		y = section("QRX_ screens", y, lobby ? 7 : 6);
		int half = (width - CARD_PAD) / 2;
		int right = x + half + CARD_PAD;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("All Minecraft screens"), QrxValueRow.Kind.CHOICE,
				() -> allScreens() == null ? "Mixed" : allScreens() ? "QRX_" : "Vanilla", null,
				b -> QrxScreens.setAll(!Boolean.TRUE.equals(allScreens()))));
		y += ROW_HEIGHT;
		addDrawableChild(screenRow(x, y, half, "Multiplayer", QrxScreens::servers, QrxScreens::setServers));
		addDrawableChild(screenRow(right, y, half, "Singleplayer worlds", QrxScreens::worlds, QrxScreens::setWorlds));
		y += ROW_HEIGHT;
		addDrawableChild(screenRow(x, y, half, "Dialogs (add server, new world...)", QrxScreens::dialogs, QrxScreens::setDialogs));
		y += ROW_HEIGHT;
		addDrawableChild(screenRow(x, y, half, "Title screen", QrxScreens::title, QrxScreens::setTitle));
		addDrawableChild(screenRow(right, y, half, "Pause menu", QrxScreens::pause, QrxScreens::setPause));
		y += ROW_HEIGHT;
		addDrawableChild(screenRow(x, y, half, "Resource packs", QrxScreens::resourcePacks, QrxScreens::setResourcePacks));
		addDrawableChild(screenRow(right, y, half, "Controls (key binds)", QrxScreens::controls, QrxScreens::setControls));
		y += ROW_HEIGHT;
		addDrawableChild(screenRow(x, y, half, "Statistics", QrxScreens::statistics, QrxScreens::setStatistics));
		addDrawableChild(screenRow(right, y, half, "Advancements", QrxScreens::advancements, QrxScreens::setAdvancements));
		y += ROW_HEIGHT;
		if (lobby) {
			// the 3D place behind the title screen: Off (the normal background), Clear, Dusk or Misty
			addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Title screen place"), QrxValueRow.Kind.CHOICE,
					net.qrxclient.qrx.client.lobby.Lobby::styleName, null, b -> net.qrxclient.qrx.client.lobby.Lobby.cycleStyle()));
			y += ROW_HEIGHT;
		}
		y += CARD_PAD + SECTION_GAP;

		y = section("Setup & files", y, 2);
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Setup guide (pick modules, HUD and look again)"), QrxValueRow.Kind.LINK,
				() -> "Start", null, b -> {
					try {
						net.qrxclient.qrx.preview.guide.GuideTrigger.open();
					} catch (LinkageError missing) {
						status = Text.literal("The setup guide isn't in this build.");
					}
				}));
		y += ROW_HEIGHT;
		addDrawableChild(new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal("Mods folder"), QrxValueRow.Kind.LINK,
				() -> "Open", null,
				b -> FileManagerOpener.open(FabricLoader.getInstance().getGameDir().resolve("mods").toFile(),
						msg -> status = Text.literal(msg))));
		y += ROW_HEIGHT + CARD_PAD + 16;
		// scrolling: how far the page goes, and rows out of view can't be clicked
		maxScroll = Math.max(0, y + settingsScroll - contentBottom());
		if (settingsScroll > maxScroll) {
			settingsScroll = maxScroll;
			layoutContent();
			return;
		}
		for (var child : this.children()) {
			if (child instanceof net.minecraft.client.gui.widget.ClickableWidget w) {
				w.visible = w.getY() + w.getHeight() > contentY() && w.getY() < contentBottom();
			}
		}
	}

	private int settingsScroll;
	private int maxScroll;

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (maxScroll > 0) {
			settingsScroll = Math.max(0, Math.min(maxScroll, settingsScroll - (int) Math.round(verticalAmount * 24)));
			layoutContent();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	protected void renderOverlayLayer(DrawContext context, int mouseX, int mouseY, float delta) {
		context.disableScissor();
		if (maxScroll > 0) {
			// a thin scroll bar on the right edge
			int areaH = contentBottom() - contentY();
			int barH = Math.max(20, areaH * areaH / (areaH + maxScroll));
			int barY = contentY() + (areaH - barH) * settingsScroll / maxScroll;
			QrxDraw.fillRounded(context, windowX + windowWidth - 7, barY, 3, barH, 1.5f, 0x40FFFFFF);
		}
		context.drawTextWithShadow(this.textRenderer, listeningForMenuKey ? Text.literal("Press the new key - Esc cancels") : status,
				contentX() + 2, contentBottom() - 10, QrxStyle.textMuted());
	}

	/** True / false when every screen is QRX_ / vanilla, null when mixed. */
	private static Boolean allScreens() {
		boolean[] all = {QrxScreens.title(), QrxScreens.pause(), QrxScreens.resourcePacks(), QrxScreens.controls(), QrxScreens.statistics(),
				QrxScreens.advancements(), QrxScreens.servers(), QrxScreens.worlds(), QrxScreens.dialogs()};
		boolean first = all[0];
		for (boolean b : all) {
			if (b != first) {
				return null;
			}
		}
		return first;
	}

	/** "QRX_" / "Vanilla" switch for one of the screens QRX_ replaces. */
	private QrxValueRow screenRow(int x, int y, int width, String label, java.util.function.BooleanSupplier get,
			java.util.function.Consumer<Boolean> set) {
		return new QrxValueRow(x, y, width, ROW_HEIGHT, Text.literal(label), QrxValueRow.Kind.CHOICE,
				() -> get.getAsBoolean() ? "QRX_" : "Vanilla", null, b -> set.accept(!get.getAsBoolean()));
	}

	/** Reserves a titled card for {@code rows} rows starting at {@code y}; returns the first row's y. */
	private int section(String title, int y, int rows) {
		int height = rows * ROW_HEIGHT + CARD_PAD;
		cards.add(new int[] {contentX(), y, contentWidth(), height});
		cardTitles.add(title);
		return y + CARD_PAD / 2;
	}

	@Override
	protected void renderContentLayer(DrawContext context, int mouseX, int mouseY, float delta) {
		// the page scrolls under the header: everything up to renderOverlayLayer is clipped to the content area
		context.enableScissor(windowX, contentY() - 4, windowX + windowWidth, contentBottom());
		for (int i = 0; i < cards.size(); i++) {
			int[] c = cards.get(i);
			context.drawTextWithShadow(this.textRenderer, net.qrxclient.qrx.client.gui.title.TitleScreenTheme.tileFont(cardTitles.get(i)),
					c[0] + 2, c[1] - 12, QrxStyle.textMuted());
			QrxDraw.fillRounded(context, c[0], c[1], c[2], c[3], QrxStyle.RADIUS_CARD, QrxStyle.card());
			QrxDraw.strokeRounded(context, c[0], c[1], c[2], c[3], QrxStyle.RADIUS_CARD, QrxStyle.border());
		}
	}

	private boolean listeningForMenuKey;

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
		if (listeningForMenuKey) {
			listeningForMenuKey = false;
			if (input.key() != net.qrxclient.qrx.client.util.Keys.ESCAPE) {
				var key = net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(input.key());
				//? if <26.1 {
				net.qrxclient.qrx.client.keybind.MenuKeySync.set(key.getTranslationKey());
				//?} else {
				/*net.qrxclient.qrx.client.keybind.MenuKeySync.set(key.getName());
				*///?}
				status = Text.literal("Saved - the launcher shows the same key.");
			}
			layoutContent();
			return true;
		}
		return super.keyPressed(input);
	}
}

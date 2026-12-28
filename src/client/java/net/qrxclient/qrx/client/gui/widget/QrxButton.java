package net.qrxclient.qrx.client.gui.widget;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.gui.title.TitleScreenTheme;
import net.qrxclient.qrx.client.theme.Theme;
import net.qrxclient.qrx.client.theme.ThemeManager;

import java.util.function.Consumer;

/**
 * Flat, theme-colored button with an animated hover/press response - the
 * mod panel's own widget instead of vanilla's beveled gray button texture.
 */
public class QrxButton extends ClickableWidget {

	private final Consumer<QrxButton> onPress;
	private float hoverProgress;
	private boolean primary;
	private boolean selected;
	private boolean tab;
	private long lastNanos;
	private long pressedAt;

	public QrxButton(int x, int y, int width, int height, Text message, Consumer<QrxButton> onPress) {
		super(x, y, width, height, message);
		this.onPress = onPress;
	}

	public QrxButton primary() {
		this.primary = true;
		return this;
	}

	/** Tints the button as "currently active" (e.g. the selected sidebar category), independent of hover. */
	public QrxButton selected(boolean selected) {
		this.selected = selected;
		return this;
	}

	/** One segment of a tab bar, like the Modules page's category chips: white while it is the chosen one. */
	public QrxButton tab(boolean on) {
		this.tab = true;
		this.selected = on;
		return this;
	}

	@Override
	public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
		if (this.active && this.visible) {
			net.qrxclient.qrx.client.sound.QrxUiSounds.click(1.0f);
			pressedAt = System.nanoTime();
			onPress.accept(this);
		}
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		Theme theme = ThemeManager.active();
		boolean hovered = this.active && isHovered();
		long now = System.nanoTime();
		float dt = QrxStyle.frameDelta(lastNanos, now);
		lastNanos = now;
		hoverProgress = QrxAnim.step(hoverProgress, hovered ? 1f : 0f, dt);

		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		boolean glass = QrxStyle.glass();
		float radius = glass ? Math.min(h / 2f, 10f) : Math.min(QrxStyle.RADIUS_CONTROL, h / 2);   // glass: pills (tall buttons get corners, not a stadium)
		QrxStyle.pushScale(context, x + w / 2f, y + h / 2f, QrxStyle.pressScale(pressedAt));

		// 0.9.7 (launcher look): primary = flat accent; selected (a sidebar entry) = soft accent tint with white text;
		// everything else = graphite with a hairline that brightens on hover.
		if (tab) {
			QrxUi.chip(context, x, y, w, h, getMessage().getString(), selected, hovered);
			QrxStyle.popScale(context);
			return;
		}
		boolean tinted = primary;
		boolean floating = net.qrxclient.qrx.client.gui.title.TitleKit.floating;
		if (floating) {
			// no window under it: the title's glass, the theme colour for the main action and the chosen one
			boolean main = (primary || selected) && this.active;
			QrxDraw.fillRounded(context, x, y, w, h, radius, main ? 0xE0000000 | net.qrxclient.qrx.client.gui.title.TitleKit.accent() & 0xFFFFFF
					: QrxAnim.lerpArgb(net.qrxclient.qrx.client.gui.title.TitleKit.SHEET, 0xD0353844, hoverProgress));
		} else if (primary) {
			// the main action: the theme colour, flat
			int accent = net.qrxclient.qrx.client.gui.title.MenuKit.accent();
			int fill = QrxAnim.lerpArgb(accent, 0xFFFFFFFF, 0.12f * hoverProgress);
			if (!this.active) {
				fill = QrxAnim.lerpArgb(fill, 0xFF000000, 0.5f);
			}
			QrxDraw.fillRounded(context, x, y, w, h, radius, fill);
		} else if (selected && glass) {
			// glass: the selected one is a white pill with dark text (like the R-Shift tabs)
			tinted = true;
			QrxDraw.fillRounded(context, x, y, w, h, radius, QrxAnim.lerpArgb(QrxStyle.accent(), 0xFF000000, 0.08f * hoverProgress));
		} else if (selected) {
			QrxDraw.fillRounded(context, x, y, w, h, radius, QrxUi.withAlpha(theme.accentStart(), 0x33 + Math.round(0x14 * hoverProgress)));
		} else {
			int bg = QrxAnim.lerpArgb(0x14FFFFFF, 0x26FFFFFF, hoverProgress);
			if (!this.active) {
				bg = 0x08FFFFFF;
			}
			QrxDraw.fillRounded(context, x, y, w, h, radius, bg);
		}

		int textColor = primary ? net.qrxclient.qrx.client.gui.title.MenuKit.onAccent() : tinted ? (glass ? net.qrxclient.qrx.client.gui.glass.GlassPrefs.onAccent() : QrxStyle.onAccent()) : selected ? 0xFFFFFFFF : QrxStyle.text();
		if (floating) {
			textColor = (primary || selected) && this.active ? QrxAnim.inkOn(net.qrxclient.qrx.client.gui.title.TitleKit.accent()) : 0xFFFFFFFF;
		}
		if (!this.active) {
			textColor = QrxStyle.textFaint();
		}
		// Long labels are cut with "..." instead of spilling past the button (and the window).
		net.minecraft.text.Text label = QrxUi.trimStyled(getMessage(), w - 8, TitleScreenTheme::bodyFont);
		if (glass) {
			// no shadow on glass (dark text on a white pill would get a smear)
			var tr = MinecraftClient.getInstance().textRenderer;
			net.qrxclient.qrx.client.gui.title.MenuKit.text(context, tr, label, x + (w - net.qrxclient.qrx.client.gui.title.MenuKit.width(tr, label)) / 2, y + (h - 8) / 2, textColor);
		} else {
			context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, label, x + w / 2, y + (h - 8) / 2, textColor);
		}
		QrxStyle.popScale(context);
	}

	private static int lighten(int argb, float amount) {
		return QrxAnim.lerpArgb(argb, 0xFFFFFFFF, amount);
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		builder.put(NarrationPart.TITLE, getMessage());
	}
}

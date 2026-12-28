package net.qrxclient.qrx.client.gui.widget;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.theme.Theme;
import net.qrxclient.qrx.client.theme.ThemeManager;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** A modern pill-shaped on/off switch with an animated sliding knob, used everywhere a module is toggled. */
public final class QrxToggle extends ClickableWidget {

	private static final int TRACK_WIDTH = 28;
	private static final int TRACK_HEIGHT = 15;

	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;
	private float knobProgress;
	private boolean initialized;
	private long lastNanos;
	private float hover;

	/** A full-width settings row: label on the left, switch on the right; the whole row is clickable. */
	public QrxToggle(int x, int y, int width, Text label, BooleanSupplier getter, Consumer<Boolean> setter) {
		super(x, y, width, TRACK_HEIGHT + 6, label);
		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
		boolean newValue = !getter.getAsBoolean();
		setter.accept(newValue);
		net.qrxclient.qrx.client.sound.QrxUiSounds.toggle(newValue);
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		Theme theme = ThemeManager.active();
		boolean on = getter.getAsBoolean();
		long now = System.nanoTime();
		if (!initialized) {
			knobProgress = on ? 1f : 0f;
			initialized = true;
			lastNanos = now;
		}
		float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
		lastNanos = now;
		knobProgress = QrxAnim.step(knobProgress, on ? 1f : 0f, dt);

		hover = QrxAnim.step(hover, isHovered() ? 1f : 0f, dt);
		if (hover > 0.01f && getWidth() > TRACK_WIDTH) {
			QrxDraw.fillRounded(context, getX() - 4, getY(), getWidth() + 8, getHeight(), 6, QrxUi.withAlpha(theme.text(), Math.round(0x0E * hover)));
		}
		if (!getMessage().getString().isEmpty()) {
			context.drawTextWithShadow(MinecraftClient.getInstance().textRenderer,
					QrxUi.trimStyled(getMessage(), getWidth() - TRACK_WIDTH - 12, t -> t),
					getX(), getY() + (getHeight() - 8) / 2, theme.text());
		}
		drawSwitch(context, getX() + getWidth() - TRACK_WIDTH, getY() + (getHeight() - TRACK_HEIGHT) / 2f, TRACK_WIDTH, TRACK_HEIGHT, knobProgress, hover);
	}

	/** The shared switch (also used inside module tiles), like the R-Shift menu's: white with a dark knob when on. */
	public static void drawSwitch(DrawContext context, float x, float y, float width, float height, float progress, float hover) {
		float p = Math.max(0f, Math.min(1f, progress));
		float h = Math.max(8f, Math.min(height, 11f));
		float w = Math.min(width, h * 1.8f);
		float left = x + width - w;
		float top = y + (height - h) / 2f;
		int off = QrxAnim.lerpArgb(0x24FFFFFF, 0x38FFFFFF, hover);
		QrxDraw.fillRounded(context, left, top, w, h, h / 2f, QrxAnim.lerpArgb(off, 0xFFF5F6F9, p));
		float knob = h - 4f;
		QrxDraw.fillRounded(context, left + 2f + (w - h) * p, top + 2f, knob, knob, knob / 2f, QrxAnim.lerpArgb(0xFFB9BAC0, 0xFF141416, p));
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		builder.put(NarrationPart.TITLE, getMessage());
		builder.put(NarrationPart.HINT, getter.getAsBoolean() ? "on" : "off");
	}
}

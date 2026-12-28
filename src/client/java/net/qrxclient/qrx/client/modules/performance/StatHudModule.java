package net.qrxclient.qrx.client.modules.performance;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.qrxclient.qrx.client.hud.HudLook;
import net.qrxclient.qrx.client.hud.HudModule;
import net.qrxclient.qrx.client.hud.HudPosition;
import net.qrxclient.qrx.client.hud.LiveStatCard;
import net.qrxclient.qrx.client.hud.Plated;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.SafetyTag;

import java.util.List;

/** A figure shown either as one line of text or as the live graph card. */
abstract class StatHudModule extends AbstractModule implements HudModule, Plated, Configurable {

	private static final List<String> STYLES = List.of("Text", "Live Graph");
	private final HudPosition position;
	protected final LiveStatCard card = new LiveStatCard();
	private String style = "Text";

	StatHudModule(String id, String name, String description, float x, float y) {
		super(id, name, description, ModuleCategory.PERFORMANCE, SafetyTag.ALWAYS_SAFE, false);
		position = new HudPosition(x, y);
	}

	/** The line of the Text style. */
	abstract String text();

	/** The widest that line usually gets, so the plate does not jump. */
	abstract String widest();

	abstract void graph(DrawContext context, int x, int y);

	abstract void sample();

	@Override
	public HudPosition position() {
		return position;
	}

	@Override
	public void render(DrawContext context, int x, int y, float tickDelta) {
		sample();
		if (live()) {
			graph(context, x, y);
		} else {
			HudLook.draw(context, text(), x, y, 0xFFFFFFFF);
		}
	}

	@Override
	public int width() {
		return live() ? LiveStatCard.WIDTH : Math.max(HudLook.measure(widest()), HudLook.measure(text()));
	}

	@Override
	public int height() {
		return live() ? LiveStatCard.HEIGHT : MinecraftClient.getInstance().textRenderer.fontHeight;
	}

	@Override
	public boolean wantsPlate() {
		return !live();
	}

	private boolean live() {
		return style.equals("Live Graph");
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(new ConfigField.ChoiceField("Style", STYLES, () -> style, v -> style = STYLES.contains(v) ? v : "Text"));
	}
}

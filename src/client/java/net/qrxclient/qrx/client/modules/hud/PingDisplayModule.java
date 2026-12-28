package net.qrxclient.qrx.client.modules.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.qrxclient.qrx.client.hud.HudModule;
import net.qrxclient.qrx.client.hud.HudPosition;
import net.qrxclient.qrx.client.hud.HudLook;
import net.qrxclient.qrx.client.hud.LivePingCard;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.SafetyTag;

import java.util.List;

/** Shows round-trip latency to the server, same value vanilla shows next to your name in the tab list. */
public final class PingDisplayModule extends AbstractModule implements HudModule, Configurable {

	private static final List<String> STYLES = List.of("Classic", "Live Graph");
	private String style = "Classic";

	// Stacked just under Clock (also bottom-right by default) rather than
	// top-right, which Scoreboard (also on by default) owns and can grow
	// tall into.
	private final HudPosition position = new HudPosition(0.01f, 0.05f);

	public PingDisplayModule() {
		super("ping-display", "Ping Display", "Shows your connection latency to the server.",
				ModuleCategory.HUD, SafetyTag.ALWAYS_SAFE, true);
	}

	@Override
	public HudPosition position() {
		return position;
	}

	@Override
	public void render(DrawContext context, int x, int y, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayNetworkHandler handler = client.getNetworkHandler();
		if (client.player == null || handler == null) {
			return;
		}
		PlayerListEntry entry = handler.getPlayerListEntry(client.player.getUuid());
		// QRX_'s own measurement (OwnPing) - the server's number for you is often fake or seconds old.
		int measured = net.qrxclient.qrx.client.util.OwnPing.ms();
		int listed = entry != null ? entry.getLatency() : 0;
		// Without an answer yet, a listed 0-1 ms on a real server is a placeholder: show "-" rather than fake it.
		int ping = measured >= 0 ? measured
				: listed > 1 || net.qrxclient.qrx.client.util.ClientCompat.isSingleplayer() ? listed : -1;
		String shown = ping < 0 ? "-" : String.valueOf(ping);
		if (live()) {
			LivePingCard.draw(context, x, y, ping);
			return;
		}
		if (HudLook.on()) {
			HudLook.stat(context, x, y, shown, "ms", ping < 80 ? 0xFF6FE39A : ping < 160 ? 0xFFFFD56A : 0xFFFF7A7E);
			return;
		}
		net.qrxclient.qrx.client.hud.HudLook.draw(context, shown + " ms", x, y, 0xFFFFFFFF);
	}

	@Override
	public int width() {
		return live() ? LivePingCard.WIDTH : HudLook.on() ? HudLook.statWidth("000", "ms") : net.qrxclient.qrx.client.hud.HudLook.measure("0000 ms");
	}

	@Override
	public int height() {
		return live() ? LivePingCard.HEIGHT : HudLook.on() ? HudLook.statHeight() : MinecraftClient.getInstance().textRenderer.fontHeight;
	}

	private boolean live() {
		return style.equals("Live Graph");
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(new ConfigField.ChoiceField("Style", STYLES, () -> style, v -> style = STYLES.contains(v) ? v : "Classic"));
	}
}

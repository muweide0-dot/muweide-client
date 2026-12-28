package net.qrxclient.qrx.client.modules.pvp;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.qrxclient.qrx.client.gui.widget.QrxDraw;
import net.qrxclient.qrx.client.hud.HudModule;
import net.qrxclient.qrx.client.hud.HudPosition;
import net.qrxclient.qrx.client.pvp.PvpCompat;
import net.qrxclient.qrx.client.util.ClientCompat;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.SafetyTag;

import java.util.List;

/** Arrows you're carrying (normal, spectral and tipped), with the arrow icon - optionally only while holding a bow. */
public final class ArrowCounterModule extends AbstractModule implements HudModule, Configurable {

	private final HudPosition position = new HudPosition(0.72f, 0.86f);
	private boolean onlyWithBow = false;
	private boolean showBackground = false;

	public ArrowCounterModule() {
		super("arrow-counter", "Arrow Counter", "Shows how many arrows you have left.", ModuleCategory.PVP, SafetyTag.ALWAYS_SAFE, false);
	}

	@Override
	public HudPosition position() {
		return position;
	}

	@Override
	public void render(DrawContext context, int x, int y, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		var player = PvpCompat.localPlayer();
		if (player == null) {
			return;
		}
		boolean editing = net.qrxclient.qrx.client.hud.HudSample.active();
		if (onlyWithBow && !editing && !PvpCompat.isBow(PvpCompat.mainHand(player)) && !PvpCompat.isBow(PvpCompat.offHand(player))) {
			return;
		}
		int count = 0;
		ItemStack icon = null;
		for (ItemStack stack : ClientCompat.inventoryStacks()) {
			String id = stack.isEmpty() ? "" : PvpCompat.itemId(stack);
			if (id.equals("minecraft:arrow") || id.equals("minecraft:spectral_arrow") || id.equals("minecraft:tipped_arrow")) {
				count += stack.getCount();
				if (icon == null) {
					icon = stack;
				}
			}
		}
		if (icon == null) {
			icon = PvpCompat.itemStack("minecraft:arrow");
		}
		if (showBackground || net.qrxclient.qrx.client.hud.HudLook.hasBackground()) {
			net.qrxclient.qrx.client.hud.HudLook.box(context, x, y, width(), 22, 6);
		}
		String label = String.valueOf(count);
		int color = count == 0 ? 0xFFFF5555 : count < 16 ? 0xFFFFC53D : 0xFFFFFFFF;
		// icon and number centred as one group, so both sides of the plate keep the same room
		int left = x + (width() - 19 - net.qrxclient.qrx.client.hud.HudLook.measure(label)) / 2;
		context.drawItemWithoutEntity(icon, left, y + 3);
		net.qrxclient.qrx.client.hud.HudLook.draw(context, label, left + 19, y + 7, color);
	}

	@Override
	public int width() {
		return 42;
	}

	@Override
	public int height() {
		return 22;
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(
				new ConfigField.ToggleField("Only While Holding A Bow", () -> onlyWithBow, v -> onlyWithBow = v),
				new ConfigField.ToggleField("Show Background", () -> showBackground, v -> showBackground = v));
	}
}

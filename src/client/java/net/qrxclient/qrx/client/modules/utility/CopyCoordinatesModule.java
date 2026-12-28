package net.qrxclient.qrx.client.modules.utility;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.qrxclient.qrx.client.keybind.KeybindConfig;
import net.qrxclient.qrx.client.keybind.QrxKeybinds;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.SafetyTag;
import net.qrxclient.qrx.client.util.ModuleProfiler;

import java.util.List;

/** Copies your current coordinates to the system clipboard with one keypress - for sharing a location, marking a build site, etc. */
public final class CopyCoordinatesModule extends AbstractModule implements Configurable {

	public static final KeyBinding COPY_COORDS_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.qrx-client.copy_coordinates", InputUtil.Type.KEYSYM, net.qrxclient.qrx.client.util.Keys.UNKNOWN, QrxKeybinds.CATEGORY));

	public CopyCoordinatesModule() {
		super("copy-coordinates", "Copy Coordinates", "Copies your current X/Y/Z to the clipboard with one keypress.",
				ModuleCategory.QOL, SafetyTag.ALWAYS_SAFE, false);
		ClientTickEvents.END_CLIENT_TICK.register(client ->
				ModuleProfiler.time(id(), ModuleProfiler.Phase.TICK, () -> onTick(client)));
	}

	private void onTick(MinecraftClient client) {
		if (!isEnabled() || client.player == null) {
			return;
		}
		var player = client.player;
		while (COPY_COORDS_KEY.wasPressed()) {
			String text = String.format("%.1f, %.1f, %.1f", player.getX(), player.getY(), player.getZ());
			client.keyboard.setClipboard(text);
			player.sendMessage(net.minecraft.text.Text.literal("Copied: " + text), true);
		}
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(KeybindConfig.field("Copy Key", COPY_COORDS_KEY));
	}
}

package net.qrxclient.qrx.client.modules.servertools;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.qrxclient.qrx.client.gui.LogViewerScreen;
import net.qrxclient.qrx.client.keybind.KeybindConfig;
import net.qrxclient.qrx.client.keybind.QrxKeybinds;
import net.qrxclient.qrx.client.util.LogCapture;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.SafetyTag;
import net.qrxclient.qrx.client.util.ModuleProfiler;

import java.util.List;

/**
 * In-game log viewer with filters and exportable session logs, for debugging
 * plugin interactions live (design spec section 6.3). Reads only this
 * client's own log output - never anything from the server.
 */
public final class ClientLogViewerModule extends AbstractModule implements Configurable {

	public static final KeyBinding OPEN_LOG_VIEWER = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.qrx-client.open_log_viewer", InputUtil.Type.KEYSYM, net.qrxclient.qrx.client.util.Keys.F10, QrxKeybinds.CATEGORY));

	public ClientLogViewerModule() {
		super("client-log-viewer", "Client Log Viewer",
				"In-game log viewer with a text filter and one-click session export.",
				ModuleCategory.SERVER_TOOLS, SafetyTag.ALWAYS_SAFE, false);
		LogCapture.install();
		ClientTickEvents.END_CLIENT_TICK.register(client ->
				ModuleProfiler.time(id(), ModuleProfiler.Phase.TICK, () -> onTick(client)));
	}

	private void onTick(MinecraftClient client) {
		if (!isEnabled()) {
			return;
		}
		while (OPEN_LOG_VIEWER.wasPressed()) {
			//? if <26.1 {
			if (client.currentScreen == null) {
			//?} else if <26.2 {
			/*if (client.screen == null) {
			*///?} else {
			/*if (client.gui.screen() == null) {
			*///?}
				client.setScreen(new LogViewerScreen(null));
			}
		}
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(KeybindConfig.field("Open Viewer Key", OPEN_LOG_VIEWER));
	}
}

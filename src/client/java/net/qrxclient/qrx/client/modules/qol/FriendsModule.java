package net.qrxclient.qrx.client.modules.qol;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.qrxclient.qrx.client.gui.FriendsScreen;
import net.qrxclient.qrx.client.keybind.KeybindConfig;
import net.qrxclient.qrx.client.keybind.QrxKeybinds;
import net.qrxclient.qrx.client.network.SocialClient;
import net.qrxclient.qrx.client.social.NotificationOverlay;
import net.qrxclient.qrx.client.social.SocialSettings;
import net.qrxclient.qrx.client.util.ClientCompat;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.SafetyTag;

import java.util.List;

/**
 * Friends &amp; messaging in game: the Friends key (default O) opens the friends menu - or, while a
 * popup is showing, whatever that popup is about - and this reports where you're playing to your
 * friends (unless you chose "appear offline", which the server enforces). Needs QRX_ Network.
 */
public final class FriendsModule extends AbstractModule implements Configurable {

	public static final KeyBinding OPEN_FRIENDS = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.qrx-client.open_friends", InputUtil.Type.KEYSYM, net.qrxclient.qrx.client.util.Keys.O, QrxKeybinds.CATEGORY));

	private int tickCounter;

	public FriendsModule() {
		super("friends", "Friends",
				"Friends list, messages and popups. Press O to open it; see where friends are playing.",
				ModuleCategory.QOL, SafetyTag.ALWAYS_SAFE, true);
		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
	}

	private void onTick(MinecraftClient client) {
		if (++tickCounter % 20 == 0) {
			reportPresence(client);
			NotificationOverlay.setHintKey(OPEN_FRIENDS.isUnbound() ? null : OPEN_FRIENDS.getBoundKeyLocalizedText().getString());
		}
		while (OPEN_FRIENDS.wasPressed()) {
			if (!isEnabled()) {
				continue;
			}
			if (ClientCompat.currentScreen() == null) {
				NotificationOverlay.Toast newest = NotificationOverlay.newest();
				if (newest != null) {
					NotificationOverlay.open(newest);
				} else {
					FriendsScreen.open();
				}
			}
		}
	}

	private static void reportPresence(MinecraftClient client) {
		if (client.world == null || client.player == null) {
			SocialClient.reportPresence("menu", null);
		} else if (ClientCompat.isSingleplayer()) {
			SocialClient.reportPresence("singleplayer", ClientCompat.singleplayerWorldName());
		} else if (ClientCompat.isRealm()) {
			SocialClient.reportPresence("realm", ClientCompat.currentServerName());
		} else {
			SocialClient.reportPresence("server", ClientCompat.currentServerAddress());
		}
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(
				new ConfigField.ActionButtonField("Open Friends...", FriendsScreen::open),
				KeybindConfig.field("Open Friends Key", OPEN_FRIENDS),
				new ConfigField.ToggleField("Do Not Disturb (no popups)", SocialSettings::doNotDisturb, SocialSettings::setDoNotDisturb));
	}
}

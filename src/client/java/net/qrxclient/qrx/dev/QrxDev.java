package net.qrxclient.qrx.dev;

import net.qrxclient.qrx.client.addon.QrxAddon;
import net.qrxclient.qrx.module.ModuleRegistry;

/**
 * The features that grew up in the dev build (released with 1.1): pets, World Notes, Storage Memory, QRX_ Bridge,
 * Discord status and the tweak modules. The core calls this before the profile loads, like an add-on. New unreleased
 * features start in src/dev again ({@code ./build-dev.sh}) and move here when they're ready.
 */
public final class QrxDev implements QrxAddon {

	@Override
	public void onQrxInitialize() {
		ModuleRegistry.register(new net.qrxclient.qrx.dev.pets.PetsModule());
		net.qrxclient.qrx.dev.pets.PetRenderer.register();
		ModuleRegistry.register(new net.qrxclient.qrx.dev.christmas.ChristmasModule());
		ModuleRegistry.register(new net.qrxclient.qrx.dev.christmas.ChristmasModule(true));
		net.qrxclient.qrx.dev.christmas.ChristmasRenderer.register();
		net.qrxclient.qrx.dev.christmas.ChristmasPack.register();
		net.qrxclient.qrx.dev.pets.PetsLockerScreen.register();
		net.qrxclient.qrx.dev.shields.ShieldCosmetics.register();
		ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.GlintColorizerModule());
		ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.ItemPhysicsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.BetterTabListModule());
		//? if >=1.21.11 {
		ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.ChatHeadsModule()); // 1.21.10's chat has no per-line hook
		//?}
		ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.BlockBreakProgressModule());
		ModuleRegistry.register(new net.qrxclient.qrx.dev.storage.StorageMemoryModule());
		ModuleRegistry.register(new net.qrxclient.qrx.dev.notes.NotesModule());
		net.qrxclient.qrx.dev.bridge.QrxBridgeClient.init();
		ModuleRegistry.register(new net.qrxclient.qrx.dev.bridge.ServerHudModule());
		ModuleRegistry.register(new net.qrxclient.qrx.dev.discord.DiscordPresenceModule());
		//? if >=1.21.10 && <26.1 {
		ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.ChunkAnimatorModule());
		//?} else if >=26.2 {
		/*ModuleRegistry.register(new net.qrxclient.qrx.dev.tweaks.ChunkAnimatorModule());
		*///?}
	}
}

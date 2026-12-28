package net.qrxclient.legacy.dev;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.entity.living.player.RemoteClientPlayerEntity;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.gen.WorldGeneratorType;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.qrxclient.legacy.QrxLegacy;

import java.util.UUID;

/**
 * Dev only ({@code QRX_LEGACY_TOUR=1} or {@code -Dqrx.legacyTour=true}): opens a flat creative world, takes
 * screenshots of your cloak from behind and of the tab list, then closes the game. Screenshots land in the game's
 * {@code screenshots/} as {@code qrx-tour-*.png}.
 */
public final class LegacyTour {

	public static volatile boolean forceTab;
	private static int ticks;
	private static boolean started;
	private static RemoteClientPlayerEntity victim;

	private LegacyTour() {
	}

	public static boolean enabled() {
		return "1".equals(System.getenv("QRX_LEGACY_TOUR")) || Boolean.getBoolean("qrx.legacyTour");
	}

	public static void install() {
		if (!enabled()) {
			return;
		}
		MinecraftClientEvents.TICK_END.register(LegacyTour::tick);
	}

	private static void tick(Minecraft mc) {
		if (Boolean.getBoolean("qrx.legacyTourClips")) {
			ClipTour.tick(mc);
			return;
		}
		if (Boolean.getBoolean("qrx.legacyTourMap")) {
			MapTour.tick(mc);
			return;
		}
		if (Boolean.getBoolean("qrx.legacyTourSocial")) {
			SocialTour.tick(mc);
			return;
		}
		if (Boolean.getBoolean("qrx.legacyTourMenu")) {
			MenuTour.tick(mc);
			return;
		}
		if (!started) {
			if (mc.screen instanceof TitleScreen) {
				started = true;
				mc.startGame("qrxtour", "qrxtour", new WorldSettings(4242L, WorldSettings.GameMode.CREATIVE, false, false,
						LegacyBench.enabled() ? WorldGeneratorType.DEFAULT : WorldGeneratorType.FLAT));
			}
			return;
		}
		if (mc.player == null || mc.world == null) {
			return;
		}
		ticks++;
		if (LegacyBench.enabled()) {
			LegacyBench.tick(mc, ticks);
			return;
		}
		if (Boolean.getBoolean("qrx.legacyTourHud")) {
			hud(mc);
			return;
		}
		if (ticks == 60) {
			mc.options.perspective = 1;
			mc.player.yaw = 0;
			mc.player.pitch = 10;
		}
		if (ticks == 140) {
			shot(mc, "cape");
		}
		if (ticks == 150) {
			mc.options.perspective = 0;
			forceTab = true;
		}
		if (ticks == 170) {
			shot(mc, "tab");
		}
		if (ticks == 181) {
			// kill effects, five blocks ahead (-Dqrx.legacyTourKillFx=a,b)
			mc.options.perspective = 0;
			forceTab = false;
			mc.player.pitch = 5;
		}
		String[] effects = System.getProperty("qrx.legacyTourKillFx", "").split(",");
		int slot = (ticks - 190) / 60;
		if (ticks >= 190 && slot < effects.length && !effects[0].isEmpty()) {
			int step = (ticks - 190) % 60;
			if (step == 0) {
				net.qrxclient.legacy.cosmetics.LegacyKillFx.play(mc, effects[slot], mc.player.x, mc.player.y, mc.player.z + 6);
			}
			if (step == 18) {
				shot(mc, "killfx-" + effects[slot]);
			}
			return;
		}
		if (Boolean.getBoolean("qrx.legacyTourKillTest")) {
			// the real trigger path: a stand-in player is hit, dies, and your equipped effect has to play there
			if (ticks == 190) {
				victim = new RemoteClientPlayerEntity(mc.world, new GameProfile(UUID.randomUUID(), "TourVictim"));
				victim.setPosition(mc.player.x, mc.player.y, mc.player.z + 6);
				mc.world.addEntity(victim);
			} else if (ticks == 200) {
				mc.interactionManager.attackEntity(mc.player, victim);
			} else if (ticks == 210) {
				victim.setHealth(0f);
			} else if (ticks == 240) {
				shot(mc, "killfx-real");
			}
			if (ticks < 245) {
				return;
			}
		}
		if (ticks >= (effects[0].isEmpty() ? 182 : 200 + 60 * effects.length)) {
			QrxLegacy.LOGGER.info("QRX_ tour done");
			mc.stop();
		}
	}

	/** -Dqrx.legacyTourHud=true: the HUD on its own, with cards, and in the editor. */
	private static void hud(Minecraft mc) {
		var found = (java.util.function.Function<String, net.qrxclient.legacy.feature.LegacyModule>) net.qrxclient.legacy.feature.Modules::find;
		if (ticks == 20) {
			for (String id : new String[] {"hud-style", "fps-counter", "ping-display", "coordinates", "clock", "keystrokes", "armor-durability",
					"memory-monitor", "arrow-counter", "direction-hud", "combo-counter"}) {
				found.apply(id).setEnabled(true);
			}
			mc.player.inventory.armor[3] = new net.minecraft.item.ItemStack(net.minecraft.item.Items.DIAMOND_HELMET);
			mc.player.inventory.armor[2] = new net.minecraft.item.ItemStack(net.minecraft.item.Items.IRON_CHESTPLATE);
		}
		if (ticks == 80) {
			shot(mc, "hud-single");
			net.qrxclient.legacy.feature.HudCards.join(found.apply("fps-counter"), found.apply("ping-display"), false, false);
			net.qrxclient.legacy.feature.HudCards.join(found.apply("fps-counter"), found.apply("coordinates"), false, false);
			net.qrxclient.legacy.feature.HudCards.join(found.apply("clock"), found.apply("combo-counter"), true, false);
		}
		if (ticks == 140) {
			shot(mc, "hud-cards");
			mc.openScreen(new net.qrxclient.legacy.menu.DrawerScreen());
		}
		if (ticks == 200) {
			shot(mc, "hud-editor");
		}
		if (ticks == 210) {
			QrxLegacy.LOGGER.info("QRX_ tour done");
			mc.stop();
		}
	}

	static void shot(Minecraft mc, String name) {
		Screenshot.take(mc.gameDir, "qrx-tour-" + name + ".png", mc.width, mc.height, mc.getRenderTarget());
		QrxLegacy.LOGGER.info("QRX_ tour screenshot {}", name);
	}
}

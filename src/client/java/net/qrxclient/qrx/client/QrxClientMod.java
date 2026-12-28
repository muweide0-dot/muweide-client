package net.qrxclient.qrx.client;

import net.fabricmc.api.ClientModInitializer;
import net.qrxclient.qrx.QrxClient;
import net.qrxclient.qrx.client.hud.HudManager;
import net.qrxclient.qrx.client.keybind.QrxKeybinds;
import net.qrxclient.qrx.client.cosmetics.render.CapeFeatureRenderer;
import net.qrxclient.qrx.client.devtools.AnticheatTestController;
import net.qrxclient.qrx.client.modules.cosmetics.CapeCosmeticsModule;
import net.qrxclient.qrx.client.modules.cosmetics.KillEffectsModule;
import net.qrxclient.qrx.client.modules.debug.KeybindConflictCheckerModule;
import net.qrxclient.qrx.client.modules.debug.LookingAtInspectorModule;
import net.qrxclient.qrx.client.modules.debug.ModuleProfilerOverlayModule;
import net.qrxclient.qrx.client.modules.debug.ResourceReloadHotkeyModule;
import net.qrxclient.qrx.client.modules.hud.ActionBarLogModule;
import net.qrxclient.qrx.client.modules.hud.ArmorDurabilityModule;
import net.qrxclient.qrx.client.modules.hud.ClockModule;
import net.qrxclient.qrx.client.modules.hud.CoordinatesModule;
import net.qrxclient.qrx.client.modules.hud.FpsCounterModule;
import net.qrxclient.qrx.client.modules.hud.HeldItemModule;
import net.qrxclient.qrx.client.modules.hud.KeystrokesModule;
import net.qrxclient.qrx.client.modules.hud.MinimapModule;
import net.qrxclient.qrx.client.modules.hud.MouseButtonsModule;
import net.qrxclient.qrx.client.modules.hud.PingDisplayModule;
import net.qrxclient.qrx.client.modules.hud.PotionTimersModule;
import net.qrxclient.qrx.client.modules.hud.ScoreboardHudModule;
import net.qrxclient.qrx.client.modules.hud.SessionStatsModule;
import net.qrxclient.qrx.client.modules.hud.WaypointsModule;
import net.qrxclient.qrx.client.modules.performance.FovModule;
import net.qrxclient.qrx.client.modules.performance.FrameTimeGraphModule;
import net.qrxclient.qrx.client.modules.performance.FullBrightModule;
import net.qrxclient.qrx.client.modules.performance.GpuUtilizationModule;
import net.qrxclient.qrx.client.modules.performance.InputSamplerModule;
import net.qrxclient.qrx.client.modules.performance.MemoryMonitorModule;
import net.qrxclient.qrx.client.modules.performance.ParticleLimiterModule;
import net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule;
import net.qrxclient.qrx.client.modules.rendering.MotionBlurModule;
import net.qrxclient.qrx.client.modules.performance.RenderCullingModule;
import net.qrxclient.qrx.client.modules.qol.CustomCrosshairModule;
import net.qrxclient.qrx.client.modules.qol.FreeLookModule;
import net.qrxclient.qrx.client.modules.qol.NickHiderModule;
import net.qrxclient.qrx.client.modules.qol.SmallCapsModule;
import net.qrxclient.qrx.client.modules.qol.ToggleSneakModule;
import net.qrxclient.qrx.client.modules.qol.ToggleSprintModule;
import net.qrxclient.qrx.client.modules.qol.ZoomModule;
import net.qrxclient.qrx.client.modules.queue.BackgroundQueueModule;
import net.qrxclient.qrx.client.modules.rendering.BlockOutlineModule;
import net.qrxclient.qrx.client.modules.rendering.TimeWeatherFogModule;
import net.qrxclient.qrx.client.modules.rendering.TntTimerModule;
import net.qrxclient.qrx.client.modules.servertools.ChunkBorderOverlayModule;
import net.qrxclient.qrx.client.modules.servertools.ChunkLoadProfilerModule;
import net.qrxclient.qrx.client.modules.servertools.ClientLogViewerModule;
import net.qrxclient.qrx.client.modules.servertools.EntityCountOverlayModule;
import net.qrxclient.qrx.client.modules.servertools.HitboxVisualizerModule;
import net.qrxclient.qrx.client.modules.servertools.LightLevelOverlayModule;
import net.qrxclient.qrx.client.modules.servertools.PacketTrafficMonitorModule;
import net.qrxclient.qrx.client.modules.servertools.ParticleDebugOverlayModule;
import net.qrxclient.qrx.client.modules.servertools.TpsTickGraphModule;
import net.qrxclient.qrx.client.modules.servertools.WorldBorderVisualizerModule;
import net.qrxclient.qrx.client.modules.utility.AutoReconnectModule;
import net.qrxclient.qrx.client.modules.utility.CommandKeybindsModule;
import net.qrxclient.qrx.client.modules.utility.CopyCoordinatesModule;
import net.qrxclient.qrx.client.modules.utility.SessionAutoFixerModule;
import net.qrxclient.qrx.client.modules.utility.QrxNetworkModule;
import net.qrxclient.qrx.module.ModuleRegistry;

/** Client-only entrypoint: registers every built-in module, the keybind and the HUD renderer. */
public final class QrxClientMod implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		// Instant Play: a waiting (hidden) game watches for the launcher's signal to show its window.
		net.qrxclient.qrx.client.util.ParkedGame.init();
		// Cosmetics are per Minecraft account: the QRX_ launcher says which (-Dqrx.account), other launchers via --uuid.
		if (net.qrxclient.qrx.config.QrxPaths.account() == null) {
			String[] args = net.fabricmc.loader.api.FabricLoader.getInstance().getLaunchArguments(false);
			for (int i = 0; i + 1 < args.length; i++) {
				if ("--uuid".equals(args[i])) {
					net.qrxclient.qrx.config.QrxPaths.setAccount(args[i + 1]);
				}
			}
		}
		// A Cloud Sync restore waiting for this start goes in before anything reads its settings.
		net.qrxclient.qrx.client.cloud.CloudSync.applyPendingAtStartup();
		net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.checkForNewProfile(); // before anything writes options.txt
		// 26.2+: Vulkan is the default on dedicated GPUs (VulkanDefault*Mixin); here only a forced OpenGL is given back.
		net.qrxclient.qrx.client.modules.performance.AutoVulkan.beforeOptionsLoad();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(
				client -> net.qrxclient.qrx.client.modules.performance.AutoVulkan.onStarted());
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.modules.performance.MobTickCache.tick());
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				net.qrxclient.qrx.client.report.SpikeRecorder::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.cloud.CloudSync.tick());
		// the place behind the title screen (26.2): remembers your best recent spot while you play
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.lobby.Lobby.tick());
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				net.qrxclient.qrx.client.devtools.StartupTimer::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.cosmetics.LockerFileSync.tick());
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.report.BugReporter.snapshotTick());
		// the QRX_ team's questions about this player's bug reports (toast -> answer window)
		// Offline ("cracked") accounts: modules stay off (checked now, then every two seconds).
		net.qrxclient.qrx.client.network.AccountCheck.evaluate();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.network.AccountCheck.tick());
		net.qrxclient.qrx.client.report.ReportQuestions.start();
		net.qrxclient.qrx.client.util.TextureMemory.init();
		// QRX_'s own GPU pipelines compile while the world loads, not at the first own name tag / cosmetic
		boolean[] pipelinesWarm = {false};
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				pipelinesWarm[0] = false;
			} else if (!pipelinesWarm[0]) {
				pipelinesWarm[0] = true;
				net.qrxclient.qrx.client.modules.performance.GpuTextMeshes.warm();
				net.qrxclient.qrx.client.cosmetics.render.GpuCosmetics.warm();
			}
		});
		// AWT windows left open (a file picker, a folder opener - QRX_'s or another mod's) keep AWT's non-daemon threads alive
		// after the game ends, so Java can't exit and Minecraft's shutdown watchdog writes a "crash" (reports 2026-11-28:
		// AWT-EventQueue-0 / AWT-Shutdown still running). Closing them lets AWT shut itself down.
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			try {
				if (!java.awt.GraphicsEnvironment.isHeadless()) {
					for (java.awt.Window window : java.awt.Window.getWindows()) {
						window.dispose();
					}
				}
			} catch (Throwable ignored) {
				// no AWT here
			}
		});
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(
				client -> {
					net.qrxclient.qrx.client.cloud.CloudSync.onStop();
					net.qrxclient.qrx.profile.QrxProfileManager.flushPending();
				});
		// The launcher's Stop / Relaunch asks the game to close instead of killing it (saves the world).
		net.qrxclient.qrx.client.util.CloseRequest.register();
		// QRX_ party voice: join a party and you're in voice (encrypted, through the QRX_ relay).
		net.qrxclient.qrx.client.voice.VoiceGame.init();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(
				client -> net.qrxclient.qrx.client.voice.VoiceChat.shutdown());
		// Your real ping (tab list row, Ping HUD) - servers often send fake per-player pings.
		net.qrxclient.qrx.client.util.OwnPing.register();
		// Before any profile loads: saved keybinds convert between GLFW (<26.3) and SDL (26.3+) codes.
		net.qrxclient.qrx.profile.ModuleStateStore.currentKeyFormat = net.qrxclient.qrx.client.util.Keys.format();
		net.qrxclient.qrx.profile.ModuleStateStore.keyConverter = net.qrxclient.qrx.client.util.Keys::convert;
		//? if <1.21.11 {
		/*net.qrxclient.qrx.client.render.gizmo.GizmoDrawing.init();
		*///?}
		// QRX_ is the mod list: mods' Mod Menu settings screens load without Mod Menu installed.
		net.qrxclient.qrx.client.mods.ModMenuApiShim.install();
		registerModules();
		loadAddons();
		HudManager.register();
		net.qrxclient.qrx.client.sound.QrxUiSounds.register();
		QrxKeybinds.register();
		net.qrxclient.qrx.client.keybind.MenuKeySync.register();
		net.qrxclient.qrx.client.util.ClassWarmup.register();
		net.qrxclient.qrx.client.util.MemoryTrim.register();
		net.qrxclient.qrx.client.devtools.SkyboxSmoke.register();
		net.qrxclient.qrx.client.devtools.DrawerTour.register();
		net.qrxclient.qrx.client.devtools.UiShots.register();
		net.qrxclient.qrx.client.devtools.ContentShots.register();
		net.qrxclient.qrx.client.devtools.IntroShots.register();
		net.qrxclient.qrx.client.devtools.DrawerBench.register();
		net.qrxclient.qrx.client.devtools.FullBrightTest.register();
		net.qrxclient.qrx.client.devtools.PortSmoke.register();
		net.qrxclient.qrx.client.devtools.LockerSmoke.register();
		net.qrxclient.qrx.client.devtools.TierTagTest.register();
		net.qrxclient.qrx.client.util.PerfTelemetry.register();
		net.qrxclient.qrx.client.util.FontWarmup.register();
		net.qrxclient.qrx.client.util.StuckButtons.register();
		net.qrxclient.qrx.client.report.FreezeWatchdog.register();
		net.qrxclient.qrx.client.report.SessionEvents.register();
		net.qrxclient.qrx.client.util.MemoryStatsRecorder.start();
		CapeFeatureRenderer.register();
		net.qrxclient.qrx.client.cosmetics.render.WingsFeatureRenderer.register();
		net.qrxclient.qrx.client.cosmetics.render.WearFeatureRenderer.register();
		net.qrxclient.qrx.client.cosmetics.render.AuraFeatureRenderer.register();
		net.qrxclient.qrx.client.cosmetics.render.EmoteFxRenderer.register();
		net.qrxclient.qrx.client.cosmetics.render.KillFxRenderer.register();
		net.qrxclient.qrx.client.network.RewardsReporter.register();
		registerSocialOverlay();
		net.qrxclient.qrx.client.social.PartyFollow.register();
		net.qrxclient.qrx.client.social.PartyVoice.register();
		net.qrxclient.qrx.client.social.PartyCommand.register();
		net.qrxclient.qrx.client.social.QrxCommands.register();
		net.qrxclient.qrx.client.gui.title.LastServer.register();
		net.qrxclient.qrx.client.util.ObfuscatedWarmup.register();
		net.qrxclient.qrx.client.stats.PlayTimeDays.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> {
					net.qrxclient.qrx.client.cosmetics.AnimatedCapeAsset.tickAll();
					net.qrxclient.qrx.client.cosmetics.GazeCapes.tick();
					net.qrxclient.qrx.client.cosmetics.SnowGlobeCapes.tick();
				});
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				net.qrxclient.qrx.client.gui.RemoteTextureLoader::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				net.qrxclient.qrx.client.util.HeapPressureGuard::tick);
		// PvP trackers and Anti Farm Lag (each does nothing while its modules are off).
		net.qrxclient.qrx.client.pvp.CombatTracker.register();
		net.qrxclient.qrx.client.pvp.FightTracker.register();
		net.qrxclient.qrx.client.clips.AutoClips.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.hosting.WorldHosting.tickPending());
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
				(handler, client) -> net.qrxclient.qrx.client.hosting.WorldHosting.onWorldLeft());
		net.qrxclient.qrx.client.serverpacks.GameSession.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(
				client -> net.qrxclient.qrx.client.modules.pvp.OldAnimationsModule.tick());
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
			net.qrxclient.qrx.client.pvp.CombatTracker.tick();
			net.qrxclient.qrx.client.pvp.FightTracker.tick();
			net.qrxclient.qrx.client.serverpacks.GameSession.get().tick(net.qrxclient.qrx.client.modules.hud.ServerOverlaysModule.active());
			net.qrxclient.qrx.client.pvp.EnemyTracker.tick();
			net.qrxclient.qrx.client.pvp.TotemPopTracker.tick();
			net.qrxclient.qrx.client.modules.performance.AntiFarmLagModule.tickAll();
			net.qrxclient.qrx.client.modules.pvp.HitColorModule.tickAll();
			net.qrxclient.qrx.client.modules.debug.BetterF3Module.tickShortcuts();
			net.qrxclient.qrx.client.modules.pvp.DamageNumbersModule.tickAll();
			net.qrxclient.qrx.client.pvp.ServerHealth.tick();
			net.qrxclient.qrx.client.worldmap.PartyLocator.tick();
			net.qrxclient.qrx.client.social.PartyFollow.tick();
			net.qrxclient.qrx.client.social.PartyVoice.tick();
		});
		net.qrxclient.qrx.client.profile.QrxProfileStore.loadActiveDeferred();
		// shader packs: this profile's pack from Video Settings > Shader Packs (or none), after the module profile above
		net.qrxclient.qrx.client.gui.shaders.ShaderPackSelection.restoreOnFirstTick();
		// Previously only loaded lazily the first time the Crosshair select
		// screen was opened, so the persisted "equipped" crosshair never
		// actually rendered on a fresh launch - CustomCrosshairModule reads
		// CrosshairManager.equipped() every frame, which stayed null until
		// then, until the user opened that screen (which happened to load
		// it) at least once.
		net.qrxclient.qrx.client.crosshair.CrosshairManager.loadLibrary();
		ModuleRegistry.exportManifest();
		AnticheatTestController.initIfEnabled();
		net.qrxclient.qrx.client.devtools.ScreenshotTour.initIfRequested();
		//? if >=26.2 {
		/*net.qrxclient.qrx.client.devtools.TitleShots.initIfRequested();
		*///?}
		net.qrxclient.qrx.client.devtools.CosmeticsBench.register();
		net.qrxclient.qrx.client.devtools.CrowdBench.register();
		net.qrxclient.qrx.client.devtools.SpawnBench.register();
		net.qrxclient.qrx.client.devtools.BenchScene.register();
		net.qrxclient.qrx.client.devtools.ParticleBench.register();
		net.qrxclient.qrx.client.devtools.ShaderBench.register();
		net.qrxclient.qrx.client.devtools.ServerBench.register();
		net.qrxclient.qrx.client.devtools.MoveBench.register();
		net.qrxclient.qrx.client.devtools.SparkBench.register();
		net.qrxclient.qrx.client.devtools.ModuleABBench.register();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
				net.qrxclient.qrx.client.modules.performance.HudCacheTuner::tick);
		net.qrxclient.qrx.client.devtools.FarmBench.register();
		net.qrxclient.qrx.client.devtools.ItemBench.register();
		net.qrxclient.qrx.client.devtools.QuitBench.register();
		net.qrxclient.qrx.client.devtools.FontBench.register();
		QrxClient.LOGGER.info("QRX_ Client ready ({} modules registered)", ModuleRegistry.all().size());
	}

	/**
	 * Runs every installed add-on (see {@link net.qrxclient.qrx.client.addon.QrxAddon}) - e.g.
	 * the optional "QRX_ Client Addons" jar with the experimental modules. Before the profile loads,
	 * so their saved state restores like any built-in module's. One broken add-on is logged and
	 * skipped rather than taking the client down with it.
	 */
	private void loadAddons() {
		// The features that started in the dev build (pets, notes, storage, bridge...) register here, like an add-on.
		try {
			Class.forName("net.qrxclient.qrx.dev.QrxDev").asSubclass(net.qrxclient.qrx.client.addon.QrxAddon.class)
					.getDeclaredConstructor().newInstance().onQrxInitialize();
			QrxClient.LOGGER.info("Loaded the QRX_ Client feature modules");
		} catch (ClassNotFoundException missing) {
			// not packed (a stripped-down build)
		} catch (Throwable t) {
			QrxClient.LOGGER.error("QRX_ Client feature modules failed to initialize", t);
		}
		// Dev builds only (src/dev): features that aren't released yet.
		try {
			Class.forName("net.qrxclient.qrx.preview.QrxPreview").asSubclass(net.qrxclient.qrx.client.addon.QrxAddon.class)
					.getDeclaredConstructor().newInstance().onQrxInitialize();
			QrxClient.LOGGER.info("Loaded the guide, menu and interface sound features");
		} catch (ClassNotFoundException missing) {
			// a release build
		} catch (Throwable t) {
			QrxClient.LOGGER.error("Preview features failed to initialize", t);
		}
		for (var container : net.fabricmc.loader.api.FabricLoader.getInstance()
				.getEntrypointContainers(net.qrxclient.qrx.client.addon.QrxAddon.ENTRYPOINT, net.qrxclient.qrx.client.addon.QrxAddon.class)) {
			try {
				container.getEntrypoint().onQrxInitialize();
				QrxClient.LOGGER.info("Loaded QRX_ add-on {}", container.getProvider().getMetadata().getId());
			} catch (Throwable t) {
				QrxClient.LOGGER.error("QRX_ add-on {} failed to initialize", container.getProvider().getMetadata().getId(), t);
			}
		}
	}

	/**
	 * Friend popups: drawn on the HUD while playing (see HudManager) and on top of every screen,
	 * where the mouse is free so they can be clicked - a click that lands on a popup is consumed
	 * before the screen underneath sees it.
	 */
	/** Options > Skin Customization gets a "QRX_ Skins" button (manage and switch skins). */
	private static void addSkinsButton(net.minecraft.client.gui.screen.Screen screen, int width) {
		//? if <26.1 {
		boolean skinOptions = screen instanceof net.minecraft.client.gui.screen.option.SkinOptionsScreen;
		//?} else {
		/*boolean skinOptions = screen instanceof net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
		*///?}
		if (!skinOptions) {
			return;
		}
		var button = new net.qrxclient.qrx.client.gui.widget.QrxButton(width - 112, 6, 106, 20, net.minecraft.text.Text.literal("QRX_ Skins  >"),
				b -> net.minecraft.client.MinecraftClient.getInstance().setScreen(new net.qrxclient.qrx.client.gui.QrxSkinsScreen(screen))).primary();
		//? if <26.1 {
		net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(button);
		//?} else {
		/*net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(button);
		*///?}
	}

	/** First title screen after a crash: offer to send the crash report. */
	private static void offerCrashReport(net.minecraft.client.MinecraftClient client, net.minecraft.client.gui.screen.Screen screen) {
		if (!(screen instanceof net.minecraft.client.gui.screen.TitleScreen)) {
			return;
		}
		java.nio.file.Path crash = net.qrxclient.qrx.client.report.CrashCheck.pendingCrash();
		if (crash != null) {
			client.execute(() -> client.setScreen(new net.qrxclient.qrx.client.gui.BugReportScreen(screen, crash)));
		}
	}

	private void registerSocialOverlay() {
		// LiveSwitch leaves the mods QRX_ depends on alone, also from its own key and commands.
		net.qrxclient.qrx.client.mods.LiveSwitchBridge.guard();
		net.qrxclient.qrx.client.mods.LiveSwitchBridge.refreshAsync(null);
		net.qrxclient.qrx.client.social.SocialNotifications.register();
		// QRX_'s Statistics and Controls screens replace vanilla's.
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			net.qrxclient.qrx.client.gui.QrxStatsScreen.maybeReplace(client, screen);
			net.qrxclient.qrx.client.gui.QrxSwitchboardScreen.maybeReplace(client, screen);
			net.qrxclient.qrx.client.gui.QrxKeybindsScreen.maybeReplace(client, screen);
			net.qrxclient.qrx.client.gui.QrxAdvancementsScreen.maybeReplace(client, screen);
			net.qrxclient.qrx.client.gui.packs.QrxPacksScreen.maybeReplace(client, screen);
			net.qrxclient.qrx.client.gui.servers.QrxServers.afterInit(client, screen);
			addSkinsButton(screen, scaledWidth);
			net.qrxclient.qrx.client.gui.shaders.ShaderPacksScreen.addVideoButton(screen, scaledWidth);
			offerCrashReport(client, screen);
		});
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, tickDelta) -> {
				// A resized inventory (Inventory Size): its overlay follows its units, notifications stay in the window's.
				float scale = net.qrxclient.qrx.client.modules.qol.InventoryScale.of(s);
				//? if <1.21.5 {
				/*int innerX = (int) (mouseX / scale), innerY = (int) (mouseY / scale), outerX = mouseX, outerY = mouseY;
				*///?} else {
				int innerX = mouseX, innerY = mouseY, outerX = (int) (mouseX * scale), outerY = (int) (mouseY * scale);
				//?}
				net.qrxclient.qrx.client.modules.qol.InventoryScale.overlay(s, context,
						() -> net.qrxclient.qrx.client.modules.qol.ShulkerPreview.render(s, context, innerX, innerY));
				if (net.qrxclient.qrx.client.util.MenuWarmup.isLoadingScreen(s)) {
					net.qrxclient.qrx.client.util.MenuWarmup.afterLoadingFrame(s, context);
				}
				net.qrxclient.qrx.client.social.NotificationOverlay.renderOverScreen(s, context, outerX, outerY);
			});
			//? if <1.21.5 {
			/*net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) ->
					!net.qrxclient.qrx.client.modules.qol.ShulkerPreview.click(s, x, y, button));
			net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) ->
					!(key == net.qrxclient.qrx.client.util.Keys.ESCAPE && net.qrxclient.qrx.client.modules.qol.ShulkerPreview.escape(s)));
			net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) ->
					!net.qrxclient.qrx.client.social.NotificationOverlay.click(x * net.qrxclient.qrx.client.modules.qol.InventoryScale.of(s),
							y * net.qrxclient.qrx.client.modules.qol.InventoryScale.of(s)));
			*///?} else {
			net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, click) ->
					!net.qrxclient.qrx.client.modules.qol.ShulkerPreview.click(s, click.x(), click.y(), click.button()));
			net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.allowKeyPress(screen).register((s, key) ->
					!(key.key() == net.qrxclient.qrx.client.util.Keys.ESCAPE && net.qrxclient.qrx.client.modules.qol.ShulkerPreview.escape(s)));
			net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, click) ->
					!net.qrxclient.qrx.client.social.NotificationOverlay.click(click.x() * net.qrxclient.qrx.client.modules.qol.InventoryScale.of(s),
							click.y() * net.qrxclient.qrx.client.modules.qol.InventoryScale.of(s)));
			//?}
		});
	}

	private void registerModules() {
		// PvP
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.OldAnimationsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.TierTaggerModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.ItemPositionModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.HoldUpItemsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.ParticleSizeModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.ColorGradingModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.HitColorModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.HitParticlesModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.CooldownsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.HealthIndicatorModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.EnemyEffectsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.EnemyHungerModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.TargetHudModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.OpponentArmorModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.ComboCounterModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.ReachDisplayModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.PotCounterModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.DamageNumbersModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.HitSoundsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.AutoGgModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.HeightLimitModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.SpeedHudModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.DirectionHudModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.ArrowCounterModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.LowHealthWarningModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.LowFireModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.FightRecapModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.ClipsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.PartyPingModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.voice.VoiceChatModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.ChatTweaksModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.ChatTabsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.ChatShortcutsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.redstone.HopperSpeedModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.redstone.FastGrowModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.FlySpeedModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.PhantomModule());
		net.qrxclient.qrx.client.redstone.RedstoneMode.init();
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.ServerOverlaysModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.PlayerLevelsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.servertools.GameModePresetsModule());
		// HUD / QoL (section 6.2)
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.HudStyleModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.cosmetics.WingsCosmeticsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.cosmetics.AuraCosmeticsModule());
		ModuleRegistry.register(new FpsCounterModule());
		ModuleRegistry.register(new PingDisplayModule());
		ModuleRegistry.register(new CoordinatesModule());
		ModuleRegistry.register(new ClockModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.MediaPlayerModule());
		ModuleRegistry.register(new ArmorDurabilityModule());
		ModuleRegistry.register(new PotionTimersModule());
		ModuleRegistry.register(new HeldItemModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.TotemCounterModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.InventoryHudModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.MiniPlayerModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.ModuleListModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.ServerDisplayModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.CustomLinesModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.CustomImageModule());
		// the Video Player became the QRX_ Browser (same module id: it keeps its on/off state)
		ModuleRegistry.register(new net.qrxclient.qrx.client.browser.BrowserModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.lyrics.LyricsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.TotemPopsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.pvp.NoTotemPopModule());
		ModuleRegistry.register(new KeystrokesModule());
		ModuleRegistry.register(new MouseButtonsModule());
		net.qrxclient.qrx.client.worldmap.WorldMap.register();
		net.qrxclient.qrx.client.worldmap.WorldMapKeys.register();
		ModuleRegistry.register(new net.qrxclient.qrx.client.worldmap.WorldMapModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.HeartsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.HungerModule());
		net.qrxclient.qrx.client.util.AppleSkinCompat.vetoFoodOverlays(net.qrxclient.qrx.client.modules.hud.HungerModule::ownsFoodOverlay);
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.ArmorBarModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.XpBarModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.HotbarModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.HotbarLayoutModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.ChatLayoutModule());
		ModuleRegistry.register(new ActionBarLogModule());
		ModuleRegistry.register(new SessionStatsModule());
		ModuleRegistry.register(new WaypointsModule());
		ModuleRegistry.register(new ScoreboardHudModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.hud.BossBarModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.ShulkerPreviewModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.OwnNameTagModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.debug.BetterF3Module());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.servertools.SpawnRadiusModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.servertools.SimulationDistanceModule());
		ModuleRegistry.register(new ToggleSprintModule());
		ModuleRegistry.register(new ToggleSneakModule());
		ModuleRegistry.register(new ZoomModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.CenteredInventoryModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.InventoryScaleModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.C2meModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.AlternateCurrentModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.CosmeticsQualityModule());
		ModuleRegistry.register(new CustomCrosshairModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.AttackIndicatorModule());
		ModuleRegistry.register(new MinimapModule());
		ModuleRegistry.register(new FreeLookModule());
		ModuleRegistry.register(new NickHiderModule());
		ModuleRegistry.register(new SmallCapsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.FriendsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.EmojiChatModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.SoundVolumeModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.HideFoliageModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.NoBreakParticlesModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.AntiDeepslateModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.AntiCoordsLeakModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.AntiCrasherModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.SeamlessReloadModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.qol.QrxLoadingScreenModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.ContainerAnimationsModule());
		//? if >=26.4 {
		/*// 26.4's renderer isn't hosted by the shader stack yet (pass API, parameterised pipelines): an entry that says so
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.QrxShadersInfoModule());
		*///?} else if >=26.2 {
		/*ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.QrxShadersModule());
		net.qrxclient.qrx.client.modules.rendering.QrxShadersModule.registerPack();
		// Shader packs on Vulkan (experimental, shaderpack/java): Video Settings > Shader Packs... picks one
		try {
			ModuleRegistry.register((net.qrxclient.qrx.module.Module) Class.forName("net.qrxclient.qrx.shaderpack.runtime.ShaderPackModule")
					.getDeclaredConstructor().newInstance());
		} catch (ClassNotFoundException ignored) {
			// release build or another version
		} catch (ReflectiveOperationException | LinkageError e) {
			net.qrxclient.qrx.QrxClient.LOGGER.warn("Shader packs module unavailable", e);
		}
		*///?} else if >=26.1 {
		/*// QRX_ Shaders' screen passes (QrxShadersModule.SCREEN_PASSES_ONLY)
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.QrxShadersModule());
		net.qrxclient.qrx.client.modules.rendering.QrxShadersModule.registerPack();
		// Shader packs on QRX_'s own Vulkan renderer (dev builds: shaderpack/java261); it refuses packs without that renderer
		try {
			ModuleRegistry.register((net.qrxclient.qrx.module.Module) Class.forName("net.qrxclient.qrx.shaderpack.runtime.ShaderPackModule")
					.getDeclaredConstructor().newInstance());
		} catch (ClassNotFoundException ignored) {
			// release build
		} catch (ReflectiveOperationException | LinkageError e) {
			net.qrxclient.qrx.QrxClient.LOGGER.warn("Shader packs module unavailable", e);
		}
		*///?} else if >=1.21.11 {
		// QRX_ Shaders' screen passes (QrxShadersModule.SCREEN_PASSES_ONLY)
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.QrxShadersModule());
		net.qrxclient.qrx.client.modules.rendering.QrxShadersModule.registerPack();
		// Shader packs on QRX_'s own Vulkan renderer (dev builds: shaderpack/java + java261, Yarn-renamed); refused without it
		try {
			ModuleRegistry.register((net.qrxclient.qrx.module.Module) Class.forName("net.qrxclient.qrx.shaderpack.runtime.ShaderPackModule")
					.getDeclaredConstructor().newInstance());
		} catch (ClassNotFoundException ignored) {
			// release build
		} catch (ReflectiveOperationException | LinkageError e) {
			net.qrxclient.qrx.QrxClient.LOGGER.warn("Shader packs module unavailable", e);
		}
		//?} else {
		/*// no Vulkan renderer that can host them: an entry that says so instead of a missing module
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.QrxShadersInfoModule());
		*///?}

		// Rendering
		ModuleRegistry.register(new TntTimerModule());
		ModuleRegistry.register(new BlockOutlineModule());
		ModuleRegistry.register(new TimeWeatherFogModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.ClearLiquidsModule());

		// Cosmetics (section 6.5)
		ModuleRegistry.register(new CapeCosmeticsModule());
		ModuleRegistry.register(new KillEffectsModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.cosmetics.EmotesModule());
		ModuleRegistry.register(new QrxNetworkModule());

		// Performance (section 6.1)
		ModuleRegistry.register(new FrameTimeGraphModule());
		ModuleRegistry.register(new MemoryMonitorModule());
		ModuleRegistry.register(new GpuUtilizationModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.CpuUtilizationModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.NetworkTrafficModule(true));
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.NetworkTrafficModule(false));
		ModuleRegistry.register(new ParticleLimiterModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.AntiFarmLagModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.TntOptimizerModule());
		if (net.qrxclient.qrx.client.modules.performance.GpuHeldMeshes.supported()) {
			ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.GpuMeshesModule());
		}
		ModuleRegistry.register(new PerformanceBoostModule());
		ModuleRegistry.register(new RenderCullingModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.ShaderCacheModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.EntityDetailModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.SizeLodModule());
		ModuleRegistry.register(new MotionBlurModule());
		if (net.qrxclient.qrx.client.modules.rendering.SkyboxModule.supported()) {
			ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.SkyboxModule());
		}
		ModuleRegistry.register(new FullBrightModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.NoTextureModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.NoLightModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.DistantDetailModule());
		ModuleRegistry.register(new FovModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.rendering.ScreenStretchModule());
		ModuleRegistry.register(new InputSamplerModule());
		ModuleRegistry.register(new net.qrxclient.qrx.client.modules.performance.LowLatencyModule());

		// Utility
		ModuleRegistry.register(new CopyCoordinatesModule());
		ModuleRegistry.register(new CommandKeybindsModule());
		ModuleRegistry.register(new AutoReconnectModule());
		ModuleRegistry.register(new SessionAutoFixerModule());

		// Server Tools (section 6.3)
		ModuleRegistry.register(new EntityCountOverlayModule());
		ModuleRegistry.register(new ChunkBorderOverlayModule());
		ModuleRegistry.register(new ChunkLoadProfilerModule());
		ModuleRegistry.register(new HitboxVisualizerModule());
		ModuleRegistry.register(new WorldBorderVisualizerModule());
		ModuleRegistry.register(new LightLevelOverlayModule());
		ModuleRegistry.register(new TpsTickGraphModule());
		ModuleRegistry.register(new PacketTrafficMonitorModule());
		ModuleRegistry.register(new ParticleDebugOverlayModule());
		ModuleRegistry.register(new ClientLogViewerModule());
		ModuleRegistry.register(new BackgroundQueueModule());

		// Debug (section 6.4)
		ModuleRegistry.register(new ResourceReloadHotkeyModule());
		ModuleRegistry.register(new KeybindConflictCheckerModule());
		ModuleRegistry.register(new LookingAtInspectorModule());
		ModuleRegistry.register(new ModuleProfilerOverlayModule());
	}
}

package net.qrxclient.qrx.vk.boot;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.loader.api.FabricLoader;
import net.qrxclient.qrx.client.util.RendererChoice;
import net.qrxclient.qrx.client.util.RendererStatus;
import net.qrxclient.qrx.client.util.VulkanState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * QRX_'s Vulkan renderer is the default. This is the half of the decision that needs no graphics library, taken before
 * any class of the game is loaded, so a start that stays on OpenGL gets none of the renderer's mixins. The graphics card
 * is asked later, when the window is made.
 */
public final class VkChoice {

	private static final Logger LOGGER = LoggerFactory.getLogger("qrx-vulkan");

	private static boolean decided;
	private static boolean wanted;
	private static VulkanState state;

	private VkChoice() {
	}

	public static synchronized boolean wanted() {
		if (!decided) {
			decided = true;
			try {
				wanted = decide();
			} catch (Throwable t) {
				LOGGER.warn("Vulkan check failed", t);
				RendererStatus.openGl("error", t.toString());
			}
		}
		return wanted;
	}

	public static synchronized VulkanState state() {
		if (state == null) {
			String build = FabricLoader.getInstance().getModContainer("qrx-client")
					.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
			state = new VulkanState(FabricLoader.getInstance().getConfigDir().resolve(VulkanState.FILE), build, ProcessHandle.current().pid(),
					pid -> ProcessHandle.of(pid).map(p -> p.isAlive() && p.info().command().map(c -> c.contains("java")).orElse(true)).orElse(false),
					true, since -> false);
		}
		return state;
	}

	private static boolean no(String reason, String detail) {
		RendererStatus.openGl(reason, detail);
		return false;
	}

	private static boolean decide() {
		if ("false".equalsIgnoreCase(System.getProperty("qrx.vulkan"))) {
			return no("property", "turned off with -Dqrx.vulkan=false");
		}
		if (RendererChoice.openGlChosen()) {
			return no("chosen", "OpenGL is chosen under Graphics API");
		}
		if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac")) {
			return no("macos", "not on macOS");
		}
		Path config = FabricLoader.getInstance().getConfigDir();
		VkModScan.Blocker mod = VkModScan.blocker(config.resolve("qrx-vulkan-mods.properties"), new VkRules());
		if (mod != null) {
			return no("mod:" + mod.id(), mod.why());
		}
		if (Boolean.getBoolean("qrx.vulkan.ignoreMarker")) {
			return true;
		}
		String failed = state().begin();
		return failed == null || no("failed", failed);
	}
}

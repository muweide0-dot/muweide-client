package net.qrxclient.qrx.client.util;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.qrxclient.qrx.QrxClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Loads the classes behind the Store, the Locker and the cosmetics screens on a background thread soon after the game
 * has started, so opening them the first time doesn't.
 *
 * <p>Opening the Store loaded ~200 classes on the render thread, each one read from the jar and run through Mixin
 * first - the ~400 ms freeze on the first open (JFR + hitch log, 2026-11-06). Loading isn't initialising
 * ({@code Class.forName(name, false, ...)}): no static initialiser runs here, so nothing touches the game from this
 * thread; the classes are just ready when the render thread asks for them.
 */
public final class ClassWarmup {

	/** Packages (under the mod's root) whose classes the first Store / Locker open needs. */
	private static final String[] PACKAGES = {
			"net/qrxclient/qrx/client/gui/store", "net/qrxclient/qrx/client/gui/widget", "net/qrxclient/qrx/client/gui/window",
			"net/qrxclient/qrx/client/cosmetics", "net/qrxclient/qrx/client/emotes", "net/qrxclient/qrx/dev/pets",
	};
	/** Single classes from busier packages. */
	private static final String[] CLASSES = {
			"net.qrxclient.qrx.client.gui.CapeEquipScreen", "net.qrxclient.qrx.client.gui.EmoteLockerScreen",
			"net.qrxclient.qrx.client.gui.KillFxLockerScreen",
	};
	private static final long DELAY_MS = 4000;

	private ClassWarmup() {
	}

	public static void register() {
		if (Boolean.getBoolean("qrx.noClassWarmup")) {
			return;
		}
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> Thread.ofPlatform().daemon().name("qrx-class-warmup")
				.priority(Thread.MIN_PRIORITY).start(ClassWarmup::run));
	}

	private static void run() {
		try {
			Thread.sleep(DELAY_MS); // let the title screen settle first
			ClassLoader loader = ClassWarmup.class.getClassLoader();
			List<String> names = new ArrayList<>(List.of(CLASSES));
			FabricLoader.getInstance().getModContainer("qrx-client").ifPresent(mod -> {
				for (Path root : mod.getRootPaths()) {
					for (String pkg : PACKAGES) {
						Path dir = root.resolve(pkg);
						if (!Files.isDirectory(dir)) {
							continue;
						}
						try (Stream<Path> files = Files.walk(dir)) {
							files.map(p -> root.relativize(p).toString().replace('\\', '/'))
									.filter(n -> n.endsWith(".class") && !n.contains("module-info"))
									.forEach(n -> names.add(n.substring(0, n.length() - 6).replace('/', '.')));
						} catch (Exception e) {
							QrxClient.LOGGER.debug("Class warm-up couldn't list {}", dir, e);
						}
					}
				}
			});
			long started = System.nanoTime();
			int loaded = 0;
			for (String name : names) {
				try {
					Class.forName(name, false, loader);
					loaded++;
				} catch (Throwable e) {
					// a class for another Minecraft version or an optional mod - it will never be needed here
				}
			}
			QrxClient.LOGGER.info("QRX_ class warm-up: {} classes in {} ms", loaded, (System.nanoTime() - started) / 1_000_000);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}

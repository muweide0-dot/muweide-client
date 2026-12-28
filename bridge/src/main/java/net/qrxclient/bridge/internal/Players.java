package net.qrxclient.bridge.internal;

import net.qrxclient.bridge.api.QrxPlayer;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who is playing with QRX_ Client right now (they said hello on the channel) and what they told us. */
public final class Players {

	private static final Map<UUID, QrxPlayer> ONLINE = new ConcurrentHashMap<>();

	private Players() {
	}

	public static boolean isQrx(UUID uuid) {
		return ONLINE.containsKey(uuid);
	}

	public static QrxPlayer get(UUID uuid) {
		return ONLINE.get(uuid);
	}

	public static void put(QrxPlayer player) {
		ONLINE.put(player.uuid(), player);
	}

	public static void remove(UUID uuid) {
		ONLINE.remove(uuid);
	}

	public static Collection<QrxPlayer> all() {
		return ONLINE.values();
	}
}

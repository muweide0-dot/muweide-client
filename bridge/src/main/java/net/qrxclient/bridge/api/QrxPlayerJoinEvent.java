package net.qrxclient.bridge.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A player using QRX_ Client joined and said hello - from here on every {@link QrxBridge} call reaches them. */
public final class QrxPlayerJoinEvent extends Event {

	private static final HandlerList HANDLERS = new HandlerList();
	private final Player player;
	private final QrxPlayer qrx;

	public QrxPlayerJoinEvent(Player player, QrxPlayer qrx) {
		super(!org.bukkit.Bukkit.isPrimaryThread());
		this.player = player;
		this.qrx = qrx;
	}

	public Player getPlayer() {
		return player;
	}

	public QrxPlayer getQrx() {
		return qrx;
	}

	@Override
	public HandlerList getHandlers() {
		return HANDLERS;
	}

	public static HandlerList getHandlerList() {
		return HANDLERS;
	}
}

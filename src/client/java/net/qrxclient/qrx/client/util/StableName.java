package net.qrxclient.qrx.client.util;

/** QRX_ Turbo: an entity's last name tag (TurboEntityNameMemoMixin adds it to Entity, TurboEntityNameTagMixin uses it). */
public interface StableName {

	Object qrx$lastName();

	void qrx$lastName(Object name);

	/** Game tick the last name was built in (Long.MIN_VALUE: never; 26.1+ only). */
	default long qrx$nameStamp() {
		return Long.MIN_VALUE;
	}

	default void qrx$nameStamp(long stamp) {
	}

	/** Per-entity scratch for name tag inputs that only change per tick/attribute set (26.1+ only). */
	default Object qrx$attr(int slot) {
		return null;
	}

	default void qrx$attr(int slot, Object value) {
	}

	default long qrx$belowStamp() {
		return Long.MIN_VALUE;
	}

	default Object qrx$below() {
		return null;
	}

	default void qrx$below(long stamp, Object value) {
	}
}

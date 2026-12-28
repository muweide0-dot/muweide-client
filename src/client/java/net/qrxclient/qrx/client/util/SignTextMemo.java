package net.qrxclient.qrx.client.util;

/** Whether a sign side has any text, remembered on the (immutable) SignText itself. Plain and filtered text apart. */
public interface SignTextMemo {
	/** Null until asked once. */
	Boolean qrx$hasText(boolean filtered);

	void qrx$setHasText(boolean filtered, boolean hasText);
}

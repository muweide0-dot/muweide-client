package net.qrxclient.qrx.devbuild.rewind;

/** What Rewind Studio hands from an entity to its drawing (StudioStateMixin puts it on every entity's render state). */
public interface StudioState {

	Object qrx$studio();

	void qrx$studio(Object o);
}

package net.qrxclient.qrx.dev.tweaks;

/** Item Physics: what a dropped item's render state carries on top of vanilla's (added by ItemPhysicsStateMixin). */
public interface ItemPhysicsState {

	boolean qrx$grounded();

	void qrx$setGrounded(boolean grounded);
}

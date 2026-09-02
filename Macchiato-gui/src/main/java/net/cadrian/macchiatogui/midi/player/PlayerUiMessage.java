package net.cadrian.macchiatogui.midi.player;

class PlayerUiMessage implements PlayerMessage {

	private final long timestamp;

	PlayerUiMessage(final long timestamp) {
		this.timestamp = timestamp;
	}

	@Override
	public long getTimestamp() {
		return timestamp;
	}

	@Override
	public void accept(final PlayerMessageVisitor visitor) throws PlayerException {
		visitor.visitPlayerUiMessage(this);
	}

	@Override
	public String toString() {
		return "PlayerUiMessage [timestamp=" + timestamp + "]";
	}

}

package net.cadrian.macchiatogui.midi.player;

import net.cadrian.macchiatogui.nwc.model.Duration;

public class PlayerTempoChangeMessage implements PlayerMessage {

	private final int tempo;
	private final Duration beat;
	private final long timestamp;

	public PlayerTempoChangeMessage(final int tempo, final Duration beat, final long timestamp) {
		this.tempo = tempo;
		this.beat = beat;
		this.timestamp = timestamp;
	}

	public int getTempo() {
		return tempo;
	}

	public Duration getBeat() {
		return beat;
	}

	@Override
	public long getTimestamp() {
		return timestamp;
	}

	@Override
	public void accept(final PlayerMessageVisitor visitor) throws PlayerException {
		visitor.visitPlayerTempoChangeMessage(this);
	}

	@Override
	public String toString() {
		return "PlayerTempoChangeMessage [tempo=" + tempo + ", beat=" + beat + ", toString()=" + super.toString() + "]";
	}

}

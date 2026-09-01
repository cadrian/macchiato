package net.cadrian.macchiatogui.midi.player;

import net.cadrian.macchiatogui.nwc.model.Duration;

public class PlayerTempoChangeMessage implements PlayerMessage {

	private final int tempo;
	private final Duration beat;

	public PlayerTempoChangeMessage(final int tempo, final Duration beat) {
		this.tempo = tempo;
		this.beat = beat;
	}

	public int getTempo() {
		return tempo;
	}

	public Duration getBeat() {
		return beat;
	}

	@Override
	public void accept(final PlayerMessageVisitor visitor) {
		visitor.visitPlayerTempoChangeMessage(this);
	}

	@Override
	public String toString() {
		return "PlayerTempoChangeMessage [tempo=" + tempo + ", beat=" + beat + ", toString()=" + super.toString() + "]";
	}

}

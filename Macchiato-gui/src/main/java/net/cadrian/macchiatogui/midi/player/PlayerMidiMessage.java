package net.cadrian.macchiatogui.midi.player;

import javax.sound.midi.MidiMessage;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;

class PlayerMidiMessage implements PlayerMessage {

	private final MidiOutputDevice device;
	private final MidiMessage message;

	PlayerMidiMessage(final MidiOutputDevice device, final MidiMessage message) {
		this.device = device;
		this.message = message;
	}

	public MidiOutputDevice getDevice() {
		return device;
	}

	public MidiMessage getMessage() {
		return message;
	}

	@Override
	public void accept(final PlayerMessageVisitor visitor) {
		visitor.visitPlayerMidiMessage(this);
	}

	@Override
	public String toString() {
		return "PlayerMidiMessage [device=" + device + ", message=" + message + "]";
	}

}

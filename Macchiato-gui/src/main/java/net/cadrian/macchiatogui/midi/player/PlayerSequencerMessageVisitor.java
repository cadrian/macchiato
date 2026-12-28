package net.cadrian.macchiatogui.midi.player;

import java.nio.ByteBuffer;
import java.util.Map;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.Sequence;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

class PlayerSequencerMessageVisitor implements PlayerMessageVisitor {

	private final Sequence masterSequence;
	private final Map<MidiOutputDevice, Sequence> sequences;
	private final long startTick;

	private long lastTimestamp = -1L;

	PlayerSequencerMessageVisitor(final Sequence masterSequence, final Map<MidiOutputDevice, Sequence> sequences) {
		this(masterSequence, sequences, 0);
	}

	PlayerSequencerMessageVisitor(final Sequence masterSequence, final Map<MidiOutputDevice, Sequence> sequences,
			final long startTick) {
		this.masterSequence = masterSequence;
		this.sequences = sequences;
		this.startTick = startTick;
	}

	@Override
	public void visitPlayerMidiMessage(final PlayerMidiMessage message) throws PlayerException {
		final long timestamp = message.getTimestamp();
		if (timestamp < startTick) {
			return;
		}
		addUiTrigger(timestamp);

		final MidiEvent event = new MidiEvent(message.getMessage(), timestamp);
		sequences.get(message.getDevice()).getTracks()[0].add(event);
	}

	@Override
	public void visitPlayerUiMessage(final PlayerUiMessage message) throws PlayerException {
		final long timestamp = message.getTimestamp();
		if (timestamp < startTick) {
			return;
		}
		addUiTrigger(timestamp);
	}

	// Max one UI trigger per timestamp, avoid Swing events multiplication
	private void addUiTrigger(final long timestamp) {
		if (timestamp > lastTimestamp) {
			try {
				final byte[] data = ByteBuffer.allocate(Long.BYTES).putLong(timestamp).array();
				final MetaMessage uiTrigger = new MetaMessage(PlayerSequencerImpl.META_UI_TRIGGER, data, data.length);
				masterSequence.getTracks()[0].add(new MidiEvent(uiTrigger, timestamp));
				lastTimestamp = timestamp;
			} catch (final InvalidMidiDataException e) {
				// Forget it, no callback
			}
		}
	}

	@Override
	public void visitPlayerTempoChangeMessage(final PlayerTempoChangeMessage message) throws PlayerException {
		if (message.getTimestamp() < startTick) {
			return;
		}
		final int tempoBPM = message.getTempo();
		final Duration tempoBeat = message.getBeat();

		final long mpqn = computeMPQN(tempoBPM, tempoBeat);
		final byte[] data = new byte[] { (byte) (mpqn >> 16 & 0xFF), (byte) (mpqn >> 8 & 0xFF), (byte) (mpqn & 0xFF) };

		try {
			final MetaMessage tempoMsg = new MetaMessage(0x51, data, 3);
			final MidiEvent tempoEvent = new MidiEvent(tempoMsg, message.getTimestamp());
			for (final Sequence sequence : sequences.values()) {
				sequence.getTracks()[0].add(tempoEvent);
			}
		} catch (final InvalidMidiDataException e) {
			throw new PlayerException("Invalid BPM", e);
		}
	}

	/**
	 * Value in microseconds per quarter note (MPQN)
	 */
	public long computeMPQN(final int tempoBPM, final Duration tempoBeat) {
		final double beatTicks = switch (tempoBeat.getDotted()) {
		case 1 -> tempoBeat.getDuration().tick * 1.5;
		case 2 -> tempoBeat.getDuration().tick * 1.75;
		default -> tempoBeat.getDuration().tick;
		};

		final double quarterRatio = beatTicks / NoteDuration.Tick.QUARTER;
		final double bpmInQuarterNotes = tempoBPM * quarterRatio;
		return Math.round(60_000_000.0 / bpmInQuarterNotes);
	}

}

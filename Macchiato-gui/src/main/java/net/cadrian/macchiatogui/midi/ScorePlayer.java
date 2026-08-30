package net.cadrian.macchiatogui.midi;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.ShortMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.VisitableElementVisitor;

public class ScorePlayer {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScorePlayer.class);

	private final Score score;

	private static final class MidiMessages {

		private static record DeviceMessage(MidiOutputDevice device, long timestamp, MidiMessage message) {
		}

		private final Map<Long, List<DeviceMessage>> messages = new TreeMap<>();

		MidiMessages() {
			// empty
		}

		void add(final MidiOutputDevice device, final long timestamp, final MidiMessage message) {
			messages.computeIfAbsent(timestamp, k -> new ArrayList<>())
					.add(new DeviceMessage(device, timestamp, message));
		}

		public void play() {
			// Give a bit of leeway before starting (50 ms)
			final long start = System.nanoTime() * 1000L + 50L;

			for (final Map.Entry<Long, List<DeviceMessage>> events : messages.entrySet()) {
				final long now = System.nanoTime() * 1000L;
				// TODO set right tempo, currently hard-coded to ~ 60 BPM
				final Long eventTime = events.getKey();
				final long millis = eventTime / 20L;
				final int nanos = (int) (eventTime - millis * 20L);
				final long timestamp = start + millis * 1000 + nanos;
				if (timestamp < now) {
					try {
						Thread.sleep(timestamp - now, nanos);
					} catch (final InterruptedException e) {
						LOGGER.warn("Interrupted", e);
						Thread.currentThread().interrupt();
						return;
					}
				}
				for (final DeviceMessage message : events.getValue()) {
					message.device().send(message.message);
				}
			}
		}
	}

	private static final class ScorePlayerVisitor implements VisitableElementVisitor {
		private final MidiMessages messages;

		private int channel;
		private MidiOutputDevice device;

		private Clef clef = new Clef();
		private KeySignature keySignature = new KeySignature();
		private long timestamp = 0;

		// Bar accidentals. This is WRONG because accidentals depend on the exact note
		// position, including its octave. OK for now though.
		private KeySignature barKeySignature = new KeySignature();

		ScorePlayerVisitor(final MidiMessages messages) {
			this.messages = messages;
		}

		public void setChannel(final int channel) {
			this.channel = channel;
		}

		public void setDevice(final MidiOutputDevice device) {
			this.device = device;
		}

		@Override
		public void visitClef(final Clef clef) {
			this.clef = clef;
		}

		@Override
		public void visitKeySignature(final KeySignature keySignature) {
			this.keySignature = keySignature;
			barKeySignature = new KeySignature(keySignature);
		}

		private void soundElement(final SoundingElement element) {
			if (element.isMuted()) {
				return;
			}
			final long duration = computeDuration(element.getDuration());
			final long start = timestamp;
			final long end = start + duration;

			final int n = element.getPositionCount();
			for (int i = 0; i < n; i++) {
				final int midiNote = clef.calculateMidiNoteAndUpdateKeySignature(element.getPosition(i),
						barKeySignature, element.getAccidental(i));
				addNoteOnOff(midiNote, start, end);
			}

			timestamp = end;
		}

		@Override
		public void visitNote(final Note note) {
			soundElement(note);
		}

		public void addNoteOnOff(final int midiNote, final long start, final long end) {
			try {
				final ShortMessage noteOn = new ShortMessage();
				noteOn.setMessage(ShortMessage.NOTE_ON, channel, midiNote, 127);
				messages.add(device, start, noteOn);

				final ShortMessage noteOff = new ShortMessage();
				noteOff.setMessage(ShortMessage.NOTE_OFF, channel, midiNote, 0);
				messages.add(device, end, noteOff);
			} catch (final InvalidMidiDataException e) {
				LOGGER.warn("Could not play note", e);
			}
		}

		@Override
		public void visitRest(final Rest rest) {
			timestamp += computeDuration(rest.getDuration());
		}

		public long computeDuration(final Duration itemDuration) {
			final long num;
			final long den;
			switch (itemDuration.getDotted()) {
			case 0:
				den = itemDuration.getTupletDivisor();
				if (den == 1) {
					num = 1;
				} else {
					num = Long.highestOneBit(den - 1);
				}
				break;
			case 1:
				num = 3;
				den = 2;
				break;
			case 2:
				num = 7;
				den = 4;
				break;
			default:
				throw new IllegalStateException("unexpected dotted value");
			}

			final long duration = switch (itemDuration.getDuration()) {
			case WHOLE -> MusicalEvent.DURATION_WHOLE * num / den;
			case HALF -> MusicalEvent.DURATION_HALF * num / den;
			case QUARTER -> MusicalEvent.DURATION_QUARTER * num / den;
			case EIGHTH -> MusicalEvent.DURATION_EIGHTH * num / den;
			case SIXTEENTH -> MusicalEvent.DURATION_SIXTEENTH * num / den;
			case THIRTY_SECOND -> MusicalEvent.DURATION_THIRTY_SECOND * num / den;
			case SIXTY_FOURTH -> MusicalEvent.DURATION_SIXTY_FOURTH * num / den;
			default -> throw new IllegalStateException("unexpected duration");
			};

			// TODO depend on tempo!!
			return duration;
		}

		@Override
		public void visitBar(final Bar standardBar) {
			barKeySignature.copy(keySignature);
		}

		@Override
		public void visitMultiRestBar(final MultiRestBar multiRestStartBar) {
			// TODO Auto-generated method stub

		}

		@Override
		public void visitTimeSignature(final TimeSignature timeSignature) {
			// TODO Auto-generated method stub

		}

		@Override
		public void visitChord(final Chord chord) {
			soundElement(chord);
		}

	}

	public ScorePlayer(final Score score) {
		this.score = score;
	}

	public void play(final ApplicationContext context) {
		final List<MidiOutputDevice> midiDevices = openMidiOutputDevices(context);
		if (midiDevices == null) {
			return;
		}
		try {
			final MidiMessages messages = new MidiMessages();
			final ScorePlayerVisitor player = new ScorePlayerVisitor(messages);
			final int staffCount = score.getStaffCount();
			for (int staffIndex = 0; staffIndex < staffCount; staffIndex++) {
				final Staff staff = score.getStaff(staffIndex);
				final StaffProperties staffProperties = staff.getProperties();
				final int deviceIndex = staffProperties.getDevice();
				if (deviceIndex < 0 || deviceIndex >= midiDevices.size()) {
					LOGGER.info("No device {} for staff {}", deviceIndex, staffIndex);
					return;
				}
				player.setChannel(staffProperties.getChannel());
				final MidiOutputDevice device = midiDevices.get(deviceIndex);
				player.setDevice(device);
				sendProgramChange(messages, staff, staffProperties, device);
				final int elementCount = staff.getElementsCount();
				for (int elementIndex = 0; elementIndex < elementCount; elementIndex++) {
					final VisibleElement element = staff.getElement(elementIndex);
					element.accept(player);
				}
			}

			messages.play();
		} finally {
			for (final MidiOutputDevice device : midiDevices) {
				try {
					device.close();
				} catch (final IOException e) {
					LOGGER.debug("Ignoring", e);
				}
			}
		}
	}

	private void sendProgramChange(final MidiMessages messages, final Staff staff,
			final StaffProperties staffProperties, final MidiOutputDevice device) {
		final int channel = staffProperties.getChannel();
		final StaffInstrument staffInstrument = staff.getInstrument();
		try {
			// 1. Control Change #0 : Bank Select MSB
			final ShortMessage msgMSB = new ShortMessage();
			msgMSB.setMessage(ShortMessage.CONTROL_CHANGE, channel, 0, staffInstrument.getBankMSB());
			messages.add(device, 0, msgMSB);

			// 2. Control Change #32 : Bank Select LSB
			final ShortMessage msgLSB = new ShortMessage();
			msgLSB.setMessage(ShortMessage.CONTROL_CHANGE, channel, 32, staffInstrument.getBankLSB());
			messages.add(device, 0, msgLSB);

			// 3. Program Change
			final ShortMessage msgPC = new ShortMessage();
			msgPC.setMessage(ShortMessage.PROGRAM_CHANGE, channel, staffInstrument.getPatch(), 0);
			messages.add(device, 0, msgPC);
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not change patch", e);
		}
	}

	public List<MidiOutputDevice> openMidiOutputDevices(final ApplicationContext context) {
		final String[] usedDevices = context.getOptions().getCollection(ApplicationOptions.USED_MIDI_DEVICES);
		if (usedDevices == null) {
			LOGGER.info("No configured MIDI device");
			return null;
		}
		final List<MidiOutputDevice> midiDevices = new ArrayList<>(usedDevices.length);
		final MidiDriver midiDriver = context.getMidiDriver();
		final List<MidiPortInfo> outputPorts = midiDriver.listOutputPorts();
		for (final String device : usedDevices) {
			for (final MidiPortInfo info : outputPorts) {
				if (info.name().equalsIgnoreCase(device)) {
					try {
						midiDevices.add(midiDriver.openOutput(info));
					} catch (final MidiUnavailableException e) {
						LOGGER.warn("Device unavailable", e);
						return null;
					}
					break;
				}
			}
		}
		return midiDevices;
	}

}

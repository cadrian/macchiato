/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.midi.player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.DurationTiming;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.VisitableElementVisitor;
import net.cadrian.macchiatogui.script.plugin.PluginPlaybackContext;
import net.cadrian.macchiatogui.script.plugin.PluginRuntime;

/**
 * Fill the messages with MIDI events
 */
final class ScorePlayerVisitor implements VisitableElementVisitor {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScorePlayerVisitor.class);

	public static final int CC_SUSTAIN_PEDAL = 64;

	private final MidiMessages messages;
	private final PluginRuntime pluginRuntime;
	private Staff currentStaff;
	private int currentModelIndex;

	private int channel;
	private MidiOutputDevice device;

	private Clef clef = new Clef();
	private KeySignature keySignature = new KeySignature();
	private long timestamp = 0;

	// Time stolen from the head of the next note by pending grace notes (they
	// take no written time — see visitNote)
	private long graceDelay = 0;

	private AutomationTimeline automation;
	private List<Long> automationSampleTicks = List.of();

	private final Map<MidiOutputDevice, int[]> velocities = new HashMap<>();
	private final Map<MidiOutputDevice, long[]> sustainDownTimestamps = new HashMap<>();

	private final TiePitchTracker tiePitch = new TiePitchTracker();

	// Ties: pitch -> pending tied chain (note-on emitted, note-off deferred until
	// the tie chain ends)
	private final Map<Integer, PendingTie> pendingTies = new HashMap<>();

	private static class PendingTie {
		long end;

		PendingTie(final long end) {
			this.end = end;
		}
	}

	// Bar accidentals. This is WRONG because accidentals depend on the exact note
	// position, including its octave. OK for now though.
	private KeySignature barKeySignature = new KeySignature();

	private long barLength = 4 * getDuration(NoteDuration.QUARTER, 4, 4);

	ScorePlayerVisitor(final MidiMessages messages) {
		this(messages, null);
	}

	ScorePlayerVisitor(final MidiMessages messages, final PluginRuntime pluginRuntime) {
		this.messages = messages;
		this.pluginRuntime = pluginRuntime;
	}

	void setStaff(final Staff staff) {
		currentStaff = staff;
	}

	public void setChannel(final int channel) {
		this.channel = channel;
	}

	public void setDevice(final MidiOutputDevice device) {
		this.device = device;
	}

	public void resetTimestamp() {
		timestamp = 0;
		graceDelay = 0;
	}

	void visitStaff(final StaffPlaybackTimeline timeline) {
		graceDelay = 0;
		tiePitch.breakTies();
		long offset = 0;
		for (final StaffPlaybackTimeline.Entry entry : timeline.entries()) {
			currentModelIndex = entry.index();
			timestamp = entry.startTick() + offset;
			final StaffPlaybackTimeline.Context context = entry.context();
			clef = context.clef();
			keySignature = context.keySignature();
			barKeySignature = new KeySignature(context.barKeySignature());
			barLength = context.barLength();
			entry.modelElement().accept(this);
			offset = timestamp - entry.endTick();
		}
	}

	void setAutomation(final AutomationTimeline automation, final List<Long> sampleTicks) {
		this.automation = automation;
		this.automationSampleTicks = sampleTicks == null ? List.of() : sampleTicks;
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

	@Override
	public void visitNote(final Note note) {
		if (note.isGrace()) {
			if (note.isMuted()) {
				return;
			}
			// NWC (measured on its MIDI export): a grace takes no written time; it
			// sounds for 1/4 of its written value in the window stolen from the
			// head of the note that follows it
			final long written = computeDuration(note.getDuration());
			final long length = soundingLength(note, Math.max(1, written / 4));
			final long start = timestamp + graceDelay;
			final int n = note.getPositionCount();
			tiePitch.beginElement();
			for (int i = 0; i < n; i++) {
				final int midiNote = tiePitch.resolve(clef, barKeySignature, note.getPosition(i), note.getAccidental(i),
						false, note.isTie() || note.isTie(i));
				playNote(new NoteSpan(midiNote, start, start + length, start + length, note.isTie() || note.isTie(i),
						velocityFactor(note)));
			}
			tiePitch.endElement();
			graceDelay += length;
			return;
		}
		final long duration = computeDuration(note.getDuration());
		final long start = timestamp + graceDelay;
		graceDelay = 0;
		final long end = timestamp + duration;
		if (note.isMuted()) {
			messages.addUiMessage(start);
			messages.addUiMessage(end);
			tiePitch.breakTies();
			finalizeOrphanTies(start);
			timestamp = end;
			return;
		}
		final long soundingEnd = start + soundingLength(note, duration);

		final int n = note.getPositionCount();
		tiePitch.beginElement();
		for (int i = 0; i < n; i++) {
			final int midiNote = tiePitch.resolve(clef, barKeySignature, note.getPosition(i), note.getAccidental(i),
					false, note.isTie() || note.isTie(i));
			playNote(new NoteSpan(midiNote, start, soundingEnd, end, note.isTie() || note.isTie(i), velocityFactor(note)));
		}
		tiePitch.endElement();

		// a tie chain not extended by this element is broken: end it at its
		// current extent
		finalizeOrphanTies(start);

		timestamp = end;
	}

	public void addNoteOnOff(final int midiNote, final long start, final long end, final int velocityFactor) {
		LOGGER.debug("Adding note {} {}-{}", midiNote, start, end);

		try {
			messages.addShortMessage(device, start, ShortMessage.NOTE_ON, channel, midiNote,
					getVelocity(start, velocityFactor));
			messages.addShortMessage(device, end, ShortMessage.NOTE_OFF, channel, midiNote, 0);
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not play note", e);
		}
	}

	private int getVelocity(final long tick, final int velocityFactor) {
		int velocity;
		if (automation != null) {
			final double ramped = automation.valueAt(AutomationTarget.NOTE_VELOCITY, tick, Double.NaN);
			if (!Double.isNaN(ramped)) {
				velocity = (int) Math.round(ramped);
			} else {
				velocity = currentBaseVelocity();
			}
		} else {
			velocity = currentBaseVelocity();
		}
		return Math.min(127, Math.max(0, velocity) * velocityFactor / 100);
	}

	private int currentBaseVelocity() {
		final int[] vel = velocities.get(device);
		return vel == null ? 64 : vel[channel];
	}

	/**
	 * Emits the note-on/off pair for one pitch, merging ties: a tied note starts a
	 * chain (on without off) or continues one (no new on, chain extended); the
	 * note-off is only emitted when the chain ends.
	 *
	 * @param soundingEnd when the note stops sounding if it is a plain note (NWC
	 *                    plays standard notes at 3/4 of their value, slurred notes
	 *                    at full value)
	 * @param chainEnd    full written end of this note, used as the tie chain
	 *                    extent (a tied note plays its full value)
	 */
	private record NoteSpan(int midiNote, long start, long soundingEnd, long chainEnd, boolean tie,
			int velocityFactor) {
	}

	private void playNote(final NoteSpan span) {
		final int midiNote = span.midiNote();
		final long start = span.start();
		final long soundingEnd = span.soundingEnd();
		final long chainEnd = span.chainEnd();
		final boolean tie = span.tie();
		final int velocityFactor = span.velocityFactor();
		final PendingTie pending = pendingTies.get(midiNote);
		if (pending != null) {
			// this note continues the tied chain started earlier
			pending.end = chainEnd;
			if (!tie) {
				addNoteOff(midiNote, pending.end);
				pendingTies.remove(midiNote);
			}
			return;
		}
		if (tie) {
			addNoteOn(midiNote, start, velocityFactor);
			pendingTies.put(midiNote, new PendingTie(chainEnd));
			return;
		}
		addNoteOnOff(midiNote, start, soundingEnd, velocityFactor);
	}

	/**
	 * NWC plays standard notes at about 3/4 of their written value. On top of that
	 * rule: slurred and tenuto notes play at full value, staccato at half value,
	 * staccatissimo at a quarter. Slur wins over tenuto, staccatissimo wins over
	 * staccato.
	 */
	private static long soundingLength(final SoundingElement element, final long duration) {
		if (element.isSlur() || element.isArticulation(Articulation.TENUTO)) {
			return duration;
		}
		if (element.isArticulation(Articulation.STACCATISSIMO)) {
			return Math.max(1, duration / 4);
		}
		if (element.isArticulation(Articulation.STACCATO)) {
			return Math.max(1, duration / 2);
		}
		return duration * 3 / 4;
	}

	/**
	 * Accent plays at 5/4 velocity; marcato (the stronger NWC articulation) at 3/2,
	 * which wins if both are present.
	 */
	private static int velocityFactor(final SoundingElement element) {
		return element.isArticulation(Articulation.MARCATO) ? 150
				: element.isArticulation(Articulation.ACCENT) ? 125 : 100;
	}

	private void addNoteOn(final int midiNote, final long start, final int velocityFactor) {
		try {
			messages.addShortMessage(device, start, ShortMessage.NOTE_ON, channel, midiNote,
					getVelocity(start, velocityFactor));
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not play note", e);
		}
	}

	private void addNoteOff(final int midiNote, final long end) {
		try {
			messages.addShortMessage(device, end, ShortMessage.NOTE_OFF, channel, midiNote, 0);
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not play note", e);
		}
	}

	/**
	 * Finalizes tie chains that were not continued by the element starting at the
	 * given time (broken tie: no same-pitch note followed).
	 */
	private void finalizeOrphanTies(final long elementStart) {
		final Iterator<Map.Entry<Integer, PendingTie>> iterator = pendingTies.entrySet().iterator();
		while (iterator.hasNext()) {
			final Map.Entry<Integer, PendingTie> entry = iterator.next();
			if (entry.getValue().end <= elementStart) {
				addNoteOff(entry.getKey(), entry.getValue().end);
				iterator.remove();
			}
		}
	}

	/**
	 * Emits the pending note-offs for tie chains left open at the end of a staff.
	 */
	void finalizeTies() {
		for (final Map.Entry<Integer, PendingTie> entry : pendingTies.entrySet()) {
			addNoteOff(entry.getKey(), entry.getValue().end);
		}
		pendingTies.clear();
	}

	@Override
	public void visitRest(final Rest rest) {
		graceDelay = 0;
		finalizeOrphanTies(timestamp);
		// UI triggers at both ends: the rest itself has no MIDI message to
		// piggyback on
		messages.addUiMessage(timestamp);
		timestamp += DurationTiming.isFullMeasureRest(rest.getDuration()) ? barLength
				: computeDuration(rest.getDuration());
		messages.addUiMessage(timestamp);
	}

	public long computeDuration(final Duration itemDuration) {
		return PlaybackTiming.computeDuration(itemDuration);
	}

	public long getDuration(final NoteDuration noteDuration, final long num, final long den) {
		return PlaybackTiming.getDuration(noteDuration, num, den);
	}

	@Override
	public void visitBoundary(final Boundary boundary) {
		// layout only, no musical effect
	}

	@Override
	public void visitMarker(final Marker marker) {
		// rendering metadata only, no musical effect
	}

	@Override
	public void visitRestChord(final RestChord restChord) {
		final Chord chord = restChord.getChord();
		final long duration = computeDuration(chord.getDuration());
		final long duration2 = chord.getDuration2() == null ? duration : computeDuration(chord.getDuration2());
		final long start = timestamp + graceDelay;
		graceDelay = 0;
		final long end2 = start + duration2;
		final long nextTimestamp = Math.min(start + duration, end2);
		if (chord.isMuted()) {
			messages.addUiMessage(start);
			messages.addUiMessage(nextTimestamp);
			tiePitch.breakTies();
			finalizeOrphanTies(start);
			timestamp = nextTimestamp;
			return;
		}
		final long soundingEnd2 = start + soundingLength(chord, duration2);
		final int velocityFactor = velocityFactor(chord);
		tiePitch.beginElement();
		for (int i = 0; i < chord.getPosition2Count(); i++) {
			final int midiNote = tiePitch.resolve(clef, barKeySignature, chord.getPosition2(i),
					chord.getAccidental2(i), true, chord.isTie() || chord.isTie2(i));
			playNote(new NoteSpan(midiNote, start, soundingEnd2, end2, chord.isTie() || chord.isTie2(i),
					velocityFactor));
		}
		tiePitch.endElement();
		timestamp = nextTimestamp;
		finalizeOrphanTies(start);
	}

	@Override
	public void visitFlow(final Flow flow) {
		// playback navigation is implemented in a later phase
	}

	@Override
	public void visitBar(final Bar standardBar) {
		barKeySignature.copy(keySignature);
	}

	@Override
	public void visitMultiRestBar(final MultiRestBar multiRestStartBar) {
		// one UI trigger per bar (viewer mode will restyle the display per bar)
		for (int bar = 0; bar < multiRestStartBar.getBarCount(); bar++) {
			messages.addUiMessage(timestamp + bar * barLength);
		}
		timestamp += multiRestStartBar.getBarCount() * barLength;
		messages.addUiMessage(timestamp);
	}

	@Override
	public void visitTimeSignature(final TimeSignature timeSignature) {
		barLength = timeSignature.getBeats() * getDuration(timeSignature.getBeatValue(), 1, 1);
	}

	@Override
	public void visitChord(final Chord chord) {
		if (chord.isGrace()) {
			if (chord.isMuted()) {
				return;
			}
			// same grace rule as notes (see visitNote)
			final long written = computeDuration(chord.getDuration());
			final long length = soundingLength(chord, Math.max(1, written / 4));
			final long start = timestamp + graceDelay;
			final int n = chord.getPositionCount();
			tiePitch.beginElement();
			for (int i = 0; i < n; i++) {
				final int midiNote = tiePitch.resolve(clef, barKeySignature, chord.getPosition(i),
						chord.getAccidental(i), false, chord.isTie() || chord.isTie(i));
				playNote(new NoteSpan(midiNote, start, start + length, start + length, chord.isTie() || chord.isTie(i),
						velocityFactor(chord)));
			}
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				final int midiNote = tiePitch.resolve(clef, barKeySignature, chord.getPosition2(i),
						chord.getAccidental2(i), true, chord.isTie() || chord.isTie2(i));
				playNote(new NoteSpan(midiNote, start, start + length, start + length, chord.isTie() || chord.isTie2(i),
						velocityFactor(chord)));
			}
			tiePitch.endElement();
			graceDelay += length;
			return;
		}
		final long duration = computeDuration(chord.getDuration());
		final long start = timestamp + graceDelay;
		graceDelay = 0;
		final long end = timestamp + duration;
		final Duration secondaryDuration = chord.getDuration2() == null ? chord.getDuration() : chord.getDuration2();
		final long duration2 = computeDuration(secondaryDuration);
		final long end2 = timestamp + duration2;
		final long nextTimestamp = Math.min(end, end2);
		if (chord.isMuted()) {
			messages.addUiMessage(start);
			messages.addUiMessage(nextTimestamp);
			tiePitch.breakTies();
			finalizeOrphanTies(start);
			timestamp = nextTimestamp;
			return;
		}
		final long soundingEnd = start + soundingLength(chord, duration);
		final int velocityFactor = velocityFactor(chord);

		final int n = chord.getPositionCount();
		tiePitch.beginElement();
		for (int i = 0; i < n; i++) {
			final int midiNote = tiePitch.resolve(clef, barKeySignature, chord.getPosition(i),
					chord.getAccidental(i), false, chord.isTie() || chord.isTie(i));
			playNote(new NoteSpan(midiNote, start, soundingEnd, end, chord.isTie() || chord.isTie(i), velocityFactor));
		}

		final int n2 = chord.getPosition2Count();
		if (n2 > 0) {
			final long soundingEnd2 = start + soundingLength(chord, duration2);
			for (int i = 0; i < n2; i++) {
				final int midiNote = tiePitch.resolve(clef, barKeySignature, chord.getPosition2(i),
						chord.getAccidental2(i), true, chord.isTie() || chord.isTie2(i));
				playNote(new NoteSpan(midiNote, start, soundingEnd2, end2, chord.isTie() || chord.isTie2(i),
						velocityFactor));
			}
		}
		tiePitch.endElement();
		timestamp = nextTimestamp;
		finalizeOrphanTies(start);
	}

	@Override
	public void visitTempo(final Tempo tempo) {
		final int tempoBPM = tempo.getTempo();
		final Duration tempoBeat = tempo.getBase();
		messages.addMessage(new PlayerTempoChangeMessage(tempoBPM, tempoBeat, timestamp), timestamp);
	}

	@Override
	public void visitDynamic(final Dynamic dynamic) {
		velocities.computeIfAbsent(device,
				d -> new int[] { 64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 64 })[channel] = dynamic
						.getVelocity();
		if (dynamic.isVolumeOverridden()) {
			final Integer volume = dynamic.getVolumeOverride();
			if (volume != null && (automation == null
					|| !automation.hasCurveAt(AutomationTarget.controlChange(7), timestamp))) {
				emitControlChange(timestamp, 7, volume);
			}
		}
	}

	@Override
	public void visitDynamicVariance(final DynamicVariance dynamicVariance) {
		// curves are precomputed by DynamicAutomationPlanner
	}

	void finishStaff() {
		if (automation == null) {
			return;
		}
		AutomationEmitter.emit(automation, automationSampleTicks, new AutomationEmitter.Sink() {
			@Override
			public void controlChange(final long tick, final int controller, final int value) {
				emitControlChange(tick, controller, value);
			}

			@Override
			public void tempoChange(final long tick, final int bpm) {
				final Duration beat = new Duration();
				beat.setDuration(NoteDuration.QUARTER);
				messages.addMessage(new PlayerTempoChangeMessage(bpm, beat, tick), tick);
			}

			@Override
			public void pitchBend(final long tick, final int value) {
				emitPitchBend(tick, value);
			}
		});
	}

	private void emitControlChange(final long tick, final int controller, final int value) {
		try {
			messages.addShortMessage(device, tick, ShortMessage.CONTROL_CHANGE, channel, controller, value);
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not emit control change", e);
		}
	}

	private void emitPitchBend(final long tick, final int value) {
		try {
			messages.addShortMessage(device, tick, ShortMessage.PITCH_BEND, channel, value & 0x7f, (value >> 7) & 0x7f);
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not emit pitch bend", e);
		}
	}

	@Override
	public void visitSustainPedal(final SustainPedal sustainPedal) {
		final long[] timestamps = sustainDownTimestamps.computeIfAbsent(device,
				d -> new long[] { -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L });
		try {
			switch (sustainPedal.getStatus()) {
			case Down:
				final long end = timestamps[channel];
				final long downTimestamp = timestamp - end > NoteDuration.Tick.SIXTEENTH ? timestamp
						: timestamp + NoteDuration.Tick.THIRTY_SECOND;
				messages.addShortMessage(device, downTimestamp, ShortMessage.CONTROL_CHANGE, channel, CC_SUSTAIN_PEDAL,
						127);
				timestamps[channel] = downTimestamp;
				break;
			case Released:
				final long start = timestamps[channel];
				final long upTimestamp = timestamp - start > NoteDuration.Tick.SIXTEENTH
						? timestamp - NoteDuration.Tick.THIRTY_SECOND
						: timestamp;
				messages.addShortMessage(device, upTimestamp, ShortMessage.CONTROL_CHANGE, channel, CC_SUSTAIN_PEDAL,
						0);
				timestamps[channel] = upTimestamp;
				break;
			default:
				throw new RuntimeException("BUG");
			}
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not play sustain pedal", e);
		}
	}

	@Override
	public void visitEnding(final Ending ending) {
		// no musical effect
	}

	@Override
	public void visitText(final Text text) {
		// no musical effect, timeless
	}

	@Override
	public void visitTempoVariance(final TempoVariance tempoVariance) {
		final long pause = PlaybackTiming.pauseDuration(tempoVariance);
		if (pause > 0) {
			messages.addUiMessage(timestamp);
			timestamp += pause;
			messages.addUiMessage(timestamp);
		}
		// tempo curves are precomputed by TempoAutomationPlanner
	}

	@Override
	public void visitInstrumentChange(final InstrumentChange instrumentChange) {
		emitInstrumentChange(instrumentChange.getInstrument());
	}

	@Override
	public void visitMpc(final Mpc mpc) {
		// controller curves are precomputed by MpcAutomationPlanner
	}

	private void emitInstrumentChange(final StaffInstrument instrument) {
		if (instrument == null) {
			return;
		}
		try {
			if (instrument.isSendBankSelect()) {
				messages.addShortMessage(device, timestamp, ShortMessage.CONTROL_CHANGE, channel, 0,
						instrument.getBankMSB());
				messages.addShortMessage(device, timestamp, ShortMessage.CONTROL_CHANGE, channel, 32,
						instrument.getBankLSB());
			}
			if (instrument.isSendPatch()) {
				messages.addShortMessage(device, timestamp, ShortMessage.PROGRAM_CHANGE, channel,
						instrument.getPatch(), 0);
			}
		} catch (final InvalidMidiDataException e) {
			LOGGER.warn("Could not change instrument", e);
		}
	}


	@Override
	public void visitUserObject(final UserObject userObject) {
		if (pluginRuntime == null || currentStaff == null) {
			return;
		}
		final PluginPlaybackContext context = new PluginPlaybackContext(timestamp, clef, barKeySignature,
				barLength, currentBaseVelocity(), NoteDuration.Tick.QUARTER, new PluginPlaybackContext.PlaybackSink() {
					@Override
					public void note(final long startTick, final long durationTicks, final int midiNote,
							final int velocity) {
						try {
							messages.addShortMessage(device, startTick, ShortMessage.NOTE_ON, channel, midiNote,
									Math.max(0, Math.min(127, velocity)));
							messages.addShortMessage(device, startTick + Math.max(1, durationTicks),
									ShortMessage.NOTE_OFF, channel, midiNote, 0);
							messages.addUiMessage(startTick);
						} catch (final InvalidMidiDataException e) {
							LOGGER.warn("Could not play plugin note", e);
						}
					}

					@Override
					public void midi(final long startTick, final int command, final int data1,
							final int data2) {
						try {
							messages.addShortMessage(device, startTick, command, channel, data1, data2);
						} catch (final InvalidMidiDataException e) {
							LOGGER.warn("Could not play plugin MIDI message", e);
						}
					}
				});
		pluginRuntime.play(userObject, currentStaff, currentModelIndex, context);
	}

}
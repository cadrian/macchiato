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
package net.cadrian.macchiatogui.gui.editor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.AccidentalMark;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.ElementStyle;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.gui.editor.element.FlowElement;
import net.cadrian.macchiatogui.gui.editor.element.GraceKind;
import net.cadrian.macchiatogui.gui.editor.element.InstrumentChangeElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.MarkerElement;
import net.cadrian.macchiatogui.gui.editor.element.LyricSyllable;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadSpec;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.RestChordElement;
import net.cadrian.macchiatogui.gui.editor.element.RestItem;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.TextElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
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
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.VisitableElementVisitor;

public class NoteEditorBuider implements VisitableElementVisitor {

	private static final Logger LOGGER = LoggerFactory.getLogger(NoteEditorBuider.class);

	private final ApplicationContext context;
	private final MusicFont musicFont;
	private final ScoreEditor scoreEditor;
	private final Score score;
	private StaffEditor staffEditor;

	private ClefElement lastClef;
	private KeySignatureElement lastKeySignature;
	private MusicalElementsGroup currentBeamGroup;
	// grace notes beam with their own group, never mixed with main notes
	private MusicalElementsGroup currentGraceBeamGroup;
	private MusicalElementsGroup currentTupletGroup;

	private long time;
	private boolean bar;

	private EndingElement pendingEnding;
	private Marker pendingArticulationMarker;
	private Marker pendingSlurMarker;
	private Marker pendingTripletMarker;

	private SlurTieLinker slurTieLinker;

	private Map<SoundingElement, Boolean> beamGroupStemUp = new IdentityHashMap<>();
	private Set<SoundingElement> invalidBeamMembers = Collections.newSetFromMap(new IdentityHashMap<>());

	private TimeSignature currentTimeSignature = new TimeSignature();
	private Map<VisibleElement, List<LyricSyllable>> lyricPlan = Map.of();

	private HairpinPlanner hairpinPlanner;

	NoteEditorBuider(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this(context, scoreEditor, scoreEditor.getScore());
	}

	public NoteEditorBuider(final ApplicationContext context, final Score score) {
		this(context, null, score);
	}

	private NoteEditorBuider(final ApplicationContext context, final ScoreEditor scoreEditor, final Score score) {
		this.context = context;
		musicFont = context.getMusicFont();
		this.scoreEditor = scoreEditor;
		this.score = score;
	}

	void fillEditor(final Score score) {
		final int ns = score.getStaffCount();
		for (int s = 0; s < ns; s++) {
			fillStaff(s, scoreEditor.addStaff(), score);
		}
	}

	public void fillStaff(final int staffIndex, final StaffEditor target) {
		fillStaff(staffIndex, target, score);
	}

	private void fillStaff(final int staffIndex, final StaffEditor target, final Score score) {
		LOGGER.debug("Staff #{}", staffIndex + 1);
		bar = true;
		time = 0;
		lastClef = null;
		lastKeySignature = null;
		currentBeamGroup = null;
		currentGraceBeamGroup = null;
		currentTupletGroup = null;
		hairpinPlanner = new HairpinPlanner(musicFont);
		slurTieLinker = new SlurTieLinker();
		final Staff staff = score.getStaff(staffIndex);
		context.getPluginRuntime().auditStaff(staff);
		staffEditor = target;
		staffEditor.setModelStaff(staff);
		staffEditor.setName(staff.getName());
		staffEditor.setLabel(staff.getLabel());
		staffEditor.setLabelAddr(staff.getLabelAbbr());
		staffEditor.setGroup(staff.getGroup());
		staffEditor.setProperties(staff.getProperties());
		staffEditor.setLyrics(staff.getLyrics());
		lyricPlan = LyricPlanner.plan(staff);
		beamGroupStemUp = new IdentityHashMap<>();
		invalidBeamMembers = Collections.newSetFromMap(new IdentityHashMap<>());
		analyzeBeamGroups(staff, beamGroupStemUp, invalidBeamMembers);

		// Add a first bar on the left of the staff
		final Bar startBar = new Bar();
		startBar.setExcludeFromBarCount(true);
		staffEditor.addElement(new BarElement(time, musicFont, startBar, true));

		final int ne = staff.getElementsCount();
		for (int e = 0; e < ne; e++) {
			staff.getElement(e).accept(this);
		}
		staff.getClosingBar().accept(this);
		staffEditor.setHairpins(hairpinPlanner.finish());
		slurTieLinker.finish();
	}

	/**
	 * A beam group must use a single, shared stem direction for all its notes —
	 * never mixed per-note — or the beam/stem drawing geometry breaks down (see
	 * design.md, "extreme-pitch-leap beam" investigation). Convention used here
	 * (matching NWC): whichever note in the group is furthest from the middle line
	 * (position 0) decides the direction for the whole group. Only applies to notes
	 * whose own stem direction is AUTO — an explicit per-note Stem=Up/Down override
	 * is still respected for that note.
	 *
	 * Also detects malformed beam sequences — a group that starts with First but
	 * never reaches a proper End (e.g. ends on Middle, or the staff ends
	 * mid-group). Real NWC would never emit such a sequence; when it happens anyway
	 * (e.g. hand-edited or malformed input), the group is treated as if the beam
	 * markers weren't there at all — every member note falls back to individual
	 * flagged-note rendering instead of being drawn as a beam.
	 */
	private void analyzeBeamGroups(final Staff staff, final Map<SoundingElement, Boolean> stemUpResult,
			final Set<SoundingElement> invalidResult) {
		final List<SoundingElement> currentGroup = new ArrayList<>();
		final int ne = staff.getElementsCount();
		for (int e = 0; e < ne; e++) {
			final VisibleElement element = staff.getElement(e);
			if (!(element instanceof final SoundingElement sounding)) {
				continue;
			}
			final BeamPosition beam = sounding.getBeamPosition();
			if (beam == null) {
				continue;
			}
			switch (beam) {
			case FIRST:
				if (!currentGroup.isEmpty()) {
					// Previous group never reached a proper End — malformed.
					invalidResult.addAll(currentGroup);
				}
				currentGroup.clear();
				currentGroup.add(sounding);
				break;
			case MIDDLE:
				currentGroup.add(sounding);
				break;
			case END:
				currentGroup.add(sounding);
				resolveBeamGroupStemDirection(currentGroup, stemUpResult);
				currentGroup.clear();
				break;
			default:
				break;
			}
		}
		if (!currentGroup.isEmpty()) {
			// Reached the end of the staff without a proper End — malformed.
			invalidResult.addAll(currentGroup);
		}
	}

	/**
	 * Returns the position (relative to the middle line) furthest from the middle
	 * line (position 0) across all noteheads of a sounding element — for a single
	 * {@link Note}, that's just its one position; for a {@link Chord}, the most
	 * extreme of all its noteheads. Used to decide stem direction by the "furthest
	 * note wins" convention.
	 */
	static float furthestPosition(final SoundingElement sounding) {
		float furthest = 0;
		final int n = sounding.getPositionCount();
		for (int p = 0; p < n; p++) {
			final float position = sounding.getPosition(p);
			if (Math.abs(position) > Math.abs(furthest)) {
				furthest = position;
			}
		}
		return furthest;
	}

	private void resolveBeamGroupStemDirection(final List<SoundingElement> group,
			final Map<SoundingElement, Boolean> result) {
		if (group.size() < 2) {
			return; // nothing to unify
		}
		float furthestPosition = 0;
		for (final SoundingElement sounding : group) {
			final float position = furthestPosition(sounding);
			if (Math.abs(position) > Math.abs(furthestPosition)) {
				furthestPosition = position;
			}
		}
		final boolean up = furthestPosition < 0;
		for (final SoundingElement sounding : group) {
			if (sounding.getStemDirection() == StemDirection.AUTO) {
				result.put(sounding, up);
			}
		}
	}

	/** Attaches the element to a beam group; graces use their own group state. */
	private void attachBeamGroup(final BeamPosition beam, final PositionedMusicalElement newNote, final boolean grace) {
		switch (beam) {
		case FIRST -> setCurrentBeamGroup(newNote.createBeamGroup(), grace);
		case MIDDLE -> {
			if (getCurrentBeamGroup(grace) == null) {
				setCurrentBeamGroup(newNote.createBeamGroup(), grace);
			}
			newNote.addToBeamGroup(getCurrentBeamGroup(grace));
		}
		case END -> {
			if (getCurrentBeamGroup(grace) != null) {
				newNote.addToBeamGroup(getCurrentBeamGroup(grace));
			}
			setCurrentBeamGroup(null, grace);
		}
		default -> {
		}
		}
	}

	private MusicalElementsGroup getCurrentBeamGroup(final boolean grace) {
		return grace ? currentGraceBeamGroup : currentBeamGroup;
	}

	private void setCurrentBeamGroup(final MusicalElementsGroup group, final boolean grace) {
		if (grace) {
			currentGraceBeamGroup = group;
		} else {
			currentBeamGroup = group;
		}
	}

	private void attachTuplet(final Duration duration, final PositionedMusicalElement element, final boolean grace) {
		if (grace || duration == null) {
			return;
		}
		final TupletPosition tupletPosition = duration.getTupletPosition();
		if (tupletPosition == null) {
			return;
		}
		switch (tupletPosition) {
		case FIRST -> currentTupletGroup = element.createTupletGroup();
		case MIDDLE -> {
			if (currentTupletGroup != null) {
				element.addToTupletGroup(currentTupletGroup);
			}
		}
		case END -> {
			if (currentTupletGroup != null) {
				element.addToTupletGroup(currentTupletGroup, duration.getTupletDivisor());
				currentTupletGroup = null;
			}
		}
		}
	}

	@Override
	public void visitChord(final Chord chord) {
		LOGGER.debug("    Chord: {}", chord);

		final boolean splitStem = chord.getPosition2Count() > 0;
		final StemPosition stemPosition;
		final StemDirection stemDirection;
		if (!splitStem && chord.getDuration().getDuration() == NoteDuration.WHOLE) {
			stemPosition = null;
			stemDirection = null;
		} else {
			stemDirection = chord.getStemDirection();
			switch (stemDirection) {
			case DOWN:
				stemPosition = StemPosition.LEFT;
				break;
			case UP:
				stemPosition = StemPosition.RIGHT;
				break;
			case AUTO: {
				final Boolean groupUp = beamGroupStemUp.get(chord);
				final boolean up = splitStem ? splitStemPrimaryUp(chord)
						: groupUp != null ? groupUp : furthestPosition(chord) < 0;
				stemPosition = up ? StemPosition.RIGHT : StemPosition.LEFT;
				break;
			}
			default:
				throw new IllegalStateException("unexpected stem direction");
			}
		}
		final StemPosition secondaryStemPosition = splitStem ? opposite(stemPosition) : null;
		final StemDirection secondaryStemDirection = splitStem ? secondaryStemDirection(chord) : null;

		final PositionedMusicalElement newNote = new PositionedMusicalElement(time, musicFont, ElementStyle.of(chord),
				PositionedMusicalElement.LayoutSpec.of(chord));
		newNote.setModelElement(chord);
		newNote.setLyrics(lyricPlan.get(chord));
		final boolean grace = chord.isGrace();
		newNote.setGrace(grace);
		staffEditor.addElement(newNote);
		bindPendingMarkers(newNote);
		hairpinPlanner.onSounding(chord, newNote);
		newNote.setArticulations(chord.getArticulations());
		slurTieLinker.onSounding(chord, newNote, stemPosition == null ? null : stemPosition == StemPosition.RIGHT);

		final int np = chord.getPositionCount();
		for (int p = 0; p < np; p++) {
			final NoteHeadItem noteHeadItem = new NoteHeadItem(musicFont,
					NoteHeadSpec.builder()
						.position(chord.getPosition(p))
						.duration(chord.getDuration())
						.accidental(AccidentalMark.of(chord.getAccidental(p), chord.isCourtesyAccidental(p)))
						.stemPosition(stemPosition)
						.stemDirection(chord.getStemDirection())
						.grace(GraceKind.of(grace))
						.noteheadColor(chord.getNoteheadColor())
						.noteheadShape(chord.getNoteheadShape())
						.build());
			newNote.addItem(noteHeadItem);
		}

		final Duration duration2 = chord.getDuration2() != null ? chord.getDuration2() : chord.getDuration();
		final int secondaryCount = chord.getPosition2Count();
		for (int i = 0; i < secondaryCount; i++) {
			final NoteHeadItem noteHeadItem2 = new NoteHeadItem(musicFont,
					NoteHeadSpec.builder()
						.position(chord.getPosition2(i))
						.duration(duration2)
						.accidental(AccidentalMark.of(chord.getAccidental2(i), chord.isCourtesyAccidental2(i)))
						.stemPosition(secondaryStemPosition)
						.stemDirection(secondaryStemDirection)
						.grace(GraceKind.of(grace))
						.noteheadColor(chord.getNoteheadColor())
						.noteheadShape(chord.getNoteheadShape())
						.build());
			newNote.addItem(noteHeadItem2);
		}
		if (splitStem) {
			final List<NoteHeadItem> heads = newNote.getNoteHeads();
			for (int p = 0; p < np; p++) {
				heads.get(p).setStemPosition(stemPosition);
			}
			for (int i = 0; i < secondaryCount; i++) {
				heads.get(np + i).setStemPosition(secondaryStemPosition);
			}
		}

		final BeamPosition beam = chord.getBeamPosition();
		if (beam != null && !invalidBeamMembers.contains(chord)) {
			attachBeamGroup(beam, newNote, grace);
		}

		attachTuplet(chord.getDuration(), newNote, grace);

		// a grace chord takes no written time (see visitNote)
		if (!grace) {
			time += newNote.getDuration();
		}
		bar = false;
	}

	private static boolean splitStemPrimaryUp(final Chord chord) {
		float primaryTop = -Float.MAX_VALUE;
		for (int i = 0; i < chord.getPositionCount(); i++) {
			primaryTop = Math.max(primaryTop, chord.getPosition(i));
		}
		float secondaryTop = -Float.MAX_VALUE;
		for (int i = 0; i < chord.getPosition2Count(); i++) {
			secondaryTop = Math.max(secondaryTop, chord.getPosition2(i));
		}
		return primaryTop >= secondaryTop;
	}

	private static StemPosition opposite(final StemPosition stemPosition) {
		return stemPosition == StemPosition.RIGHT ? StemPosition.LEFT : StemPosition.RIGHT;
	}

	private static StemDirection secondaryStemDirection(final Chord chord) {
		return switch (chord.getStemDirection()) {
		case UP -> StemDirection.DOWN;
		case DOWN -> StemDirection.UP;
		case AUTO -> StemDirection.AUTO;
		};
	}

	@Override
	public void visitClef(final Clef clef) {
		LOGGER.debug("    Clef: {}", clef);
		final ClefElement clefElement = new ClefElement(time, musicFont, clef, !bar);
		staffEditor.addElement(clefElement);
		lastClef = clefElement;
		slurTieLinker.onClef(clefElement);
		bar = false;
	}

	@Override
	public void visitKeySignature(final KeySignature keySignature) {
		LOGGER.debug("    Key Signature: {}", keySignature);
		final KeySignatureElement newKeySignature = new KeySignatureElement(time, musicFont, keySignature);
		newKeySignature.setPrevious(lastKeySignature);
		newKeySignature.setClef(lastClef);
		staffEditor.addElement(newKeySignature);
		lastKeySignature = newKeySignature;
		bar = false;
	}

	@Override
	public void visitNote(final Note note) {
		LOGGER.debug("    Note: {}", note);

		final StemPosition stemPosition;
		final StemDirection stemDirection;
		switch (note.getDuration().getDuration()) {
		case WHOLE:
			stemPosition = null;
			stemDirection = null;
			break;
		default:
			stemDirection = note.getStemDirection();
			switch (stemDirection) {
			case DOWN:
				stemPosition = StemPosition.LEFT;
				break;
			case UP:
				stemPosition = StemPosition.RIGHT;
				break;
			case AUTO: {
				final Boolean groupUp = beamGroupStemUp.get(note);
				final boolean up = groupUp != null ? groupUp : note.getPosition(0) < 0;
				stemPosition = up ? StemPosition.RIGHT : StemPosition.LEFT;
				break;
			}
			default:
				throw new IllegalStateException("unexpected stem direction");
			}
		}

		final PositionedMusicalElement newNote = new PositionedMusicalElement(time, musicFont, ElementStyle.of(note),
				PositionedMusicalElement.LayoutSpec.of(note));
		newNote.setModelElement(note);
		newNote.setLyrics(lyricPlan.get(note));
		final boolean grace = note.isGrace();
		newNote.setGrace(grace);
		staffEditor.addElement(newNote);
		bindPendingMarkers(newNote);
		hairpinPlanner.onSounding(note, newNote);
		newNote.setArticulations(note.getArticulations());
		slurTieLinker.onSounding(note, newNote, stemPosition == null ? null : stemPosition == StemPosition.RIGHT);

		final NoteHeadItem noteHeadItem = new NoteHeadItem(musicFont,
				NoteHeadSpec.builder()
					.position(note.getPosition(0))
					.duration(note.getDuration())
					.accidental(AccidentalMark.of(note.getAccidental(0), note.isCourtesyAccidental(0)))
					.stemPosition(stemPosition)
					.stemDirection(note.getStemDirection())
					.grace(GraceKind.of(grace))
					.noteheadColor(note.getNoteheadColor())
					.noteheadShape(note.getNoteheadShape())
					.build());
		newNote.addItem(noteHeadItem);

		final BeamPosition beam = note.getBeamPosition();
		if (beam != null && !invalidBeamMembers.contains(note)) {
			attachBeamGroup(beam, newNote, grace);
		}

		attachTuplet(note.getDuration(), newNote, grace);

		// a grace note takes no written time: it steals from the note that
		// follows it, so staff durations stay in sync across staves
		if (!grace) {
			time += newNote.getDuration();
		}
		bar = false;
	}

	@Override
	public void visitRest(final Rest rest) {
		LOGGER.debug("    Rest: {}", rest);
		hairpinPlanner.onRest();
		slurTieLinker.reset();
		final PositionedMusicalElement newRest = new PositionedMusicalElement(time, musicFont, ElementStyle.of(rest),
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		newRest.setModelElement(rest);
		newRest.setLyrics(lyricPlan.get(rest));
		staffEditor.addElement(newRest);

		final RestItem restItem = new RestItem(musicFont, rest.getPosition(0), rest.getDuration(), null);
		newRest.addItem(restItem);
		if (DurationTiming.isFullMeasureRest(rest.getDuration())) {
			newRest.overrideDuration(DurationTiming.fullBarTicks(currentTimeSignature));
		}
		attachTuplet(rest.getDuration(), newRest, false);

		time += newRest.getDuration();
		bar = false;
	}

	@Override
	public void visitRestChord(final RestChord restChord) {
		LOGGER.debug("    RestChord: {}", restChord);
		final RestChordElement element = new RestChordElement(time, musicFont, restChord);
		staffEditor.addElement(element);
		time += element.getDuration();
		bar = false;
	}

	@Override
	public void visitFlow(final Flow flow) {
		LOGGER.debug("    Flow: {}", flow);
		staffEditor.addElement(new FlowElement(time, musicFont, flow));
	}

	@Override
	public void visitMarker(final Marker marker) {
		LOGGER.debug("    Marker: {}", marker);
		staffEditor.addElement(new MarkerElement(time, musicFont, marker));
		if (marker.isTarget(MarkerTarget.ARTICULATION)) {
			pendingArticulationMarker = marker;
		}
		if (marker.isTarget(MarkerTarget.SLUR)) {
			pendingSlurMarker = marker;
		}
		if (marker.isTarget(MarkerTarget.TRIPLET)) {
			pendingTripletMarker = marker;
		}
	}

	private void bindPendingMarkers(final PositionedMusicalElement element) {
		if (pendingArticulationMarker != null) {
			element.setArticulationMarker(pendingArticulationMarker);
			pendingArticulationMarker = null;
		}
		if (pendingSlurMarker != null) {
			element.setSlurMarker(pendingSlurMarker);
			pendingSlurMarker = null;
		}
		if (pendingTripletMarker != null) {
			element.setTripletMarker(pendingTripletMarker);
			pendingTripletMarker = null;
		}
	}

	@Override
	public void visitBoundary(final Boundary boundary) {
		LOGGER.debug("    Boundary: {}", boundary);
		staffEditor.addElement(new BoundaryElement(time, musicFont, boundary));
	}

	@Override
	public void visitBar(final Bar standardBar) {
		LOGGER.debug("    Standard Bar: {}", standardBar);
		final BarElement barElement = new BarElement(time, musicFont, standardBar);
		staffEditor.addElement(barElement);
		if (pendingEnding != null) {
			pendingEnding.setNextBar(barElement);
			pendingEnding = null;
		}
		bar = true;
	}

	@Override
	public void visitMultiRestBar(final MultiRestBar multiRestBar) {
		LOGGER.debug("    Multi-rest bar: {}", multiRestBar);
		slurTieLinker.reset();

		final MultiBarRestStartElement newMultiBarRestStartElement = new MultiBarRestStartElement(time, context,
				currentTimeSignature, multiRestBar, multiRestBar.getVisibility());
		final MultiBarRestEndElement newMultiBarRestEndElement = newMultiBarRestStartElement.getEndElement();
		staffEditor.addElement(newMultiBarRestStartElement);
		staffEditor.addElement(newMultiBarRestEndElement);
		time += newMultiBarRestStartElement.getDuration();
		bar = false;
	}

	@Override
	public void visitTimeSignature(final TimeSignature timeSignature) {
		LOGGER.debug("    Time signature: {}", timeSignature);
		currentTimeSignature = timeSignature;
		staffEditor.addElement(new TimeSignatureElement(time, musicFont, timeSignature));
		bar = false;
	}

	@Override
	public void visitTempo(final Tempo tempo) {
		LOGGER.debug("    Tempo: {}", tempo);
		staffEditor.addElement(new TempoElement(time, musicFont, tempo));
		bar = false;
	}

	@Override
	public void visitDynamic(final Dynamic dynamic) {
		LOGGER.debug("    Dynamic: {}", dynamic);
		hairpinPlanner.onControl(dynamic.getPosition(0));
		staffEditor.addElement(new DynamicElement(time, musicFont, dynamic));
		bar = false;
	}

	@Override
	public void visitInstrumentChange(final InstrumentChange instrumentChange) {
		LOGGER.debug("    InstrumentChange: {}", instrumentChange);
		staffEditor.addElement(new InstrumentChangeElement(time, musicFont, instrumentChange));
		bar = false;
	}

	@Override
	public void visitMpc(final Mpc mpc) {
		LOGGER.debug("    Mpc: {}", mpc);
		hairpinPlanner.onControl(mpc.getPosition(0));
		staffEditor.addElement(new MpcElement(time, musicFont, mpc));
		bar = false;
	}

	@Override
	public void visitTempoVariance(final TempoVariance tempoVariance) {
		LOGGER.debug("    TempoVariance: {}", tempoVariance);
		hairpinPlanner.onControl(tempoVariance.getPosition(0));
		staffEditor.addElement(new TempoVarianceElement(time, musicFont, tempoVariance));
		bar = false;
	}

	@Override
	public void visitDynamicVariance(final DynamicVariance dynamicVariance) {
		LOGGER.debug("    DynamicVariance: {}", dynamicVariance);
		hairpinPlanner.onControl(dynamicVariance.getPosition(0));
		staffEditor.addElement(new DynamicVarianceElement(time, musicFont, dynamicVariance));
		bar = false;
	}

	@Override
	public void visitSustainPedal(final SustainPedal sustainPedal) {
		LOGGER.debug("    SustainPedal: {}", sustainPedal);
		staffEditor.addElement(new SustainPedalElement(time, musicFont, sustainPedal));
		bar = false;
	}

	@Override
	public void visitEnding(final Ending ending) {
		LOGGER.debug("    Ending: {}", ending);
		final EndingElement endingElement = new EndingElement(time, musicFont, ending);
		staffEditor.addElement(endingElement);
		pendingEnding = endingElement;
	}

	@Override
	public void visitText(final Text text) {
		LOGGER.debug("    Text: {}", text);
		staffEditor.addElement(new TextElement(time, musicFont, text));
		bar = false;
	}

	@Override
	public void visitUserObject(final UserObject userObject) {
		LOGGER.debug("    UserObject: {}", userObject);
		staffEditor.addElement(new UserObjectElement(time, context, userObject));
		bar = false;
	}

}

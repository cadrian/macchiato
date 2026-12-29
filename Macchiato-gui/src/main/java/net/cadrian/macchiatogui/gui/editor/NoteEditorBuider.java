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
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.HairpinElement;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.gui.editor.element.InstrumentChangeElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.LyricSyllable;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.RestItem;
import net.cadrian.macchiatogui.gui.editor.element.SlurTieArc;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.TextElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TieDirection;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.VisitableElementVisitor;

class NoteEditorBuider implements VisitableElementVisitor {

	private static final Logger LOGGER = LoggerFactory.getLogger(NoteEditorBuider.class);

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private StaffEditor staffEditor;

	private ClefElement lastClef;
	private KeySignatureElement lastKeySignature;
	private MusicalElementsGroup currentBeamGroup;
	// grace notes beam with their own group, never mixed with main notes
	private MusicalElementsGroup currentGraceBeamGroup;
	private MusicalElementsGroup currentTupletGroup;

	private long time;
	private boolean bar;

	private SoundingElement lastSounding;
	private PositionedMusicalElement lastElement;
	private Boolean lastStemUp;
	private EndingElement pendingEnding;
	private ClefElement pendingTieBreakClef;

	// Consecutive slurred notes merge into a single arc, from the first
	// slurred element of the chain to the first unslurred one
	private PositionedMusicalElement slurChainStart;
	private SoundingElement slurChainSounding;
	private Boolean slurChainStemUp;
	private final List<PositionedMusicalElement> slurChainElements = new ArrayList<>();

	// Grace-note slurs are separate from the main slur chains: consecutive
	// slurred graces plus the element they precede share a single small arc
	// (NWC draws it beyond the grace beam: above it if the beam goes up,
	// below it if it goes down — forced direction still wins)
	private record GraceSlur(PositionedMusicalElement source, Boolean forcedAbove, Boolean stemUp,
			float extremePosition) {
	}

	private final List<GraceSlur> pendingGraceSlurs = new ArrayList<>();

	private Map<SoundingElement, Boolean> beamGroupStemUp = new IdentityHashMap<>();
	private Set<SoundingElement> invalidBeamMembers = Collections.newSetFromMap(new IdentityHashMap<>());

	private TimeSignature currentTimeSignature = new TimeSignature();
	private Map<VisibleElement, List<LyricSyllable>> lyricPlan = Map.of();

	private Float lastControlPos;
	private HairPin currentHairpin;
	private PositionedMusicalElement hairpinFirst;
	private PositionedMusicalElement hairpinLast;
	private float hairpinPos;

	NoteEditorBuider(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.context = context;
		this.scoreEditor = scoreEditor;
	}

	void fillEditor(final Score score) {
		final int ns = score.getStaffCount();
		for (int s = 0; s < ns; s++) {
			LOGGER.debug("Staff #{}", s + 1);
			bar = true;
			time = 0;
			lastClef = null;
			lastKeySignature = null;
			lastSounding = null;
			lastElement = null;
			lastStemUp = null;
			pendingTieBreakClef = null;
			lastControlPos = null;
			currentHairpin = null;
			hairpinFirst = null;
			hairpinLast = null;
			resetSlurChain();
			final Staff staff = score.getStaff(s);
			staffEditor = scoreEditor.addStaff();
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
			staffEditor.addElement(new BarElement(time, context, startBar));

			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				staff.getElement(e).accept(this);
			}
			staff.getClosingBar().accept(this);
			flushHairpin();
			flushSlurChainAtStaffEnd();
		}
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

	private void resetSlurChain() {
		slurChainStart = null;
		slurChainSounding = null;
		slurChainStemUp = null;
		slurChainElements.clear();
		pendingGraceSlurs.clear();
	}

	/**
	 * A slur chain whose last note is itself slurred (as when the slur entry
	 * mode is still active) has no first unslurred note to trigger the normal
	 * flush; emit the pending arc at the end of the staff instead.
	 */
	private void flushSlurChainAtStaffEnd() {
		if (slurChainStart != null && lastElement != null && slurChainElements.size() > 1) {
			final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR,
					slurForcedAbove(slurChainSounding.getSlurDirection()), slurChainStemUp,
					furthestPosition(slurChainSounding), null, slurChainStart,
					new ArrayList<>(slurChainElements));
			slurChainStart.addOutgoingSlurTie(arc);
			lastElement.addIncomingSlurTie(arc);
		}
		resetSlurChain();
	}

	/**
	 * Links the pending grace slur chain to its target element as one arc. Only
	 * called when the target does not extend the chain (see
	 * {@code #flushGraceSlurs(PositionedMusicalElement, boolean)}).
	 */
	private void flushGraceSlurs(final PositionedMusicalElement target) {
		if (pendingGraceSlurs.isEmpty()) {
			return;
		}
		final GraceSlur first = pendingGraceSlurs.get(0);
		final List<PositionedMusicalElement> chain = new ArrayList<>();
		for (final GraceSlur graceSlur : pendingGraceSlurs) {
			chain.add(graceSlur.source());
		}
		chain.add(target);
		emitGraceSlurArc(first, target, chain);
	}

	/**
	 * Emits the pending grace slur chain to the target element, unless the target
	 * is itself a slurred grace extending the chain (then nothing is drawn: the
	 * chain keeps growing until a non-slurred-grace element ends it).
	 */
	private void flushGraceSlurs(final PositionedMusicalElement target, final boolean targetExtendsChain) {
		if (!targetExtendsChain) {
			flushGraceSlurs(target);
		}
	}

	private void emitGraceSlurArc(final GraceSlur first, final PositionedMusicalElement target,
			final List<PositionedMusicalElement> chain) {
		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR, first.forcedAbove(), first.stemUp(),
				first.extremePosition(), null, first.source(), chain, true);
		first.source().addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
		pendingGraceSlurs.clear();
	}

	/**
	 * Links the previous sounding element to this one when it carries a slur or tie
	 * (see {@link SlurTieArc} for the direction rules), then records this element
	 * as the new potential source of the next slur/tie.
	 *
	 * @param stemUp effective stem direction of the new element (null if stemless,
	 *               e.g. whole notes)
	 */
	private void linkSlurTie(final SoundingElement sounding, final PositionedMusicalElement newNote,
			final Boolean stemUp) {
		final ClefElement tieBreakClef = pendingTieBreakClef;
		pendingTieBreakClef = null;

		if (lastSounding != null && lastElement != null) {
			if (lastSounding.isSlur()) {
				if (slurChainStart == null) {
					slurChainStart = lastElement;
					slurChainSounding = lastSounding;
					slurChainStemUp = lastStemUp;
					slurChainElements.add(lastElement);
				}
				slurChainElements.add(newNote);
				if (!sounding.isSlur()) {
					// chain ends here: one arc from the first slurred element to the
					// first unslurred one, spanning the whole chain
					final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR,
							slurForcedAbove(slurChainSounding.getSlurDirection()), slurChainStemUp,
							furthestPosition(slurChainSounding), null, slurChainStart,
							new ArrayList<>(slurChainElements));
					slurChainStart.addOutgoingSlurTie(arc);
					newNote.addIncomingSlurTie(arc);
					resetSlurChain();
				}
			}
			final boolean perPitchTie = hasPerPitchTie(lastSounding);
			if (lastSounding.isTie() || perPitchTie) {
				final List<Float> tiePositions = lastSounding.isTie() ? null : collectTiePositions(lastSounding);
				addSlurTieArc(SlurTieArc.Type.TIE, tieForcedAbove(lastSounding.getTieDirection()), tiePositions, newNote,
						tieBreakClef);
			}
		}
		lastSounding = sounding;
		lastElement = newNote;
		lastStemUp = stemUp;
	}

	private void addSlurTieArc(final SlurTieArc.Type type, final Boolean forcedAbove, final List<Float> tiePositions,
			final PositionedMusicalElement target, final ClefElement tieBreakClef) {
		final SlurTieArc arc = new SlurTieArc(type, forcedAbove, lastStemUp, furthestPosition(lastSounding),
				tiePositions, lastElement, List.of(lastElement, target), false, tieBreakClef);
		lastElement.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
	}

	private static Boolean slurForcedAbove(final SlurDirection direction) {
		return switch (direction) {
		case UPWARD -> Boolean.TRUE;
		case DOWNWARD -> Boolean.FALSE;
		default -> null;
		};
	}

	private static Boolean tieForcedAbove(final TieDirection direction) {
		return switch (direction) {
		case UPWARD -> Boolean.TRUE;
		case DOWNWARD -> Boolean.FALSE;
		default -> null;
		};
	}

	private static boolean hasPerPitchTie(final SoundingElement sounding) {
		final int n = sounding.getPositionCount();
		for (int i = 0; i < n; i++) {
			if (sounding.isTie(i)) {
				return true;
			}
		}
		if (sounding instanceof final Chord chord) {
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				if (chord.isTie2(i)) {
					return true;
				}
			}
		}
		return false;
	}

	private static List<Float> collectTiePositions(final SoundingElement sounding) {
		final List<Float> result = new ArrayList<>();
		final int n = sounding.getPositionCount();
		for (int i = 0; i < n; i++) {
			if (sounding.isTie(i)) {
				result.add(sounding.getPosition(i));
			}
		}
		if (sounding instanceof final Chord chord) {
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				if (chord.isTie2(i)) {
					result.add(chord.getPosition2(i));
				}
			}
		}
		return result;
	}

	@Override
	public void visitChord(final Chord chord) {
		LOGGER.debug("    Chord: {}", chord);

		final StemPosition stemPosition;
		final StemDirection stemDirection;
		switch (chord.getDuration().getDuration()) {
		case WHOLE:
			stemPosition = null;
			stemDirection = null;
			break;
		default:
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
				final boolean up = groupUp != null ? groupUp : furthestPosition(chord) < 0;
				stemPosition = up ? StemPosition.RIGHT : StemPosition.LEFT;
				break;
			}
			default:
				throw new IllegalStateException("unexpected stem direction");
			}
		}

		final PositionedMusicalElement newNote = new PositionedMusicalElement(time, context, chord.getStemLength(),
				chord.getColor(), chord.getVisibility(), chord.isWide(), chord.getExtraNoteSpace(),
				chord.getExtraAccidentalSpace(), chord.isNoLegerLines());
		newNote.setModelElement(chord);
		newNote.setLyrics(lyricPlan.get(chord));
		final boolean grace = chord.isGrace();
		newNote.setGrace(grace);
		staffEditor.addElement(newNote);
		updateHairpin(chord, newNote);
		newNote.setArticulations(chord.getArticulations());
		final boolean graceSlur = grace && chord.isSlur();
		flushGraceSlurs(newNote, graceSlur);
		if (grace) {
			// grace chords do not participate in the main slur/tie chains
			if (chord.isSlur()) {
				pendingGraceSlurs.add(new GraceSlur(newNote, slurForcedAbove(chord.getSlurDirection()),
						stemPosition == null ? null : stemPosition == StemPosition.RIGHT, furthestPosition(chord)));
			}
		} else {
			linkSlurTie(chord, newNote, stemPosition == null ? null : stemPosition == StemPosition.RIGHT);
		}

		final int np = chord.getPositionCount();
		for (int p = 0; p < np; p++) {
			final NoteHeadItem noteHeadItem = new NoteHeadItem(context, chord.getPosition(p), chord.getDuration(),
					chord.getAccidental(p), chord.isCourtesyAccidental(p), stemPosition, chord.getStemDirection(), grace,
					chord.getNoteheadColor());
			newNote.addItem(noteHeadItem);
		}

		final Duration duration2 = chord.getDuration2() != null ? chord.getDuration2() : chord.getDuration();
		final int secondaryCount = chord.getPosition2Count();
		for (int i = 0; i < secondaryCount; i++) {
			final NoteHeadItem noteHeadItem2 = new NoteHeadItem(context, chord.getPosition2(i), duration2,
					chord.getAccidental2(i), chord.isCourtesyAccidental2(i), stemPosition, chord.getStemDirection(), grace,
					chord.getNoteheadColor());
			newNote.addItem(noteHeadItem2);
		}

		final BeamPosition beam = chord.getBeamPosition();
		if (beam != null && !invalidBeamMembers.contains(chord)) {
			attachBeamGroup(beam, newNote, grace);
		}

		final TupletPosition tupletPosition = chord.getDuration().getTupletPosition();
		if (tupletPosition != null && !grace) {
			switch (tupletPosition) {
			case FIRST -> currentTupletGroup = newNote.createTupletGroup();
			case MIDDLE -> newNote.addToTupletGroup(currentTupletGroup);
			case END -> {
				newNote.addToTupletGroup(currentTupletGroup, chord.getDuration().getTupletDivisor());
				currentTupletGroup = null;
			}
			}
		}

		// a grace chord takes no written time (see visitNote)
		if (!grace) {
			time += newNote.getDuration();
		}
		bar = false;
	}

	@Override
	public void visitClef(final Clef clef) {
		LOGGER.debug("    Clef: {}", clef);
		final ClefElement clefElement = new ClefElement(time, context, clef, !bar);
		staffEditor.addElement(clefElement);
		lastClef = clefElement;
		pendingTieBreakClef = clefElement;
		bar = false;
	}

	@Override
	public void visitKeySignature(final KeySignature keySignature) {
		LOGGER.debug("    Key Signature: {}", keySignature);
		final KeySignatureElement newKeySignature = new KeySignatureElement(time, context, keySignature);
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

		final PositionedMusicalElement newNote = new PositionedMusicalElement(time, context, note.getStemLength(),
				note.getColor(), note.getVisibility(), note.isWide(), note.getExtraNoteSpace(),
				note.getExtraAccidentalSpace(), note.isNoLegerLines());
		newNote.setModelElement(note);
		newNote.setLyrics(lyricPlan.get(note));
		final boolean grace = note.isGrace();
		newNote.setGrace(grace);
		staffEditor.addElement(newNote);
		updateHairpin(note, newNote);
		newNote.setArticulations(note.getArticulations());
		final boolean graceSlur = grace && note.isSlur();
		flushGraceSlurs(newNote, graceSlur);
		if (grace) {
			// grace notes do not participate in the main slur/tie chains
			if (note.isSlur()) {
				pendingGraceSlurs.add(new GraceSlur(newNote, slurForcedAbove(note.getSlurDirection()),
						stemPosition == null ? null : stemPosition == StemPosition.RIGHT, furthestPosition(note)));
			}
		} else {
			linkSlurTie(note, newNote, stemPosition == null ? null : stemPosition == StemPosition.RIGHT);
		}

		final NoteHeadItem noteHeadItem = new NoteHeadItem(context, note.getPosition(0), note.getDuration(),
				note.getAccidental(0), note.isCourtesyAccidental(0), stemPosition, note.getStemDirection(), grace,
				note.getNoteheadColor());
		newNote.addItem(noteHeadItem);

		final BeamPosition beam = note.getBeamPosition();
		if (beam != null && !invalidBeamMembers.contains(note)) {
			attachBeamGroup(beam, newNote, grace);
		}

		final TupletPosition tupletPosition = note.getDuration().getTupletPosition();
		if (tupletPosition != null && !grace) {
			switch (tupletPosition) {
			case FIRST -> currentTupletGroup = newNote.createTupletGroup();
			case MIDDLE -> newNote.addToTupletGroup(currentTupletGroup);
			case END -> {
				newNote.addToTupletGroup(currentTupletGroup, note.getDuration().getTupletDivisor());
				currentTupletGroup = null;
			}
			}
		}

		// a grace note takes no written time: it steals from the note that
		// follows it, so staff durations stay in sync across staves
		if (!grace) {
			time += newNote.getDuration();
		}
		bar = false;
	}

	private void updateHairpin(final SoundingElement sounding, final PositionedMusicalElement newNote) {
		final HairPin hairPin = sounding.getHairPin();
		if (hairPin == null) {
			flushHairpin();
			return;
		}
		if (currentHairpin == hairPin) {
			hairpinLast = newNote;
			return;
		}
		flushHairpin();
		currentHairpin = hairPin;
		hairpinFirst = newNote;
		hairpinLast = newNote;
		hairpinPos = lastControlPos != null ? lastControlPos : 0f;
	}

	private void flushHairpin() {
		if (currentHairpin != null) {
			staffEditor.addHairpin(new HairpinElement(context.getMusicFont(), currentHairpin, hairpinFirst, hairpinLast, hairpinPos));
			currentHairpin = null;
			hairpinFirst = null;
			hairpinLast = null;
		}
	}

	@Override
	public void visitRest(final Rest rest) {
		LOGGER.debug("    Rest: {}", rest);
		flushHairpin();
		lastSounding = null;
		lastElement = null;
		lastStemUp = null;
		pendingTieBreakClef = null;
		resetSlurChain();
		final PositionedMusicalElement newRest = new PositionedMusicalElement(time, context, null, rest.getColor(),
				rest.getVisibility(), rest.isWide(), 0);
		newRest.setModelElement(rest);
		newRest.setLyrics(lyricPlan.get(rest));
		staffEditor.addElement(newRest);

		final RestItem restItem = new RestItem(context, rest.getPosition(0), rest.getDuration(), null);
		newRest.addItem(restItem);

		time += newRest.getDuration();
		bar = false;
	}

	@Override
	public void visitBar(final Bar standardBar) {
		LOGGER.debug("    Standard Bar: {}", standardBar);
		final BarElement barElement = new BarElement(time, context, standardBar);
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
		lastSounding = null;
		lastElement = null;
		lastStemUp = null;
		pendingTieBreakClef = null;
		resetSlurChain();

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
		staffEditor.addElement(new TimeSignatureElement(time, context, timeSignature));
		bar = false;
	}

	@Override
	public void visitTempo(final Tempo tempo) {
		LOGGER.debug("    Tempo: {}", tempo);
		staffEditor.addElement(new TempoElement(time, context, tempo));
		bar = false;
	}

	@Override
	public void visitDynamic(final Dynamic dynamic) {
		LOGGER.debug("    Dynamic: {}", dynamic);
		lastControlPos = dynamic.getPosition(0);
		staffEditor.addElement(new DynamicElement(time, context, dynamic));
		bar = false;
	}

	@Override
	public void visitInstrumentChange(final InstrumentChange instrumentChange) {
		LOGGER.debug("    InstrumentChange: {}", instrumentChange);
		staffEditor.addElement(new InstrumentChangeElement(time, context, instrumentChange));
		bar = false;
	}

	@Override
	public void visitMpc(final Mpc mpc) {
		LOGGER.debug("    Mpc: {}", mpc);
		lastControlPos = mpc.getPosition(0);
		staffEditor.addElement(new MpcElement(time, context, mpc));
		bar = false;
	}

	@Override
	public void visitTempoVariance(final TempoVariance tempoVariance) {
		LOGGER.debug("    TempoVariance: {}", tempoVariance);
		lastControlPos = tempoVariance.getPosition(0);
		staffEditor.addElement(new TempoVarianceElement(time, context, tempoVariance));
		bar = false;
	}

	@Override
	public void visitDynamicVariance(final DynamicVariance dynamicVariance) {
		LOGGER.debug("    DynamicVariance: {}", dynamicVariance);
		lastControlPos = dynamicVariance.getPosition(0);
		staffEditor.addElement(new DynamicVarianceElement(time, context, dynamicVariance));
		bar = false;
	}

	@Override
	public void visitSustainPedal(final SustainPedal sustainPedal) {
		LOGGER.debug("    SustainPedal: {}", sustainPedal);
		staffEditor.addElement(new SustainPedalElement(time, context, sustainPedal));
		bar = false;
	}

	@Override
	public void visitEnding(final Ending ending) {
		LOGGER.debug("    Ending: {}", ending);
		final EndingElement endingElement = new EndingElement(time, context, ending);
		staffEditor.addElement(endingElement);
		pendingEnding = endingElement;
	}

	@Override
	public void visitText(final Text text) {
		LOGGER.debug("    Text: {}", text);
		staffEditor.addElement(new TextElement(time, context, text));
		bar = false;
	}

}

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
import java.util.List;

import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.ArcPlacement;
import net.cadrian.macchiatogui.gui.editor.element.GraceKind;
import net.cadrian.macchiatogui.gui.editor.element.SlurTieArc;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.TieDirection;

/**
 * Links slur and tie arcs from model flags. Used by the editor builder and by
 * incremental slur/tie edits so both paths apply the same chain and direction
 * rules.
 */
final class SlurTieLinker {

	private record GraceSlur(PositionedMusicalElement source, ArcPlacement forcedPlacement, Boolean stemUp,
			float extremePosition) {
	}

	private ClefElement pendingTieBreakClef;
	private SoundingElement lastSounding;
	private PositionedMusicalElement lastElement;
	private Boolean lastStemUp;
	private PositionedMusicalElement slurChainStart;
	private SoundingElement slurChainSounding;
	private Boolean slurChainStemUp;
	private final List<PositionedMusicalElement> slurChainElements = new ArrayList<>();
	private final List<GraceSlur> pendingGraceSlurs = new ArrayList<>();

	void onClef(final ClefElement clef) {
		pendingTieBreakClef = clef;
	}

	void reset() {
		flushSlurChainAtStaffEnd();
		lastSounding = null;
		lastElement = null;
		lastStemUp = null;
		pendingTieBreakClef = null;
		resetSlurChain();
	}

	void onSounding(final SoundingElement sounding, final PositionedMusicalElement newNote, final Boolean stemUp) {
		final boolean grace = sounding.isGrace();
		final boolean graceSlur = grace && sounding.isSlur();
		flushGraceSlurs(newNote, graceSlur);
		if (grace) {
			if (sounding.isSlur()) {
				pendingGraceSlurs.add(new GraceSlur(newNote, slurForcedAbove(sounding.getSlurDirection()), stemUp,
						furthestPosition(sounding)));
			}
		} else {
			linkSlurTie(sounding, newNote, stemUp);
		}
	}

	void finish() {
		flushSlurChainAtStaffEnd();
	}

	private void resetSlurChain() {
		slurChainStart = null;
		slurChainSounding = null;
		slurChainStemUp = null;
		slurChainElements.clear();
		pendingGraceSlurs.clear();
	}

	/**
	 * A slur chain whose last note is itself slurred (as when the slur entry mode
	 * is still active) has no first unslurred note to trigger the normal flush;
	 * emit the pending arc at the end of the staff instead.
	 */
	private void flushSlurChainAtStaffEnd() {
		if (slurChainStart != null && lastElement != null && slurChainElements.size() > 1) {
			final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR, slurForcedAbove(slurChainSounding.getSlurDirection()),
					slurChainStemUp, furthestPosition(slurChainSounding), null, slurChainStart,
					new ArrayList<>(slurChainElements));
			slurChainStart.addOutgoingSlurTie(arc);
			lastElement.addIncomingSlurTie(arc);
		}
		resetSlurChain();
	}

	/**
	 * Links the pending grace slur chain to its target element as one arc. Only
	 * called when the target does not extend the chain.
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

	private void flushGraceSlurs(final PositionedMusicalElement target, final boolean targetExtendsChain) {
		if (!targetExtendsChain) {
			flushGraceSlurs(target);
		}
	}

	private void emitGraceSlurArc(final GraceSlur first, final PositionedMusicalElement target,
			final List<PositionedMusicalElement> chain) {
		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR, first.forcedPlacement(), first.stemUp(),
				first.extremePosition(), null, first.source(), chain, GraceKind.GRACE);
		first.source().addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
		pendingGraceSlurs.clear();
	}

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
				if (hasMatchingTieTarget(lastSounding, tiePositions, sounding)) {
					addSlurTieArc(SlurTieArc.Type.TIE, tieForcedAbove(lastSounding.getTieDirection()), tiePositions,
							newNote, tieBreakClef);
				}
			}
		}
		lastSounding = sounding;
		lastElement = newNote;
		lastStemUp = stemUp;
	}

	private void addSlurTieArc(final SlurTieArc.Type type, final ArcPlacement forcedPlacement, final List<Float> tiePositions,
			final PositionedMusicalElement target, final ClefElement tieBreakClef) {
		final SlurTieArc arc = new SlurTieArc(type, forcedPlacement, lastStemUp, furthestPosition(lastSounding),
				tiePositions, lastElement, List.of(lastElement, target), GraceKind.NONE, tieBreakClef);
		lastElement.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
	}

	private static ArcPlacement slurForcedAbove(final SlurDirection direction) {
		return switch (direction) {
		case UPWARD -> ArcPlacement.ABOVE;
		case DOWNWARD -> ArcPlacement.BELOW;
		default -> null;
		};
	}

	private static ArcPlacement tieForcedAbove(final TieDirection direction) {
		return switch (direction) {
		case UPWARD -> ArcPlacement.ABOVE;
		case DOWNWARD -> ArcPlacement.BELOW;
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

	private static boolean hasMatchingTieTarget(final SoundingElement source, final List<Float> tiePositions,
			final SoundingElement target) {
		if (tiePositions == null) {
			final int n = source.getPositionCount();
			for (int i = 0; i < n; i++) {
				if (hasPosition(target, source.getPosition(i))) {
					return true;
				}
			}
			if (source instanceof final Chord chord) {
				final int n2 = chord.getPosition2Count();
				for (int i = 0; i < n2; i++) {
					if (hasPosition(target, chord.getPosition2(i))) {
						return true;
					}
				}
			}
			return false;
		}
		for (final float position : tiePositions) {
			if (hasPosition(target, position)) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasPosition(final SoundingElement element, final float position) {
		final int n = element.getPositionCount();
		for (int i = 0; i < n; i++) {
			if (element.getPosition(i) == position) {
				return true;
			}
		}
		if (element instanceof final Chord chord) {
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				if (chord.getPosition2(i) == position) {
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

	static void relink(final StaffEditor staff) {
		final int count = staff.getElementsCount();
		for (int i = 0; i < count; i++) {
			final MusicalElement element = staff.getElement(i);
			if (element instanceof final PositionedMusicalElement positioned) {
				positioned.clearSlurTies();
			}
		}
		final SlurTieLinker linker = new SlurTieLinker();
		for (int i = 0; i < count; i++) {
			final MusicalElement element = staff.getElement(i);
			if (element instanceof final ClefElement clef) {
				linker.onClef(clef);
			} else if (element instanceof MultiBarRestStartElement) {
				linker.reset();
			} else if (element instanceof final PositionedMusicalElement positioned) {
				if (positioned.isRest()) {
					linker.reset();
				} else if (positioned.getModelElement() instanceof final SoundingElement sounding) {
					linker.onSounding(sounding, positioned, stemUpFor(sounding, positioned));
				}
			}
		}
		linker.finish();
	}

	private static Boolean stemUpFor(final SoundingElement sounding, final PositionedMusicalElement view) {
		if (sounding.getDuration().getDuration() == NoteDuration.WHOLE) {
			return null;
		}
		switch (sounding.getStemDirection()) {
		case UP:
			return Boolean.TRUE;
		case DOWN:
			return Boolean.FALSE;
		case AUTO:
			final MusicalElementsGroup group = view.getBeamGroup();
			if (group != null && group.getGroupCount() >= 2) {
				float furthest = 0;
				for (int i = 0; i < group.getGroupCount(); i++) {
					if (group.getNote(i).getModelElement() instanceof final SoundingElement member) {
						final float position = furthestPosition(member);
						if (Math.abs(position) > Math.abs(furthest)) {
							furthest = position;
						}
					}
				}
				return furthest < 0;
			}
			return furthestPosition(sounding) < 0;
		default:
			throw new IllegalStateException("unexpected stem direction");
		}
	}

}

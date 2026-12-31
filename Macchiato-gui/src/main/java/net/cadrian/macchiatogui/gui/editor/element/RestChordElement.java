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
package net.cadrian.macchiatogui.gui.editor.element;

import java.awt.Graphics2D;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.DurationTiming;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class RestChordElement extends AbstractTimedMusicalElement {

	private final RestChord modelElement;
	private final MusicFont musicFont;
	private PositionedMusicalElement restElement;
	private PositionedMusicalElement chordElement;

	public RestChordElement(final long startTime, final MusicFont musicFont, final RestChord restChord) {
		super(startTime, ElementStyle.of(restChord));
		modelElement = restChord;
		this.musicFont = musicFont;
		buildChildren();
	}

	private void buildChildren() {
		final Chord chord = modelElement.getChord();
		final Duration primary = chord.getDuration();
		final Duration secondary = chord.getDuration2() == null ? primary : chord.getDuration2();
		final long primaryTicks = DurationTiming.ticks(primary);
		final long secondaryTicks = DurationTiming.ticks(secondary);
		setDuration(Math.min(primaryTicks, secondaryTicks));

		// Stem applies to the primary (rest) group. The secondary chord gets the
		// opposite stem: Stem=Up -> rest above, chord below with a down stem.
		final StemDirection stemDirection = chord.getStemDirection();
		final boolean restAbove = stemDirection != StemDirection.DOWN;
		float minPos = Float.MAX_VALUE;
		float maxPos = -Float.MAX_VALUE;
		for (int i = 0; i < chord.getPosition2Count(); i++) {
			final float position = chord.getPosition2(i);
			minPos = Math.min(minPos, position);
			maxPos = Math.max(maxPos, position);
		}
		if (chord.getPosition2Count() == 0) {
			minPos = 0;
			maxPos = 0;
		}
		final float restPosition = restAbove ? maxPos + 4 : minPos - 4;
		restElement = new PositionedMusicalElement(getStartTime(), musicFont, ElementStyle.of(modelElement),
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		restElement.addItem(new RestItem(musicFont, restPosition, primary, null));

		chordElement = new PositionedMusicalElement(getStartTime(), musicFont, ElementStyle.of(modelElement),
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		final StemDirection chordStemDirection = restAbove ? StemDirection.DOWN : StemDirection.UP;
		final NoteHeadItem.StemPosition stemPosition = chordStemDirection == StemDirection.DOWN
				? NoteHeadItem.StemPosition.LEFT
				: NoteHeadItem.StemPosition.RIGHT;
		for (int i = 0; i < chord.getPosition2Count(); i++) {
			chordElement.addItem(new NoteHeadItem(musicFont,
					NoteHeadSpec.builder()
						.position(chord.getPosition2(i))
						.duration(secondary)
						.accidental(AccidentalMark.of(chord.getAccidental2(i), chord.isCourtesyAccidental2(i)))
						.stemPosition(stemPosition)
						.stemDirection(chordStemDirection)
						.build()));
		}
		if (getStaff() != null) {
			restElement.setStaff(getStaff());
			chordElement.setStaff(getStaff());
		}
	}

	public void updateStemDirection(final StemDirection direction) {
		modelElement.getChord().setStemDirection(direction);
		buildChildren();
	}

	@Override
	public boolean isTimeless() {
		return false;
	}

	@Override
	public void setStaff(final StaffEditor staff) {
		super.setStaff(staff);
		restElement.setStaff(staff);
		chordElement.setStaff(staff);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode)) {
			return;
		}
		restElement.draw(g2, x, y, viewerMode, zoom, sdc);
		chordElement.draw(g2, x, y, viewerMode, zoom, sdc);
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		return Math.max(restElement.getPreferredWidth(viewerMode, zoom),
				chordElement.getPreferredWidth(viewerMode, zoom));
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitRestChordElement(this);
	}

	@Override
	public RestChord getModelElement() {
		return modelElement;
	}

	@Override
	public String toString() {
		return "RestChordElement [" + modelElement + "]";
	}

}

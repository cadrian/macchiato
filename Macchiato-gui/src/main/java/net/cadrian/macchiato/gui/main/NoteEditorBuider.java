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
package net.cadrian.macchiato.gui.main;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.BarElement;
import net.cadrian.macchiato.gui.editor.element.ClefElement;
import net.cadrian.macchiato.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiato.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiato.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiato.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiato.gui.editor.element.RestItem;
import net.cadrian.macchiato.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiato.nwc.model.Bar;
import net.cadrian.macchiato.nwc.model.BeamPosition;
import net.cadrian.macchiato.nwc.model.Chord;
import net.cadrian.macchiato.nwc.model.Clef;
import net.cadrian.macchiato.nwc.model.KeySignature;
import net.cadrian.macchiato.nwc.model.MultiRestBar;
import net.cadrian.macchiato.nwc.model.Note;
import net.cadrian.macchiato.nwc.model.Rest;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.model.Staff;
import net.cadrian.macchiato.nwc.model.StemDirection;
import net.cadrian.macchiato.nwc.model.TimeSignature;
import net.cadrian.macchiato.nwc.model.TupletPosition;
import net.cadrian.macchiato.nwc.model.VisitableElementVisitor;

class NoteEditorBuider implements VisitableElementVisitor {

	private static final Logger LOGGER = LoggerFactory.getLogger(NoteEditorBuider.class);

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private StaffEditor staffEditor;

	private ClefElement lastClef;
	private KeySignatureElement lastKeySignature;
	private MusicalElementsGroup currentBeamGroup;
	private MusicalElementsGroup currentTupletGroup;

	private long time;
	private boolean bar;

	private TimeSignature currentTimeSignature = new TimeSignature();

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
			final Staff staff = score.getStaff(s);
			staffEditor = scoreEditor.addStaff();
			staffEditor.setName(staff.getName());
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				staff.getElement(e).accept(this);
			}
			if (!bar) {
				staff.getClosingBar().accept(this);
			}
		}
	}

	@Override
	public void visitChord(final Chord chord) {
		LOGGER.debug("    Chord: {}", chord);
		// TODO Auto-generated method stub
		// For now, just display the first note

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
			case AUTO:
				if (chord.getPosition(0) > 4) {
					stemPosition = StemPosition.LEFT;
				} else {
					stemPosition = StemPosition.RIGHT;
				}
				break;
			default:
				throw new IllegalStateException("unexpected stem direction");
			}
		}

		final PositionedMusicalElement newNote = new PositionedMusicalElement(time, context, chord.getStemLength());
		staffEditor.addElement(newNote);

		final NoteHeadItem noteHeadItem = new NoteHeadItem(context, chord.getPosition(0), chord.getDuration(),
				chord.getAccidental(0), chord.isCourtesyAccidental(0), stemPosition, chord.getStemDirection());
		newNote.addItem(noteHeadItem);

		final BeamPosition beam = chord.getBeamPosition();
		if (beam != null) {
			switch (beam) {
			case FIRST:
				currentBeamGroup = newNote.createBeamGroup();
				break;
			case MIDDLE:
				newNote.addToBeamGroup(currentBeamGroup);
				break;
			case END:
				newNote.addToBeamGroup(currentBeamGroup);
				currentBeamGroup = null;
				break;
			}
		}

		final TupletPosition tupletPosition = chord.getDuration().getTupletPosition();
		if (tupletPosition != null) {
			switch (tupletPosition) {
			case FIRST:
				currentTupletGroup = newNote.createTupletGroup();
				break;
			case MIDDLE:
				newNote.addToTupletGroup(currentTupletGroup);
				break;
			case END:
				newNote.addToTupletGroup(currentTupletGroup, chord.getDuration().getTupletDivisor());
				currentTupletGroup = null;
				break;
			}
		}

		time += newNote.getDuration();
		bar = false;
	}

	@Override
	public void visitClef(final Clef clef) {
		LOGGER.debug("    Clef: {}", clef);
		final ClefElement clefElement = new ClefElement(time, context, clef, !bar);
		staffEditor.addElement(clefElement);
		lastClef = clefElement;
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
			case AUTO:
				if (note.getPosition(0) > 4) {
					stemPosition = StemPosition.LEFT;
				} else {
					stemPosition = StemPosition.RIGHT;
				}
				break;
			default:
				throw new IllegalStateException("unexpected stem direction");
			}
		}

		final PositionedMusicalElement newNote = new PositionedMusicalElement(time, context, note.getStemLength());
		staffEditor.addElement(newNote);

		final NoteHeadItem noteHeadItem = new NoteHeadItem(context, note.getPosition(0), note.getDuration(),
				note.getAccidental(0), note.isCourtesyAccidental(0), stemPosition, note.getStemDirection());
		newNote.addItem(noteHeadItem);

		final BeamPosition beam = note.getBeamPosition();
		if (beam != null) {
			switch (beam) {
			case FIRST:
				currentBeamGroup = newNote.createBeamGroup();
				break;
			case MIDDLE:
				newNote.addToBeamGroup(currentBeamGroup);
				break;
			case END:
				newNote.addToBeamGroup(currentBeamGroup);
				currentBeamGroup = null;
				break;
			}
		}

		final TupletPosition tupletPosition = note.getDuration().getTupletPosition();
		if (tupletPosition != null) {
			switch (tupletPosition) {
			case FIRST:
				currentTupletGroup = newNote.createTupletGroup();
				break;
			case MIDDLE:
				newNote.addToTupletGroup(currentTupletGroup);
				break;
			case END:
				newNote.addToTupletGroup(currentTupletGroup, note.getDuration().getTupletDivisor());
				currentTupletGroup = null;
				break;
			}
		}

		time += newNote.getDuration();
		bar = false;
	}

	@Override
	public void visitRest(final Rest rest) {
		LOGGER.debug("    Rest: {}", rest);
		final PositionedMusicalElement newRest = new PositionedMusicalElement(time, context, null);
		staffEditor.addElement(newRest);

		final RestItem restItem = new RestItem(context, rest.getPosition(0), rest.getDuration(), null);
		newRest.addItem(restItem);

		time += newRest.getDuration();
		bar = false;
	}

	@Override
	public void visitBar(final Bar standardBar) {
		LOGGER.debug("    Standard Bar: {}", standardBar);
		staffEditor.addElement(new BarElement(time, context, standardBar));
		bar = true;
	}

	@Override
	public void visitMultiRestBar(final MultiRestBar multiRestBar) {
		LOGGER.debug("    Multi-rest bar: {}", multiRestBar);

		final MultiBarRestStartElement newMultiBarRestStartElement = new MultiBarRestStartElement(time, context,
				currentTimeSignature, multiRestBar);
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

}

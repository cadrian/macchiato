/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Adds a notehead to the secondary voice of a split-stem chord
 * (Ctrl+Shift+Enter). A single Note is promoted to a Chord first.
 */
class EditAddSecondaryChordNote extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final double zoom;
	private final PositionedMusicalElement chord;
	private final MusicalElement successor;
	private final NoteHeadItem noteHead;
	private final boolean courtesy;
	private final StemPosition primaryStemPosition;
	private final Staff modelStaff;
	private final int modelIndex;
	private final VisibleElement originalModelElement;
	private final Chord modelChord;
	private int modelSecondaryIndex;

	EditAddSecondaryChordNote(final StaffEditor staff, final Cursor cursor, final double zoom,
			final PositionedMusicalElement chord, final MusicalElement successor, final NoteHeadItem noteHead,
			final boolean courtesy, final StemPosition primaryStemPosition, final Staff modelStaff,
			final int modelIndex, final VisibleElement modelElement) {
		this.staff = staff;
		this.cursor = cursor;
		this.zoom = zoom;
		this.chord = chord;
		this.successor = successor;
		this.noteHead = noteHead;
		this.courtesy = courtesy;
		this.primaryStemPosition = primaryStemPosition;
		this.modelStaff = modelStaff;
		this.modelIndex = modelIndex;
		if (modelElement instanceof final Chord existingChord) {
			modelChord = existingChord;
			originalModelElement = null;
		} else if (modelElement instanceof final Note existingNote) {
			modelChord = new Chord(existingNote);
			originalModelElement = existingNote;
		} else {
			throw new IllegalArgumentException("not a note or chord");
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		chord.removeItem(noteHead);
		if (modelChord != null) {
			modelChord.removeSecondNote(modelSecondaryIndex);
			if (originalModelElement != null && modelStaff != null) {
				modelStaff.removeElement(modelIndex);
				modelStaff.insertElement(modelIndex, originalModelElement);
				chord.setModelElement(originalModelElement);
			}
		}
		reposition();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		if (originalModelElement != null && modelStaff != null) {
			modelStaff.removeElement(modelIndex);
			modelStaff.insertElement(modelIndex, modelChord);
			chord.setModelElement(modelChord);
		}
		modelChord.setColor(staff.getScoreEditor().getEntryItemColor());
		modelChord.setNoteheadShape(staff.getScoreEditor().getEntryNoteheadShape());
		chord.updateColor(modelChord.getColor());
		for (final NoteHeadItem head : chord.getNoteHeads()) {
			head.updateNoteheadShape(modelChord.getNoteheadShape());
		}
		modelSecondaryIndex = modelChord.getPosition2Count();
		modelChord.addSecondNote((float) noteHead.getPositionY(), noteHead.getAccidental());
		modelChord.setDuration2(copyDuration(noteHead.getItemDuration()));
		if (courtesy) {
			modelChord.replaceCourtesyAccidental2(modelSecondaryIndex, true);
		}
		final List<NoteHeadItem> heads = chord.getNoteHeads();
		final int primaryCount = Math.min(modelChord.getPositionCount(), heads.size());
		for (int i = 0; i < primaryCount; i++) {
			heads.get(i).setStemPosition(primaryStemPosition);
		}
		noteHead.setStemPosition(primaryStemPosition == StemPosition.RIGHT ? StemPosition.LEFT : StemPosition.RIGHT);
		chord.addItem(noteHead);
		reposition();
	}

	private static Duration copyDuration(final Duration source) {
		final Duration copy = new Duration();
		copy.setDuration(source.getDuration());
		copy.setDotted(source.getDotted());
		copy.setTupletDivisor(source.getTupletDivisor());
		copy.setTupletTime(source.getTupletTime());
		copy.setTupletPosition(source.getTupletPosition());
		return copy;
	}

	private void reposition() {
		staff.refresh(() -> {
			if (successor != null) {
				cursor.setPosition(staff, successor.getPosition(), zoom);
			}
		});
	}

}

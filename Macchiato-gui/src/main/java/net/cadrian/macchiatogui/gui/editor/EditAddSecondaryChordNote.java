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
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Adds a notehead to the secondary voice of a split-stem chord
 * (Ctrl+Shift+Enter).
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
	private Staff modelStaff;
	private Chord modelChord;
	private int modelSecondaryIndex;

	EditAddSecondaryChordNote(final StaffEditor staff, final Cursor cursor, final double zoom,
			final PositionedMusicalElement chord, final MusicalElement successor, final NoteHeadItem noteHead,
			final boolean courtesy, final StemPosition primaryStemPosition) {
		this.staff = staff;
		this.cursor = cursor;
		this.zoom = zoom;
		this.chord = chord;
		this.successor = successor;
		this.noteHead = noteHead;
		this.courtesy = courtesy;
		this.primaryStemPosition = primaryStemPosition;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		chord.removeItem(noteHead);
		if (modelChord != null) {
			modelChord.removeSecondNote(modelSecondaryIndex);
		}
		reposition();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		modelStaff = staff.getModelStaff();
		if (modelStaff != null) {
			final int modelIndex = modelStaff.indexOf(chord.getModelElement());
			if (modelIndex >= 0 && modelIndex < modelStaff.getElementsCount()
					&& modelStaff.getElement(modelIndex) instanceof final Chord chordModel) {
				modelChord = chordModel;
				modelChord.setColor(staff.getScoreEditor().getEntryItemColor());
				modelChord.setNoteheadShape(staff.getScoreEditor().getEntryNoteheadShape());
				chord.updateColor(modelChord.getColor());
				for (final NoteHeadItem head : chord.getNoteHeads()) {
					head.updateNoteheadShape(modelChord.getNoteheadShape());
				}
				modelSecondaryIndex = modelChord.getPosition2Count();
				modelChord.addSecondNote((float) noteHead.getPositionY(), noteHead.getAccidental());
				if (courtesy) {
					modelChord.replaceCourtesyAccidental2(modelSecondaryIndex, true);
				}
			}
		}
		final List<NoteHeadItem> heads = chord.getNoteHeads();
		final int primaryCount = chord.getModelElement() instanceof final Chord existing
				? Math.min(existing.getPositionCount(), heads.size())
				: heads.size();
		for (int i = 0; i < primaryCount; i++) {
			heads.get(i).setStemPosition(primaryStemPosition);
		}
		noteHead.setStemPosition(primaryStemPosition == StemPosition.RIGHT ? StemPosition.LEFT : StemPosition.RIGHT);
		chord.addItem(noteHead);
		reposition();
	}

	private void reposition() {
		staff.refresh(() -> {
			if (successor != null) {
				cursor.setPosition(staff, successor.getPosition(), zoom);
			}
		});
	}

}

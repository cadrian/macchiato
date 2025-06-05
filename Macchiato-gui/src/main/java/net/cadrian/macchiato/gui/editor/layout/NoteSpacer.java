package net.cadrian.macchiato.gui.editor.layout;

import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.gui.editor.element.BarElement;
import net.cadrian.macchiato.gui.editor.element.ClefElement;
import net.cadrian.macchiato.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestElement;
import net.cadrian.macchiato.gui.editor.element.NoteElement;
import net.cadrian.macchiato.gui.editor.element.RestElement;
import net.cadrian.macchiato.gui.editor.element.TimeSignatureElement;

public class NoteSpacer implements MusicalEventVisitor {

	private final int slicePosition;
	private int noteRelativePosition;

	NoteSpacer(final TimeSlice slice) {
		slicePosition = slice.getPosition();
		noteRelativePosition = 0;
		final int nv = slice.getEventsCount();
		for (int v = 0; v < nv; v++) {
			slice.getEvent(v).accept(this);
		}
	}

	public int getNoteRelativePosition() {
		return noteRelativePosition;
	}

	@Override
	public void visitBarElement(final BarElement barElement) {
	}

	@Override
	public void visitClefElement(final ClefElement clefElement) {
	}

	@Override
	public void visitKeySignatureElement(final KeySignatureElement keySignatureElement) {
	}

	@Override
	public void visitMultiBarRestElement(final MultiBarRestElement multiBarRestElement) {
	}

	@Override
	public void visitNoteElement(final NoteElement noteElement) {
		noteRelativePosition = Math.max(noteRelativePosition, noteElement.getPosition() - slicePosition);
	}

	@Override
	public void visitRestElement(final RestElement restElement) {
		noteRelativePosition = Math.max(noteRelativePosition, restElement.getPosition() - slicePosition);
	}

	@Override
	public void visitTimeSignatureElement(final TimeSignatureElement timeSignatureElement) {
	}

}

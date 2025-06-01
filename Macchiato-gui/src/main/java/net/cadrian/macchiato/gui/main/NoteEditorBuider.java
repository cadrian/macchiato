package net.cadrian.macchiato.gui.main;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.BarEditor;
import net.cadrian.macchiato.gui.editor.NoteEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.NoteElement;
import net.cadrian.macchiato.gui.editor.element.RestElement;
import net.cadrian.macchiato.nwc.model.Bar;
import net.cadrian.macchiato.nwc.model.Clef;
import net.cadrian.macchiato.nwc.model.KeySignature;
import net.cadrian.macchiato.nwc.model.MultiRestBar;
import net.cadrian.macchiato.nwc.model.Note;
import net.cadrian.macchiato.nwc.model.Rest;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.model.Staff;
import net.cadrian.macchiato.nwc.model.StandardBar;
import net.cadrian.macchiato.nwc.model.TimeSignature;
import net.cadrian.macchiato.nwc.model.VisibleElementVisitor;

class NoteEditorBuider implements VisibleElementVisitor {

	private final ApplicationContext context;
	private final NoteEditor noteEditor;
	private StaffEditor staffEditor;
	private BarEditor barEditor;

	NoteEditorBuider(final ApplicationContext context, final NoteEditor noteEditor) {
		this.context = context;
		this.noteEditor = noteEditor;
	}

	void fillEditor(final Score score) {
		final int ns = score.getStaffCount();
		for (int s = 0; s < ns; s++) {
			final Staff staff = score.getStaff(s);
			staffEditor = noteEditor.addStaff();
			staffEditor.setName(staff.getName());
			final int nb = staff.getBarCount();
			for (int b = 0; b < nb; b++) {
				final Bar bar = staff.getBar(b);
				barEditor = staffEditor.addBar();
				final int ne = bar.getElementsCount();
				for (int e = 0; e < ne; e++) {
					bar.getElement(e).accept(this);
				}
			}
		}
	}

	@Override
	public void visitClef(final Clef clef) {
		// TODO Auto-generated method stub

	}

	@Override
	public void visitKeySignature(final KeySignature keySignature) {
		// TODO Auto-generated method stub

	}

	@Override
	public void visitNote(final Note note) {
		barEditor.addElement(new NoteElement(context, note));
	}

	@Override
	public void visitRest(final Rest rest) {
		barEditor.addElement(new RestElement(context, rest));
	}

	@Override
	public void visitStandardBar(final StandardBar standardBar) {
		// TODO Auto-generated method stub

	}

	@Override
	public void visitMultiRestBar(final MultiRestBar multiRestBar) {
		// TODO Auto-generated method stub

	}

	@Override
	public void visitTimeSignature(final TimeSignature timeSignature) {
		// TODO Auto-generated method stub

	}

}

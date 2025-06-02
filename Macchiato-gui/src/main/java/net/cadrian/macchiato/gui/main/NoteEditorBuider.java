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

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.MeasureEditor;
import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.BarElement;
import net.cadrian.macchiato.gui.editor.element.ClefElement;
import net.cadrian.macchiato.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiato.gui.editor.element.NoteElement;
import net.cadrian.macchiato.gui.editor.element.RestElement;
import net.cadrian.macchiato.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiato.nwc.model.Bar;
import net.cadrian.macchiato.nwc.model.Clef;
import net.cadrian.macchiato.nwc.model.ClosingBar;
import net.cadrian.macchiato.nwc.model.KeySignature;
import net.cadrian.macchiato.nwc.model.MultiRestBar;
import net.cadrian.macchiato.nwc.model.Note;
import net.cadrian.macchiato.nwc.model.Rest;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.model.Staff;
import net.cadrian.macchiato.nwc.model.StandardBar;
import net.cadrian.macchiato.nwc.model.TimeSignature;
import net.cadrian.macchiato.nwc.model.VisitableElementVisitor;

class NoteEditorBuider implements VisitableElementVisitor {

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private StaffEditor staffEditor;
	private MeasureEditor barEditor;

	private ClefElement lastClef;
	private KeySignatureElement lastKeySignature;

	NoteEditorBuider(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.context = context;
		this.scoreEditor = scoreEditor;
	}

	void fillEditor(final Score score) {
		final int ns = score.getStaffCount();
		for (int s = 0; s < ns; s++) {
			lastClef = null;
			lastKeySignature = null;
			final Staff staff = score.getStaff(s);
			staffEditor = scoreEditor.addStaff();
			staffEditor.setName(staff.getName());
			final int nb = staff.getBarCount();
			for (int b = 0; b < nb; b++) {
				final Bar bar = staff.getBar(b);
				if (b > 0) {
					// set the closing bar of the PREVIOUS barEditor
					bar.accept(this);
				}
				barEditor = staffEditor.addMeasure();
				final int ne = bar.getElementsCount();
				for (int e = 0; e < ne; e++) {
					bar.getElement(e).accept(this);
				}
			}
			if (nb > 0) {
				staff.getClosingBar().accept(this);
			}
		}
	}

	@Override
	public void visitClef(final Clef clef) {
		final ClefElement clefElement = new ClefElement(context, clef);
		barEditor.addElement(clefElement);
		lastClef = clefElement;
	}

	@Override
	public void visitKeySignature(final KeySignature keySignature) {
		final KeySignatureElement newKeySignature = new KeySignatureElement(context, keySignature);
		newKeySignature.setPrevious(lastKeySignature);
		newKeySignature.setClef(lastClef);
		barEditor.addElement(newKeySignature);
		lastKeySignature = newKeySignature;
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
	public void visitClosingBar(final ClosingBar closingBar) {
		barEditor.setClosingBar(new BarElement(context, closingBar));
	}

	@Override
	public void visitStandardBar(final StandardBar standardBar) {
		barEditor.setClosingBar(new BarElement(context, standardBar));
	}

	@Override
	public void visitMultiRestBar(final MultiRestBar multiRestBar) {
		// TODO Auto-generated method stub

	}

	@Override
	public void visitTimeSignature(final TimeSignature timeSignature) {
		barEditor.addElement(new TimeSignatureElement(context, timeSignature));
	}

}

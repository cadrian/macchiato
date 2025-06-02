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
import net.cadrian.macchiato.gui.editor.MeasureEditor;
import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.BarElement;
import net.cadrian.macchiato.gui.editor.element.ClefElement;
import net.cadrian.macchiato.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestMiddleElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiato.gui.editor.element.NoteElement;
import net.cadrian.macchiato.gui.editor.element.RestElement;
import net.cadrian.macchiato.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiato.nwc.model.Bar;
import net.cadrian.macchiato.nwc.model.Clef;
import net.cadrian.macchiato.nwc.model.ClosingBar;
import net.cadrian.macchiato.nwc.model.KeySignature;
import net.cadrian.macchiato.nwc.model.MultiRestBar;
import net.cadrian.macchiato.nwc.model.MultiRestEndBar;
import net.cadrian.macchiato.nwc.model.MultiRestStartBar;
import net.cadrian.macchiato.nwc.model.Note;
import net.cadrian.macchiato.nwc.model.Rest;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.model.Staff;
import net.cadrian.macchiato.nwc.model.StandardBar;
import net.cadrian.macchiato.nwc.model.TimeSignature;
import net.cadrian.macchiato.nwc.model.VisitableElementVisitor;

class NoteEditorBuider implements VisitableElementVisitor {

	private static final Logger LOGGER = LoggerFactory.getLogger(NoteEditorBuider.class);

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private StaffEditor staffEditor;
	private MeasureEditor currentMeasureEditor;

	private ClefElement lastClef;
	private KeySignatureElement lastKeySignature;
	private MultiBarRestStartElement lastMultiBarRestElement;

	NoteEditorBuider(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.context = context;
		this.scoreEditor = scoreEditor;
	}

	void fillEditor(final Score score) {
		final int ns = score.getStaffCount();
		for (int s = 0; s < ns; s++) {
			LOGGER.debug("Staff #{}", s + 1);
			lastClef = null;
			lastKeySignature = null;
			final Staff staff = score.getStaff(s);
			staffEditor = scoreEditor.addStaff();
			staffEditor.setName(staff.getName());
			final int nb = staff.getBarCount();
			currentMeasureEditor = staffEditor.addMeasure();
			int b = 0;
			do {
				final Bar bar = staff.getBar(b);
				LOGGER.debug("  Bar #{}:", b + 1);
				final int ne = bar.getElementsCount();
				for (int e = 0; e < ne; e++) {
					bar.getElement(e).accept(this);
				}
				bar.accept(this);
				if (b < nb - 1) {
					currentMeasureEditor = staffEditor.addMeasure();
				}
				b++;
			} while (b < nb);
			if (nb > 0) {
				staff.getClosingBar().accept(this);
			}
			currentMeasureEditor = null;
		}
	}

	@Override
	public void visitClef(final Clef clef) {
		LOGGER.debug("    Clef: {}", clef);
		final ClefElement clefElement = new ClefElement(context, clef);
		currentMeasureEditor.addElement(clefElement);
		lastClef = clefElement;
	}

	@Override
	public void visitKeySignature(final KeySignature keySignature) {
		LOGGER.debug("    Key Signature: {}", keySignature);
		final KeySignatureElement newKeySignature = new KeySignatureElement(context, keySignature);
		newKeySignature.setPrevious(lastKeySignature);
		newKeySignature.setClef(lastClef);
		currentMeasureEditor.addElement(newKeySignature);
		lastKeySignature = newKeySignature;
	}

	@Override
	public void visitNote(final Note note) {
		LOGGER.debug("    Note: {}", note);
		currentMeasureEditor.addElement(new NoteElement(context, note));
	}

	@Override
	public void visitRest(final Rest rest) {
		LOGGER.debug("    Rest: {}", rest);
		currentMeasureEditor.addElement(new RestElement(context, rest));
	}

	@Override
	public void visitClosingBar(final ClosingBar closingBar) {
		LOGGER.debug("    Closing bar: {}", closingBar);
		currentMeasureEditor.setClosingBar(new BarElement(context, closingBar));
	}

	@Override
	public void visitStandardBar(final StandardBar standardBar) {
		LOGGER.debug("    Standard Bar: {}", standardBar);
		currentMeasureEditor.setClosingBar(new BarElement(context, standardBar));
	}

	@Override
	public void visitMultiRestBar(final MultiRestBar multiRestBar) {
		LOGGER.debug("    Multi-rest middle bar: {}", multiRestBar);
		currentMeasureEditor.addElement(new MultiBarRestMiddleElement(context, multiRestBar));
		lastMultiBarRestElement.addMeasure(currentMeasureEditor);
	}

	@Override
	public void visitMultiRestEndBar(final MultiRestEndBar multiRestEndBar) {
		LOGGER.debug("    Multi-rest end bar: {}", multiRestEndBar);
		currentMeasureEditor.addElement(new MultiBarRestEndElement(context, multiRestEndBar));
		currentMeasureEditor.setClosingBar(new BarElement(context, multiRestEndBar));
		lastMultiBarRestElement.addMeasure(currentMeasureEditor);
		lastMultiBarRestElement = null;
	}

	@Override
	public void visitMultiRestStartBar(final MultiRestStartBar multiRestStartBar) {
		LOGGER.debug("    Multi-rest start bar: {}", multiRestStartBar);
		lastMultiBarRestElement = new MultiBarRestStartElement(context, multiRestStartBar);
		currentMeasureEditor.addElement(lastMultiBarRestElement);
		lastMultiBarRestElement.addMeasure(currentMeasureEditor);
	}

	@Override
	public void visitTimeSignature(final TimeSignature timeSignature) {
		LOGGER.debug("    Time signature: {}", timeSignature);
		currentMeasureEditor.addElement(new TimeSignatureElement(context, timeSignature));
	}

}

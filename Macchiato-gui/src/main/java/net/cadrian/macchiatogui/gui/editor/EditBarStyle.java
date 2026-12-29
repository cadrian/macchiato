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

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;

class EditBarStyle extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final List<Bar> bars;
	private final int delta;
	private final List<BarStyle> oldStyles = new ArrayList<>();

	EditBarStyle(final StaffEditor staff, final List<Bar> bars, final int delta) {
		this.staff = staff;
		this.bars = bars;
		this.delta = delta;
		for (final Bar bar : bars) {
			oldStyles.add(bar.getStyle());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < bars.size(); i++) {
			bars.get(i).setStyle(oldStyles.get(i));
		}
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		final BarStyle[] styles = BarStyle.values();
		for (int i = 0; i < bars.size(); i++) {
			final int ordinal = oldStyles.get(i).ordinal();
			final int next = Math.floorMod(ordinal - delta, styles.length);
			bars.get(i).setStyle(styles[next]);
		}
		updateView();
	}

	private void updateView() {
		for (final Bar bar : bars) {
			final MusicalElement view = staff.findViewElement(bar);
			if (view instanceof final BarElement barElement) {
				barElement.updateStyle();
			}
		}
		staff.refresh(null);
	}

}

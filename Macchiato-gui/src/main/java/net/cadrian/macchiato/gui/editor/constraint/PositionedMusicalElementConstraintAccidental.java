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
package net.cadrian.macchiato.gui.editor.constraint;

import net.cadrian.macchiato.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalItem;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalItemVisitor;
import net.cadrian.macchiato.gui.editor.element.RestItem;

class PositionedMusicalElementConstraintAccidental
		implements Constraint<PositionedMusicalItem>, PositionedMusicalItemVisitor {

	private final PositionedMusicalItem item;
	private final double zoom;

	private boolean changed;

	PositionedMusicalElementConstraintAccidental(final PositionedMusicalItem item, final double zoom) {
		this.item = item;
		this.zoom = zoom;
	}

	@Override
	public boolean solve() {
		changed = false;
		item.accept(this);
		return changed;
	}

	@Override
	public void visitNoteHeadItem(final NoteHeadItem noteHeadItem) {
		if (noteHeadItem.hasAccidental()) {
			final double w = noteHeadItem.getAccidentalWidth(zoom) + zoom / 10;
			if (w != noteHeadItem.getAccidentalOffset()) {
				noteHeadItem.setAccidentalOffset(w);
				changed = true;
			}
		}
	}

	@Override
	public void visitRestItem(final RestItem restItem) {
		// nothing, rests don't have accidentals
	}

}

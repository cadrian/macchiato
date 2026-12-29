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

import net.cadrian.macchiatogui.nwc.model.Accidental;

/**
 * Explicit accidental display mode: absent, normal, or parenthesized courtesy.
 */
public record AccidentalMark(Accidental accidental, Style style) {

	public enum Style {
		NONE, NORMAL, COURTESY
	}

	private static final AccidentalMark NONE = new AccidentalMark(null, Style.NONE);

	public AccidentalMark {
		if (style == Style.NONE && accidental != null) {
			throw new IllegalArgumentException("No accidental required for NONE style");
		}
		if (style != Style.NONE && accidental == null) {
			throw new IllegalArgumentException("Accidental required for " + style + " style");
		}
	}

	public static AccidentalMark none() {
		return NONE;
	}

	public static AccidentalMark normal(final Accidental accidental) {
		return new AccidentalMark(accidental, Style.NORMAL);
	}

	public static AccidentalMark courtesy(final Accidental accidental) {
		return new AccidentalMark(accidental, Style.COURTESY);
	}

	public static AccidentalMark of(final Accidental accidental, final boolean courtesy) {
		if (accidental == null) {
			return NONE;
		}
		return courtesy ? courtesy(accidental) : normal(accidental);
	}

	public boolean isPresent() {
		return style != Style.NONE;
	}

}

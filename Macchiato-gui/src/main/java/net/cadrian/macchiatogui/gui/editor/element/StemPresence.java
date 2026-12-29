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

/**
 * Record of which stem sides are present on a positioned element, replacing a
 * pair of positional booleans.
 */
public record StemPresence(boolean up, boolean down) {

	public static final StemPresence NONE = new StemPresence(false, false);
	public static final StemPresence UP = new StemPresence(true, false);
	public static final StemPresence DOWN = new StemPresence(false, true);
	public static final StemPresence BOTH = new StemPresence(true, true);

	public static StemPresence of(final boolean up, final boolean down) {
		if (up) {
			return down ? BOTH : UP;
		}
		return down ? DOWN : NONE;
	}

}

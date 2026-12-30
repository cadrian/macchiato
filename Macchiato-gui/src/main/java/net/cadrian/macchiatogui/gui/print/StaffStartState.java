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
package net.cadrian.macchiatogui.gui.print;

import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;

/**
 * Running notation state for one staff at a system start, plus whether an
 * authored clef/key/time signature already exists exactly at that boundary.
 */
public record StaffStartState(Clef clef, KeySignature keySignature, TimeSignature timeSignature,
		boolean clefAuthoredAtStart, boolean keyAuthoredAtStart, boolean timeAuthoredAtStart, boolean clefSeen,
		boolean keySeen, boolean timeSeen) {

}

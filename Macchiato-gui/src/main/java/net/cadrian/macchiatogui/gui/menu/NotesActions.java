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
package net.cadrian.macchiatogui.gui.menu;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public interface NotesActions extends Actions {

	void setNoteDuration(NoteDuration duration);

	void setGraceNote(boolean selected);

	void setAccidental(Accidental accidental);

	void setHairPin(HairPin hairPin);

	void setAccent(boolean selected);

	void setDot(boolean selected);

	void setDoubleDot(boolean selected);

	void setMarcato(boolean selected);

	void setSlur(boolean selected);

	void setStaccatissimo(boolean selected);

	void setStaccato(boolean selected);

	void setTenuto(boolean selected);

	void setTie(boolean selected);

	void setStemDirection(StemDirection stemDirection);

}

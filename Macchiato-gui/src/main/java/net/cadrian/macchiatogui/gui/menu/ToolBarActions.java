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

import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public interface ToolBarActions extends Actions {

	void setMuteStaff(boolean selected);

	boolean isMuteStaff();

	void setViewerMode(boolean selected);

	boolean isViewerMode();

	void setLayeringMode(boolean selected);

	boolean isLayeringMode();

	void setSlur(boolean selected);

	boolean isSlur();

	void setTie(boolean selected);

	boolean isTie();

	void setStemDirection(StemDirection direction);

	StemDirection getStemDirection();

	void setDots(int dots);

	int getDots();

	NoteheadShape getNoteheadShape();

	void setNoteheadShape(NoteheadShape shape);

	String getItemColor();

	void setItemColor(String color);

	void setStaccato(boolean selected);

	boolean isStaccato();

	void setStaccatissimo(boolean selected);

	boolean isStaccatissimo();

	void setMarcato(boolean selected);

	boolean isMarcato();

	void setTenuto(boolean selected);

	boolean isTenuto();

	void setAccent(boolean selected);

	boolean isAccent();

	void setGrace(boolean selected);

	boolean isGrace();

	void setHairPin(HairPin hairPin);

	HairPin getHairPin();

}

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

public interface EditActions extends Actions {

	boolean canUndo();

	void undo();

	boolean canRedo();

	void redo();

	void cut();

	void copy();

	void paste();

	void removeChordNote();

	void setBeam(boolean selected);

	void setTriplet(boolean selected);

	void find();

	void findNext();

	void findPrevious();

	void gotoBar();

	void showLyricsEditor();

	void showProperties();

}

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
package net.cadrian.macchiatogui.context;

import net.cadrian.macchiatogui.gui.menu.Actions;

public interface KeyActions extends Actions {

	void previousStaff();

	void nextStaff();

	void cursorUp();

	void cursorDown();

	void cursorLeft();

	void cursorRight();

	void cursorLeftBar();

	void cursorRightBar();

	void cursorHome();

	void cursorEnd();

	void noteDurationWhole();

	void noteDurationHalf();

	void noteDurationQuarter();

	void noteDurationEigth();

	void noteDurationSixteenth();

	void noteDurationThirtysecond();

	void noteAccidentalNatural();

	void noteAccidentalFlat();

	void noteAccidentalSharp();

	void enterNote();

	void enterChord();

	void removeChordNote();

	void removeLeftElement();

}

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

public interface InsertActions extends Actions {

	void insertNote();

	void insertRest();

	void insertChordMember();

	void insertBarLine();

	void insertMultiMeasureRest();

	void insertSpacer();

	void insertBoundaryChange();

	void insertMarker();

	void insertBarLineDecorated();

	void insertClef();

	void insertDynamic();

	void insertDynamicVariance();

	void insertFlowDirection();

	void insertKeySignature();

	void insertPerformanceStyle();

	void insertSpecialEnding();

	void insertSustainPedal();

	void insertTempo();

	void insertTempoVariance();

	void insertText();

	void insertTimeSignature();

	void insertInstrumentChange();

	void insertMultiPointController();

	void insertObject();

}

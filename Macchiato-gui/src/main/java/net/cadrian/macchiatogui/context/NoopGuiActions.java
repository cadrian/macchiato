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

import net.cadrian.macchiatogui.gui.menu.EditActions;
import net.cadrian.macchiatogui.gui.menu.FileActions;
import net.cadrian.macchiatogui.gui.menu.HelpActions;
import net.cadrian.macchiatogui.gui.menu.InsertActions;
import net.cadrian.macchiatogui.gui.menu.NotesActions;
import net.cadrian.macchiatogui.gui.menu.StaffActions;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.gui.menu.ToolsActions;
import net.cadrian.macchiatogui.gui.menu.ViewActions;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

class NoopGuiActions implements ToolBarActions, FileActions, EditActions, ViewActions, StaffActions, InsertActions,
		NotesActions, ToolsActions, HelpActions, KeyActions {

	public static final NoopGuiActions INSTANCE = new NoopGuiActions();

	private NoopGuiActions() {
		// singleton
	}

	@Override
	public void refresh() {
	}

	@Override
	public void previousStaff() {
	}

	@Override
	public void nextStaff() {
	}

	@Override
	public void cursorUp() {
	}

	@Override
	public void cursorDown() {
	}

	@Override
	public void cursorLeft() {
	}

	@Override
	public void cursorRight() {
	}

	@Override
	public void cursorLeftBar() {
	}

	@Override
	public void cursorRightBar() {
	}

	@Override
	public void cursorHome() {
	}

	@Override
	public void cursorEnd() {
	}

	@Override
	public void noteDurationWhole() {
	}

	@Override
	public void noteDurationHalf() {
	}

	@Override
	public void noteDurationQuarter() {
	}

	@Override
	public void noteDurationEigth() {
	}

	@Override
	public void noteDurationSixteenth() {
	}

	@Override
	public void noteDurationThirtysecond() {
	}

	@Override
	public void noteAccidentalNatural() {
	}

	@Override
	public void noteAccidentalFlat() {
	}

	@Override
	public void noteAccidentalSharp() {
	}

	@Override
	public void enterNote() {
	}

	@Override
	public void enterChord() {
	}

	@Override
	public void removeLeftElement() {
	}

	@Override
	public void showHelp() {
	}

	@Override
	public void showAbout() {
	}

	@Override
	public void lookAndFeelChanged(final String className) {
	}

	@Override
	public void showMuteList() {
	}

	@Override
	public void showTransposeStaff() {
	}

	@Override
	public void showOptions() {
	}

	@Override
	public void setNoteDuration(final NoteDuration duration) {
	}

	@Override
	public void setGraceNote(final boolean selected) {
	}

	@Override
	public void setAccidental(final Accidental accidental) {
	}

	@Override
	public void setHairPin(final HairPin hairPin) {
	}

	@Override
	public void setAccent(final boolean selected) {
	}

	@Override
	public void setDot(final boolean selected) {
	}

	@Override
	public void setDoubleDot(final boolean selected) {
	}

	@Override
	public void setMarcato(final boolean selected) {
	}

	@Override
	public void setSlur(final boolean selected) {
	}

	@Override
	public void setStaccatissimo(final boolean selected) {
	}

	@Override
	public void setStaccato(final boolean selected) {
	}

	@Override
	public void setTenuto(final boolean selected) {
	}

	@Override
	public void setTie(final boolean selected) {
	}

	@Override
	public void setStemDirection(final StemDirection stemDirection) {
	}

	@Override
	public void insertNote() {
	}

	@Override
	public void insertRest() {
	}

	@Override
	public void insertChordMember() {
	}

	@Override
	public void insertBarLine() {
	}

	@Override
	public void insertMultiMeasureRest() {
	}

	@Override
	public void insertSpacer() {
	}

	@Override
	public void insertBoundaryChange() {
	}

	@Override
	public void insertMarker() {
	}

	@Override
	public void insertBarLineDecorated() {
	}

	@Override
	public void insertClef() {
	}

	@Override
	public void insertDynamic() {
	}

	@Override
	public void insertDynamicVariance() {
	}

	@Override
	public void insertFlowDirection() {
	}

	@Override
	public void insertKeySignature() {
	}

	@Override
	public void insertPerformanceStyle() {
	}

	@Override
	public void insertSpecialEnding() {
	}

	@Override
	public void insertSustainPedal() {
	}

	@Override
	public void insertTempo() {
	}

	@Override
	public void insertTempoVariance() {
	}

	@Override
	public void insertText() {
	}

	@Override
	public void insertTimeSignature() {
	}

	@Override
	public void insertInstrumentChange() {
	}

	@Override
	public void insertMultiPointController() {
	}

	@Override
	public void insertObject() {
	}

	@Override
	public void addStaff() {
	}

	@Override
	public void deleteStaff() {
	}

	@Override
	public void moveStaffUp() {
	}

	@Override
	public void moveStaffDown() {
	}

	@Override
	public void setBracketWithNext(final boolean selected) {
	}

	@Override
	public void setBraceWithNext(final boolean selected) {
	}

	@Override
	public void setConnectBars(final boolean selected) {
	}

	@Override
	public void setLayerWithNext(final boolean selected) {
	}

	@Override
	public void showStaffProperties() {
	}

	@Override
	public void showLabelPanel(final boolean selected) {
	}

	@Override
	public void showBarNumberPanel(final boolean selected) {
	}

	@Override
	public void setLayeringInEditMode(final boolean selected) {
	}

	@Override
	public void zoomIn() {
	}

	@Override
	public void zoomOut() {
	}

	@Override
	public void resetZoom() {
	}

	@Override
	public void showStatusBar(final boolean selected) {
	}

	@Override
	public boolean canUndo() {
		return false;
	}

	@Override
	public void undo() {
	}

	@Override
	public boolean canRedo() {
		return false;
	}

	@Override
	public void redo() {
	}

	@Override
	public void cut() {
	}

	@Override
	public void copy() {
	}

	@Override
	public void paste() {
	}

	@Override
	public void removeChordNote() {
	}

	@Override
	public void setBeam(final boolean selected) {
	}

	@Override
	public void setTriplet(final boolean selected) {
	}

	@Override
	public void find() {
	}

	@Override
	public void findNext() {
	}

	@Override
	public void findPrevious() {
	}

	@Override
	public void gotoBar() {
	}

	@Override
	public void showLyricsEditor() {
	}

	@Override
	public void showProperties() {
	}

	@Override
	public void newFile() {
	}

	@Override
	public void openFile() {
	}

	@Override
	public void saveFile() {
	}

	@Override
	public void saveFileAs() {
	}

	@Override
	public void saveAllFiles() {
	}

	@Override
	public void showFileInfo() {
	}

	@Override
	public void showFileHistory() {
	}

	@Override
	public void quitApplication() {
	}

	@Override
	public void setMuteStaff(final boolean selected) {
	}

	@Override
	public boolean isMuteStaff() {
		return false;
	}

	@Override
	public void setViewerMode(final boolean selected) {
	}

	@Override
	public boolean isViewerMode() {
		return false;
	}

	@Override
	public void setLayeringMode(final boolean selected) {
	}

	@Override
	public boolean isLayeringMode() {
		return false;
	}

}

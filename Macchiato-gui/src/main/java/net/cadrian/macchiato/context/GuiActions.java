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
package net.cadrian.macchiato.context;

import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.HairPin;
import net.cadrian.macchiato.nwc.model.NoteDuration;
import net.cadrian.macchiato.nwc.model.StemDirection;

public interface GuiActions {

	void previousStaff();

	void nextStaff();

	void newBar();

	void openBar();

	void saveBar();

	void saveBarAs();

	void saveAllBars();

	void showBarInfo();

	void showBarHistory();

	void undo();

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

	void showLabelPanel(boolean selected);

	void showBarNumberPanel(boolean selected);

	void setLayeringInEditMode(boolean selected);

	void setViewerMode(boolean selected);

	void zoomIn();

	void zoomOut();

	void resetZoom();

	void showStatusBar(boolean selected);

	void addStaff();

	void deleteStaff();

	void moveStaffUp();

	void moveStaffDown();

	void setMuteStaff(boolean selected);

	void setBracketWithNext(boolean selected);

	void setBraceWithNext(boolean selected);

	void setConnectBars(boolean selected);

	void setLayerWithNext(boolean selected);

	void showStaffProperties();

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

	void showMuteList();

	void showTransposeStaff();

	void showOptions();

	void showHelp();

	void showAbout();

}

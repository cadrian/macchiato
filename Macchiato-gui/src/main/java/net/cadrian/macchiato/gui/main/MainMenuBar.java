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
package net.cadrian.macchiato.gui.main;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.HairPin;
import net.cadrian.macchiato.nwc.model.NoteDuration;
import net.cadrian.macchiato.nwc.model.StemDirection;

class MainMenuBar extends JMenuBar {

	private static final long serialVersionUID = 5237335232850181080L;

	private final ApplicationContext context;

	private final JMenu windowMenu;

	MainMenuBar(final ApplicationContext context) {
		this.context = context;
		windowMenu = createWindowMenu();

		add(createFileMenu());
		add(createEditMenu());
		add(createViewMenu());
		add(createStaffMenu());
		add(createInsertMenu());
		add(createNotesMenu());
		add(createToolsMenu());
		add(windowMenu);
		add(createHelpMenu());
	}

	public JMenu getWindowMenu() {
		return windowMenu;
	}

	private JMenu createFileMenu() {
		final JMenu result = new JMenu("File");
		result.setMnemonic(KeyEvent.VK_F);

		final JMenuItem newItem = new JMenuItem("New…", KeyEvent.VK_N);
		newItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
		newItem.addActionListener(e -> context.getGuiActions().newBar());
		result.add(newItem);
		final JMenuItem openItem = new JMenuItem("Open…", KeyEvent.VK_O);
		openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
		openItem.addActionListener(e -> context.getGuiActions().openBar());
		result.add(openItem);

		result.addSeparator();

		final JMenuItem saveItem = new JMenuItem("Save", KeyEvent.VK_S);
		saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
		saveItem.addActionListener(e -> context.getGuiActions().saveBar());
		result.add(saveItem);
		final JMenuItem saveAsItem = new JMenuItem("Save As…", KeyEvent.VK_A);
		saveAsItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		saveAsItem.addActionListener(e -> context.getGuiActions().saveBarAs());
		result.add(saveAsItem);
		final JMenuItem saveAllItem = new JMenuItem("Save All", KeyEvent.VK_L);
		saveAllItem.addActionListener(e -> context.getGuiActions().saveAllBars());
		result.add(saveAllItem);

		result.addSeparator();

		final JMenuItem infoItem = new JMenuItem("Info", KeyEvent.VK_I);
		infoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK));
		infoItem.addActionListener(e -> context.getGuiActions().showBarInfo());
		result.add(infoItem);
		result.addSeparator();
		final JMenuItem historyItem = new JMenuItem("History", KeyEvent.VK_H);
		historyItem.addActionListener(e -> context.getGuiActions().showBarHistory());
		result.add(historyItem);

		return result;
	}

	private JMenu createEditMenu() {
		final JMenu result = new JMenu("Edit");
		result.setMnemonic(KeyEvent.VK_E);

		final JMenuItem undoItem = new JMenuItem("Undo", KeyEvent.VK_U);
		undoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK));
		undoItem.addActionListener(e -> context.getGuiActions().undo());
		result.add(undoItem);
		final JMenuItem redoItem = new JMenuItem("Redo", KeyEvent.VK_R);
		redoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK));
		redoItem.addActionListener(e -> context.getGuiActions().redo());
		result.add(redoItem);

		result.addSeparator();

		final JMenuItem cutItem = new JMenuItem("Cut", KeyEvent.VK_T);
		cutItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK));
		cutItem.addActionListener(e -> context.getGuiActions().cut());
		result.add(cutItem);
		final JMenuItem copyItem = new JMenuItem("Copy", KeyEvent.VK_C);
		copyItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK));
		copyItem.addActionListener(e -> context.getGuiActions().copy());
		result.add(copyItem);
		final JMenuItem pasteItem = new JMenuItem("Paste", KeyEvent.VK_P);
		pasteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK));
		pasteItem.addActionListener(e -> context.getGuiActions().paste());
		result.add(pasteItem);

		result.addSeparator();

		final JMenuItem removeChordNoteItem = new JMenuItem("Remove Chord Note", KeyEvent.VK_M);
		removeChordNoteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.CTRL_DOWN_MASK));
		removeChordNoteItem.addActionListener(e -> context.getGuiActions().removeChordNote());
		result.add(removeChordNoteItem);
		final JCheckBoxMenuItem beamItem = new JCheckBoxMenuItem("Beam", false);
		beamItem.setMnemonic(KeyEvent.VK_B);
		beamItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK));
		beamItem.addActionListener(e -> context.getGuiActions().setBeam(beamItem.isSelected()));
		result.add(beamItem);
		final JCheckBoxMenuItem tripletItem = new JCheckBoxMenuItem("Triplet", false);
		tripletItem.setMnemonic(KeyEvent.VK_T);
		tripletItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK));
		tripletItem.addActionListener(e -> context.getGuiActions().setTriplet(tripletItem.isSelected()));
		result.add(tripletItem);

		result.addSeparator();

		final JMenuItem findItem = new JMenuItem("Find…", KeyEvent.VK_F);
		findItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK));
		findItem.addActionListener(e -> context.getGuiActions().find());
		result.add(findItem);
		final JMenuItem findNextItem = new JMenuItem("Find Next…", KeyEvent.VK_N);
		findNextItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0));
		findNextItem.addActionListener(e -> context.getGuiActions().findNext());
		result.add(findNextItem);
		final JMenuItem findPreviousItem = new JMenuItem("Find Previous…", KeyEvent.VK_V);
		findPreviousItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, InputEvent.SHIFT_DOWN_MASK));
		findPreviousItem.addActionListener(e -> context.getGuiActions().findPrevious());
		result.add(findPreviousItem);
		final JMenuItem gotoItem = new JMenuItem("Goto…", KeyEvent.VK_G);
		gotoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, InputEvent.CTRL_DOWN_MASK));
		gotoItem.addActionListener(e -> context.getGuiActions().gotoBar());
		result.add(gotoItem);

		result.addSeparator();

		final JMenuItem lyricsItem = new JMenuItem("Lyrics…", KeyEvent.VK_L);
		lyricsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK));
		lyricsItem.addActionListener(e -> context.getGuiActions().showLyricsEditor());
		result.add(lyricsItem);
		final JMenuItem propertiesItem = new JMenuItem("Properties…", KeyEvent.VK_P);
		propertiesItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.ALT_DOWN_MASK));
		propertiesItem.addActionListener(e -> context.getGuiActions().showProperties());
		result.add(propertiesItem);

		return result;
	}

	private JMenu createViewMenu() {
		final JMenu result = new JMenu("View");
		result.setMnemonic(KeyEvent.VK_V);

		final JCheckBoxMenuItem showLabelPanelItem = new JCheckBoxMenuItem("Show Label Panel", true);
		showLabelPanelItem.setMnemonic(KeyEvent.VK_L);
		showLabelPanelItem
				.addActionListener(e -> context.getGuiActions().showLabelPanel(showLabelPanelItem.isSelected()));
		result.add(showLabelPanelItem);
		final JCheckBoxMenuItem showBarNumberPanelItem = new JCheckBoxMenuItem("Show Bar Number Panel", true);
		showBarNumberPanelItem.setMnemonic(KeyEvent.VK_B);
		showBarNumberPanelItem.addActionListener(
				e -> context.getGuiActions().showBarNumberPanel(showBarNumberPanelItem.isSelected()));
		result.add(showBarNumberPanelItem);

		result.addSeparator();

		final JCheckBoxMenuItem layeringInEditModeItem = new JCheckBoxMenuItem("Layering in Edit Mode", true);
		layeringInEditModeItem.addActionListener(
				e -> context.getGuiActions().setLayeringInEditMode(layeringInEditModeItem.isSelected()));
		result.add(layeringInEditModeItem);
		final JCheckBoxMenuItem viewerModeItem = new JCheckBoxMenuItem("Viewer Mode", false);
		viewerModeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
		viewerModeItem.addActionListener(e -> context.getGuiActions().setViewerMode(viewerModeItem.isSelected()));
		result.add(viewerModeItem);

		result.addSeparator();

		final JMenuItem zoomInItem = new JMenuItem("Zoom In", KeyEvent.VK_I);
		zoomInItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK));
		zoomInItem.addActionListener(e -> context.getGuiActions().zoomIn());
		result.add(zoomInItem);
		final JMenuItem zoomOutItem = new JMenuItem("Zoom Out", KeyEvent.VK_O);
		zoomOutItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK));
		zoomOutItem.addActionListener(e -> context.getGuiActions().zoomOut());
		result.add(zoomOutItem);
		final JMenuItem resetZoomItem = new JMenuItem("Reset Zoom", KeyEvent.VK_R);
		resetZoomItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.CTRL_DOWN_MASK));
		resetZoomItem.addActionListener(e -> context.getGuiActions().resetZoom());
		result.add(resetZoomItem);

		result.addSeparator();

		final JCheckBoxMenuItem statusBarItem = new JCheckBoxMenuItem("Status Bar", true);
		statusBarItem.addActionListener(e -> context.getGuiActions().showStatusBar(statusBarItem.isSelected()));
		result.add(statusBarItem);

		return result;
	}

	private JMenu createStaffMenu() {
		final JMenu result = new JMenu("Staff");
		result.setMnemonic(KeyEvent.VK_S);

		final JMenuItem addStaffItem = new JMenuItem("Add Staff", KeyEvent.VK_A);
		addStaffItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK));
		addStaffItem.addActionListener(e -> context.getGuiActions().addStaff());
		result.add(addStaffItem);
		final JMenuItem removeStaffItem = new JMenuItem("Delete Staff", KeyEvent.VK_D);
		removeStaffItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK));
		removeStaffItem.addActionListener(e -> context.getGuiActions().deleteStaff());
		result.add(removeStaffItem);

		result.addSeparator();

		final JMenuItem moveStaffUpItem = new JMenuItem("Move Staff Up", KeyEvent.VK_U);
		moveStaffUpItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		moveStaffUpItem.addActionListener(e -> context.getGuiActions().moveStaffUp());
		result.add(moveStaffUpItem);
		final JMenuItem moveStaffDownItem = new JMenuItem("Move Staff Down", KeyEvent.VK_O);
		moveStaffDownItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		moveStaffDownItem.addActionListener(e -> context.getGuiActions().moveStaffDown());
		result.add(moveStaffDownItem);

		result.addSeparator();

		final JCheckBoxMenuItem muteStaffItem = new JCheckBoxMenuItem("Mute Staff", false);
		muteStaffItem.setMnemonic(KeyEvent.VK_M);
		muteStaffItem.addActionListener(e -> context.getGuiActions().setMuteStaff(muteStaffItem.isSelected()));
		result.add(muteStaffItem);
		final JCheckBoxMenuItem bracketWithNextItem = new JCheckBoxMenuItem("Bracket with Next", false);
		bracketWithNextItem.setMnemonic(KeyEvent.VK_B);
		bracketWithNextItem
				.addActionListener(e -> context.getGuiActions().setBracketWithNext(bracketWithNextItem.isSelected()));
		result.add(bracketWithNextItem);
		final JCheckBoxMenuItem braceWithNextItem = new JCheckBoxMenuItem("Brace with Next", false);
		braceWithNextItem.setMnemonic(KeyEvent.VK_R);
		braceWithNextItem
				.addActionListener(e -> context.getGuiActions().setBraceWithNext(braceWithNextItem.isSelected()));
		result.add(braceWithNextItem);
		final JCheckBoxMenuItem connectBarsItem = new JCheckBoxMenuItem("Connect Bars", false);
		connectBarsItem.setMnemonic(KeyEvent.VK_C);
		connectBarsItem.addActionListener(e -> context.getGuiActions().setConnectBars(connectBarsItem.isSelected()));
		result.add(connectBarsItem);
		final JCheckBoxMenuItem layerWithNextItem = new JCheckBoxMenuItem("Layer with Next", false);
		layerWithNextItem.setMnemonic(KeyEvent.VK_L);
		layerWithNextItem
				.addActionListener(e -> context.getGuiActions().setLayerWithNext(layerWithNextItem.isSelected()));
		result.add(layerWithNextItem);

		result.addSeparator();

		final JMenuItem staffPropertiesItem = new JMenuItem("Staff Properties…", KeyEvent.VK_P);
		staffPropertiesItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0));
		staffPropertiesItem.addActionListener(e -> context.getGuiActions().showStaffProperties());

		return result;
	}

	private JMenu createInsertMenu() {
		final JMenu result = new JMenu("Insert");
		result.setMnemonic(KeyEvent.VK_I);

		final JMenuItem noteItem = new JMenuItem("Note", KeyEvent.VK_N);
		noteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
		noteItem.addActionListener(e -> context.getGuiActions().insertNote());
		result.add(noteItem);
		final JMenuItem restItem = new JMenuItem("Rest", KeyEvent.VK_R);
		restItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0));
		restItem.addActionListener(e -> context.getGuiActions().insertRest());
		result.add(restItem);
		final JMenuItem chordMemberItem = new JMenuItem("Chord Member", KeyEvent.VK_C);
		chordMemberItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK));
		chordMemberItem.addActionListener(e -> context.getGuiActions().insertChordMember());
		result.add(chordMemberItem);
		final JMenuItem barLineItem = new JMenuItem("Bar Line", KeyEvent.VK_B);
		barLineItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0));
		barLineItem.addActionListener(e -> context.getGuiActions().insertBarLine());
		result.add(barLineItem);
		final JMenuItem multiMeasureRestItem = new JMenuItem("Multi-measure Rest…", KeyEvent.VK_M);
		multiMeasureRestItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_OPEN_BRACKET, 0));
		multiMeasureRestItem.addActionListener(e -> context.getGuiActions().insertMultiMeasureRest());

		result.addSeparator();

		final JMenuItem spacerItem = new JMenuItem("Spacer…", KeyEvent.VK_A);
		spacerItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_INSERT, 0));
		spacerItem.addActionListener(e -> context.getGuiActions().insertSpacer());
		result.add(spacerItem);
		final JMenuItem boundaryChangeItem = new JMenuItem("Boundary Change…", KeyEvent.VK_B);
		boundaryChangeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_CLOSE_BRACKET, 0));
		boundaryChangeItem.addActionListener(e -> context.getGuiActions().insertBoundaryChange());
		result.add(boundaryChangeItem);
		final JMenuItem markerItem = new JMenuItem("Marker…", KeyEvent.VK_K);
		markerItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_AMPERSAND, 0));
		markerItem.addActionListener(e -> context.getGuiActions().insertMarker());

		result.addSeparator();

		final JMenuItem barLineDecoratedItem = new JMenuItem("Bar Line (Decorated)…", KeyEvent.VK_B);
		barLineDecoratedItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, 0));
		barLineDecoratedItem.addActionListener(e -> context.getGuiActions().insertBarLineDecorated());
		result.add(barLineDecoratedItem);
		final JMenuItem clefItem = new JMenuItem("Clef…", KeyEvent.VK_C);
		clefItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, 0));
		clefItem.addActionListener(e -> context.getGuiActions().insertClef());
		result.add(clefItem);
		final JMenuItem dynamicItem = new JMenuItem("Dynamic…", KeyEvent.VK_D);
		dynamicItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, 0));
		dynamicItem.addActionListener(e -> context.getGuiActions().insertDynamic());
		result.add(dynamicItem);
		final JMenuItem dynamicVarianceItem = new JMenuItem("Dynamic Variance…", KeyEvent.VK_Y);
		dynamicVarianceItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, 0));
		dynamicVarianceItem.addActionListener(e -> context.getGuiActions().insertDynamicVariance());
		result.add(dynamicVarianceItem);
		final JMenuItem flowDirectionItem = new JMenuItem("Flow Direction…", KeyEvent.VK_F);
		flowDirectionItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, 0));
		flowDirectionItem.addActionListener(e -> context.getGuiActions().insertFlowDirection());
		result.add(flowDirectionItem);
		final JMenuItem keySignatureItem = new JMenuItem("Key Signature…", KeyEvent.VK_K);
		keySignatureItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_K, 0));
		keySignatureItem.addActionListener(e -> context.getGuiActions().insertKeySignature());
		result.add(keySignatureItem);
		final JMenuItem performanceStyleItem = new JMenuItem("Performance Style…", KeyEvent.VK_P);
		performanceStyleItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, 0));
		performanceStyleItem.addActionListener(e -> context.getGuiActions().insertPerformanceStyle());
		result.add(performanceStyleItem);
		final JMenuItem specialEndingItem = new JMenuItem("Special Ending…", KeyEvent.VK_S);
		specialEndingItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, 0));
		specialEndingItem.addActionListener(e -> context.getGuiActions().insertSpecialEnding());
		result.add(specialEndingItem);
		final JMenuItem sustainPedalItem = new JMenuItem("Sustain Pedal…", KeyEvent.VK_U);
		sustainPedalItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, 0));
		sustainPedalItem.addActionListener(e -> context.getGuiActions().insertSustainPedal());
		result.add(sustainPedalItem);
		final JMenuItem tempoItem = new JMenuItem("Tempo…", KeyEvent.VK_T);
		tempoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, 0));
		tempoItem.addActionListener(e -> context.getGuiActions().insertTempo());
		result.add(tempoItem);
		final JMenuItem tempoVarianceItem = new JMenuItem("Tempo Variance…", KeyEvent.VK_E);
		tempoVarianceItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, 0));
		tempoVarianceItem.addActionListener(e -> context.getGuiActions().insertTempoVariance());
		result.add(tempoVarianceItem);
		final JMenuItem textItem = new JMenuItem("Text…", KeyEvent.VK_X);
		textItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, 0));
		textItem.addActionListener(e -> context.getGuiActions().insertText());
		result.add(textItem);
		final JMenuItem timeSignatureItem = new JMenuItem("Time Signature…", KeyEvent.VK_G);
		timeSignatureItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, 0));
		timeSignatureItem.addActionListener(e -> context.getGuiActions().insertTimeSignature());
		result.add(timeSignatureItem);

		result.addSeparator();

		final JMenuItem instrumentChangeItem = new JMenuItem("Instrument Change…", KeyEvent.VK_I);
		instrumentChangeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, 0));
		instrumentChangeItem.addActionListener(e -> context.getGuiActions().insertInstrumentChange());
		result.add(instrumentChangeItem);
		final JMenuItem multiPointControllerItem = new JMenuItem("Multi-point Controller…", KeyEvent.VK_L);
		multiPointControllerItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, 0));
		multiPointControllerItem.addActionListener(e -> context.getGuiActions().insertMultiPointController());
		result.add(multiPointControllerItem);
		final JMenuItem objectItem = new JMenuItem("Object…", KeyEvent.VK_J);
		objectItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_J, 0));
		objectItem.addActionListener(e -> context.getGuiActions().insertObject());
		result.add(objectItem);

		return result;
	}

	private JMenu createNotesMenu() {
		final JMenu result = new JMenu("Notes");
		result.setMnemonic(KeyEvent.VK_N);

		final JMenuItem colorItem = new JMenuItem("Color…", KeyEvent.VK_C);
		colorItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SLASH, 0));

		final JMenu durationsMenu = new JMenu("Durations");
		durationsMenu.setMnemonic(KeyEvent.VK_D);
		final JCheckBoxMenuItem wholeItem = new JCheckBoxMenuItem("Whole", false);
		wholeItem.setMnemonic(KeyEvent.VK_W);
		wholeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_1, 0));
		wholeItem.addActionListener(
				e -> context.getGuiActions().setNoteDuration(wholeItem.isSelected() ? NoteDuration.WHOLE : null));
		durationsMenu.add(wholeItem);
		final JCheckBoxMenuItem halfItem = new JCheckBoxMenuItem("Half", false);
		halfItem.setMnemonic(KeyEvent.VK_H);
		halfItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_2, 0));
		halfItem.addActionListener(
				e -> context.getGuiActions().setNoteDuration(halfItem.isSelected() ? NoteDuration.HALF : null));
		durationsMenu.add(halfItem);
		final JCheckBoxMenuItem quarterItem = new JCheckBoxMenuItem("Quarter", false);
		quarterItem.setMnemonic(KeyEvent.VK_Q);
		quarterItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_3, 0));
		quarterItem.addActionListener(
				e -> context.getGuiActions().setNoteDuration(quarterItem.isSelected() ? NoteDuration.QUARTER : null));
		durationsMenu.add(quarterItem);
		final JCheckBoxMenuItem eighthItem = new JCheckBoxMenuItem("Eighth", false);
		eighthItem.setMnemonic(KeyEvent.VK_E);
		eighthItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_4, 0));
		eighthItem.addActionListener(
				e -> context.getGuiActions().setNoteDuration(eighthItem.isSelected() ? NoteDuration.EIGHTH : null));
		durationsMenu.add(eighthItem);
		final JCheckBoxMenuItem sixteenthItem = new JCheckBoxMenuItem("Sixteenth", false);
		sixteenthItem.setMnemonic(KeyEvent.VK_S);
		sixteenthItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_5, 0));
		sixteenthItem.addActionListener(e -> context.getGuiActions()
				.setNoteDuration(sixteenthItem.isSelected() ? NoteDuration.SIXTEENTH : null));
		durationsMenu.add(sixteenthItem);
		final JCheckBoxMenuItem thirtySecondItem = new JCheckBoxMenuItem("Thirty-Second", false);
		thirtySecondItem.setMnemonic(KeyEvent.VK_T);
		thirtySecondItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_6, 0));
		thirtySecondItem.addActionListener(e -> context.getGuiActions()
				.setNoteDuration(thirtySecondItem.isSelected() ? NoteDuration.THIRTY_SECOND : null));
		durationsMenu.add(thirtySecondItem);
		final JCheckBoxMenuItem sixtyFourthItem = new JCheckBoxMenuItem("Sixty-Fourth", false);
		sixtyFourthItem.setMnemonic(KeyEvent.VK_X);
		sixtyFourthItem.addActionListener(e -> context.getGuiActions()
				.setNoteDuration(sixtyFourthItem.isSelected() ? NoteDuration.SIXTY_FOURTH : null));
		durationsMenu.add(sixtyFourthItem);
		durationsMenu.addSeparator();
		final JCheckBoxMenuItem graceItem = new JCheckBoxMenuItem("Grace", false);
		graceItem.setMnemonic(KeyEvent.VK_G);
		graceItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, 0));
		graceItem.addActionListener(e -> context.getGuiActions().setGraceNote(graceItem.isSelected()));
		durationsMenu.add(graceItem);
		result.add(durationsMenu);

		// TODO later
		// final JMenuItem noteHeadsItem = new JMenu("Note Heads");
		// noteHeadsItem.setMnemonic(KeyEvent.VK_H);

		final JMenu accidentalsMenu = new JMenu("Accidentals");
		accidentalsMenu.setMnemonic(KeyEvent.VK_A);
		final JCheckBoxMenuItem naturalItem = new JCheckBoxMenuItem("Natural", false);
		naturalItem.setMnemonic(KeyEvent.VK_N);
		naturalItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_7, 0));
		naturalItem.addActionListener(
				e -> context.getGuiActions().setAccidental(naturalItem.isSelected() ? Accidental.NATURAL : null));
		accidentalsMenu.add(naturalItem);
		final JCheckBoxMenuItem flatItem = new JCheckBoxMenuItem("Flat", false);
		flatItem.setMnemonic(KeyEvent.VK_F);
		flatItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_8, 0));
		flatItem.addActionListener(
				e -> context.getGuiActions().setAccidental(flatItem.isSelected() ? Accidental.FLAT : null));
		accidentalsMenu.add(flatItem);
		final JCheckBoxMenuItem sharpItem = new JCheckBoxMenuItem("Sharp", false);
		sharpItem.setMnemonic(KeyEvent.VK_S);
		sharpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_9, 0));
		sharpItem.addActionListener(
				e -> context.getGuiActions().setAccidental(sharpItem.isSelected() ? Accidental.SHARP : null));
		accidentalsMenu.add(sharpItem);
		final JCheckBoxMenuItem doubleFlatItem = new JCheckBoxMenuItem("Double Flat", false);
		doubleFlatItem.setMnemonic(KeyEvent.VK_L);
		doubleFlatItem.addActionListener(e -> context.getGuiActions()
				.setAccidental(doubleFlatItem.isSelected() ? Accidental.DOUBLE_FLAT : null));
		accidentalsMenu.add(doubleFlatItem);
		final JCheckBoxMenuItem doubleSharpItem = new JCheckBoxMenuItem("Double Sharp", false);
		doubleSharpItem.setMnemonic(KeyEvent.VK_H);
		doubleSharpItem.addActionListener(e -> context.getGuiActions()
				.setAccidental(doubleSharpItem.isSelected() ? Accidental.DOUBLE_SHARP : null));
		accidentalsMenu.add(doubleSharpItem);
		accidentalsMenu.addSeparator();
		final JCheckBoxMenuItem courtesyAccidentalItem = new JCheckBoxMenuItem("Courtesy Accidental", false);
		courtesyAccidentalItem.setMnemonic(KeyEvent.VK_C);
		courtesyAccidentalItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT_PARENTHESIS, 0));
		result.add(accidentalsMenu);

		result.addSeparator();

		final JCheckBoxMenuItem crescendoItem = new JCheckBoxMenuItem("Crescendo", false);
		crescendoItem.setMnemonic(KeyEvent.VK_R);
		crescendoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_LESS, 0));
		crescendoItem.addActionListener(
				e -> context.getGuiActions().setHairPin(crescendoItem.isSelected() ? HairPin.CRESCENDO : null));
		result.add(crescendoItem);
		final JCheckBoxMenuItem diminuendoItem = new JCheckBoxMenuItem("Diminuendo", false);
		diminuendoItem.setMnemonic(KeyEvent.VK_I);
		diminuendoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_GREATER, 0));
		diminuendoItem.addActionListener(
				e -> context.getGuiActions().setHairPin(diminuendoItem.isSelected() ? HairPin.DIMINUENDO : null));
		result.add(diminuendoItem);

		result.addSeparator();

		final JCheckBoxMenuItem accentItem = new JCheckBoxMenuItem("Accent", false);
		accentItem.setMnemonic(KeyEvent.VK_E);
		accentItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0));
		accentItem.addActionListener(e -> context.getGuiActions().setAccent(accentItem.isSelected()));
		result.add(accentItem);
		final JCheckBoxMenuItem dotItem = new JCheckBoxMenuItem("Dot", false);
		dotItem.setMnemonic(KeyEvent.VK_O);
		dotItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, 0));
		dotItem.addActionListener(e -> context.getGuiActions().setDot(dotItem.isSelected()));
		result.add(dotItem);
		final JCheckBoxMenuItem doubleDotItem = new JCheckBoxMenuItem("Double Dot", false);
		doubleDotItem.setMnemonic(KeyEvent.VK_O);
		doubleDotItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COLON, 0));
		doubleDotItem.addActionListener(e -> context.getGuiActions().setDoubleDot(doubleDotItem.isSelected()));
		result.add(doubleDotItem);
		final JCheckBoxMenuItem marcatoItem = new JCheckBoxMenuItem("Marcato", false);
		marcatoItem.setMnemonic(KeyEvent.VK_M);
		marcatoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_CIRCUMFLEX, 0));
		marcatoItem.addActionListener(e -> context.getGuiActions().setMarcato(marcatoItem.isSelected()));
		result.add(marcatoItem);
		final JCheckBoxMenuItem slurItem = new JCheckBoxMenuItem("Slur", false);
		slurItem.setMnemonic(KeyEvent.VK_S);
		slurItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SEMICOLON, 0));
		slurItem.addActionListener(e -> context.getGuiActions().setSlur(slurItem.isSelected()));
		result.add(slurItem);
		final JCheckBoxMenuItem staccatissimoItem = new JCheckBoxMenuItem("Staccatissimo", false);
		staccatissimoItem.setMnemonic(KeyEvent.VK_S);
		staccatissimoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_QUOTE, 0));
		staccatissimoItem
				.addActionListener(e -> context.getGuiActions().setStaccatissimo(staccatissimoItem.isSelected()));
		result.add(staccatissimoItem);
		final JCheckBoxMenuItem staccatoItem = new JCheckBoxMenuItem("Staccato", false);
		staccatoItem.setMnemonic(KeyEvent.VK_S);
		staccatoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, 0));
		staccatoItem.addActionListener(e -> context.getGuiActions().setStaccato(staccatoItem.isSelected()));
		result.add(staccatoItem);
		final JCheckBoxMenuItem tenutoItem = new JCheckBoxMenuItem("Tenuto", false);
		tenutoItem.setMnemonic(KeyEvent.VK_T);
		tenutoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_UNDERSCORE, 0));
		tenutoItem.addActionListener(e -> context.getGuiActions().setTenuto(tenutoItem.isSelected()));
		result.add(tenutoItem);
		final JCheckBoxMenuItem tieItem = new JCheckBoxMenuItem("Tie", false);
		tieItem.setMnemonic(KeyEvent.VK_T);
		tieItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0));
		tieItem.addActionListener(e -> context.getGuiActions().setTie(tieItem.isSelected()));

		result.addSeparator();

		final JCheckBoxMenuItem stemUpItem = new JCheckBoxMenuItem("Stem Up", false);
		stemUpItem.setMnemonic(KeyEvent.VK_M);
		stemUpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK));
		stemUpItem.addActionListener(e -> context.getGuiActions()
				.setStemDirection(stemUpItem.isSelected() ? StemDirection.UP : StemDirection.AUTO));
		result.add(stemUpItem);
		final JCheckBoxMenuItem stemDownItem = new JCheckBoxMenuItem("Stem Down", false);
		stemDownItem.setMnemonic(KeyEvent.VK_M);
		stemDownItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK));
		stemDownItem.addActionListener(e -> context.getGuiActions()
				.setStemDirection(stemDownItem.isSelected() ? StemDirection.DOWN : StemDirection.AUTO));
		result.add(stemDownItem);

		// TODO later: persistent tools

		return result;
	}

	private JMenu createToolsMenu() {
		final JMenu result = new JMenu("Tools");
		result.setMnemonic(KeyEvent.VK_T);

		// TODO lots of items are missing here, add them later

		final JMenuItem muteListItem = new JMenuItem("Mute List", KeyEvent.VK_M);
		muteListItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0));
		muteListItem.addActionListener(e -> context.getGuiActions().showMuteList());
		result.add(muteListItem);

		result.addSeparator();

		final JMenuItem transposeStaffItem = new JMenuItem("Transpose Staff", KeyEvent.VK_T);
		transposeStaffItem.addActionListener(e -> context.getGuiActions().showTransposeStaff());
		result.add(transposeStaffItem);

		result.addSeparator();

		final JMenuItem optionsItem = new JMenuItem("Options…", KeyEvent.VK_O);
		optionsItem.addActionListener(e -> context.getGuiActions().showOptions());
		result.add(optionsItem);

		return result;
	}

	private JMenu createWindowMenu() {
		final JMenu result = new JMenu("Window");
		result.setMnemonic(KeyEvent.VK_W);

		return result;
	}

	private JMenu createHelpMenu() {
		final JMenu result = new JMenu("Help");
		result.setMnemonic(KeyEvent.VK_H);

		final JMenuItem helpItem = new JMenuItem("Help", KeyEvent.VK_H);
		helpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
		helpItem.addActionListener(e -> context.getGuiActions().showHelp());
		result.add(helpItem);

		result.addSeparator();

		final JMenuItem aboutItem = new JMenuItem("About…", KeyEvent.VK_A);
		aboutItem.addActionListener(e -> context.getGuiActions().showAbout());
		result.add(aboutItem);

		return result;
	}

}

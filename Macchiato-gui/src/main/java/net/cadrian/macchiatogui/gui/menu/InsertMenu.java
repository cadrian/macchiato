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

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class InsertMenu extends JMenu {

	private static final long serialVersionUID = 8925004778615856474L;

	private final JMenuItem noteItem;
	private final JMenuItem restItem;
	private final JMenuItem chordMemberItem;
	private final JMenuItem barLineItem;
	private final JMenuItem multiMeasureRestItem;
	private final JMenuItem spacerItem;
	private final JMenuItem boundaryChangeItem;
	private final JMenuItem markerItem;
	private final JMenuItem barLineDecoratedItem;
	private final JMenuItem clefItem;
	private final JMenuItem dynamicItem;
	private final JMenuItem dynamicVarianceItem;
	private final JMenuItem flowDirectionItem;
	private final JMenuItem keySignatureItem;
	private final JMenuItem performanceStyleItem;
	private final JMenuItem specialEndingItem;
	private final JMenuItem sustainPedalItem;
	private final JMenuItem tempoItem;
	private final JMenuItem tempoVarianceItem;
	private final JMenuItem timeSignatureItem;
	private final JMenuItem instrumentChangeItem;
	private final JMenuItem multiPointControllerItem;
	private final JMenuItem objectItem;

	InsertMenu(final ApplicationContext context) {
		super("Insert");
		setMnemonic(KeyEvent.VK_I);

		noteItem = new JMenuItem("Note", KeyEvent.VK_N);
		noteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
		noteItem.addActionListener(e -> context.getInsertActions().insertNote());
		noteItem.setEnabled(false);
		add(noteItem);
		restItem = new JMenuItem("Rest", KeyEvent.VK_R);
		restItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0));
		restItem.addActionListener(e -> context.getInsertActions().insertRest());
		restItem.setEnabled(false);
		add(restItem);
		chordMemberItem = new JMenuItem("Chord Member", KeyEvent.VK_C);
		chordMemberItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK));
		chordMemberItem.addActionListener(e -> context.getInsertActions().insertChordMember());
		chordMemberItem.setEnabled(false);
		add(chordMemberItem);
		barLineItem = new JMenuItem("Bar Line", KeyEvent.VK_B);
		barLineItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0));
		barLineItem.addActionListener(e -> context.getInsertActions().insertBarLine());
		barLineItem.setEnabled(false);
		add(barLineItem);
		multiMeasureRestItem = new JMenuItem("Multi-measure Rest…", KeyEvent.VK_M);
		multiMeasureRestItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_OPEN_BRACKET, 0));
		multiMeasureRestItem.addActionListener(e -> context.getInsertActions().insertMultiMeasureRest());
		multiMeasureRestItem.setEnabled(false);

		addSeparator();

		spacerItem = new JMenuItem("Spacer…", KeyEvent.VK_A);
		spacerItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_INSERT, 0));
		spacerItem.addActionListener(e -> context.getInsertActions().insertSpacer());
		spacerItem.setEnabled(false);
		add(spacerItem);
		boundaryChangeItem = new JMenuItem("Boundary Change…", KeyEvent.VK_B);
		boundaryChangeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_CLOSE_BRACKET, 0));
		boundaryChangeItem.addActionListener(e -> context.getInsertActions().insertBoundaryChange());
		boundaryChangeItem.setEnabled(false);
		add(boundaryChangeItem);
		markerItem = new JMenuItem("Marker…", KeyEvent.VK_K);
		markerItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_AMPERSAND, 0));
		markerItem.addActionListener(e -> context.getInsertActions().insertMarker());
		markerItem.setEnabled(false);

		addSeparator();

		barLineDecoratedItem = new JMenuItem("Bar Line (Decorated)…", KeyEvent.VK_B);
		barLineDecoratedItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, 0));
		barLineDecoratedItem.addActionListener(e -> context.getInsertActions().insertBarLineDecorated());
		barLineDecoratedItem.setEnabled(false);
		add(barLineDecoratedItem);
		clefItem = new JMenuItem("Clef…", KeyEvent.VK_C);
		clefItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, 0));
		clefItem.addActionListener(e -> context.getInsertActions().insertClef());
		clefItem.setEnabled(false);
		add(clefItem);
		dynamicItem = new JMenuItem("Dynamic…", KeyEvent.VK_D);
		dynamicItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, 0));
		dynamicItem.addActionListener(e -> context.getInsertActions().insertDynamic());
		dynamicItem.setEnabled(false);
		add(dynamicItem);
		dynamicVarianceItem = new JMenuItem("Dynamic Variance…", KeyEvent.VK_Y);
		dynamicVarianceItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, 0));
		dynamicVarianceItem.addActionListener(e -> context.getInsertActions().insertDynamicVariance());
		dynamicVarianceItem.setEnabled(false);
		add(dynamicVarianceItem);
		flowDirectionItem = new JMenuItem("Flow Direction…", KeyEvent.VK_F);
		flowDirectionItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, 0));
		flowDirectionItem.addActionListener(e -> context.getInsertActions().insertFlowDirection());
		flowDirectionItem.setEnabled(false);
		add(flowDirectionItem);
		keySignatureItem = new JMenuItem("Key Signature…", KeyEvent.VK_K);
		keySignatureItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_K, 0));
		keySignatureItem.addActionListener(e -> context.getInsertActions().insertKeySignature());
		keySignatureItem.setEnabled(false);
		add(keySignatureItem);
		performanceStyleItem = new JMenuItem("Performance Style…", KeyEvent.VK_P);
		performanceStyleItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, 0));
		performanceStyleItem.addActionListener(e -> context.getInsertActions().insertPerformanceStyle());
		performanceStyleItem.setEnabled(false);
		add(performanceStyleItem);
		specialEndingItem = new JMenuItem("Special Ending…", KeyEvent.VK_S);
		specialEndingItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, 0));
		specialEndingItem.addActionListener(e -> context.getInsertActions().insertSpecialEnding());
		specialEndingItem.setEnabled(false);
		add(specialEndingItem);
		sustainPedalItem = new JMenuItem("Sustain Pedal…", KeyEvent.VK_U);
		sustainPedalItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, 0));
		sustainPedalItem.addActionListener(e -> context.getInsertActions().insertSustainPedal());
		sustainPedalItem.setEnabled(false);
		add(sustainPedalItem);
		tempoItem = new JMenuItem("Tempo…", KeyEvent.VK_T);
		tempoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, 0));
		tempoItem.addActionListener(e -> context.getInsertActions().insertTempo());
		tempoItem.setEnabled(false);
		add(tempoItem);
		tempoVarianceItem = new JMenuItem("Tempo Variance…", KeyEvent.VK_E);
		tempoVarianceItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, 0));
		tempoVarianceItem.addActionListener(e -> context.getInsertActions().insertTempoVariance());
		tempoVarianceItem.setEnabled(false);
		add(tempoVarianceItem);
		final JMenuItem textItem = new JMenuItem("Text…", KeyEvent.VK_X);
		textItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, 0));
		textItem.addActionListener(e -> context.getInsertActions().insertText());
		textItem.setEnabled(false);
		add(textItem);
		timeSignatureItem = new JMenuItem("Time Signature…", KeyEvent.VK_G);
		timeSignatureItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, 0));
		timeSignatureItem.addActionListener(e -> context.getInsertActions().insertTimeSignature());
		timeSignatureItem.setEnabled(false);
		add(timeSignatureItem);

		addSeparator();

		instrumentChangeItem = new JMenuItem("Instrument Change…", KeyEvent.VK_I);
		instrumentChangeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, 0));
		instrumentChangeItem.addActionListener(e -> context.getInsertActions().insertInstrumentChange());
		instrumentChangeItem.setEnabled(false);
		add(instrumentChangeItem);
		multiPointControllerItem = new JMenuItem("Multi-point Controller…", KeyEvent.VK_L);
		multiPointControllerItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, 0));
		multiPointControllerItem.addActionListener(e -> context.getInsertActions().insertMultiPointController());
		multiPointControllerItem.setEnabled(false);
		add(multiPointControllerItem);
		objectItem = new JMenuItem("Object…", KeyEvent.VK_J);
		objectItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_J, 0));
		objectItem.addActionListener(e -> context.getInsertActions().insertObject());
		objectItem.setEnabled(false);
		add(objectItem);
	}

	public JMenuItem getNoteItem() {
		return noteItem;
	}

	public JMenuItem getRestItem() {
		return restItem;
	}

	public JMenuItem getChordMemberItem() {
		return chordMemberItem;
	}

	public JMenuItem getBarLineItem() {
		return barLineItem;
	}

	public JMenuItem getMultiMeasureRestItem() {
		return multiMeasureRestItem;
	}

	public JMenuItem getSpacerItem() {
		return spacerItem;
	}

	public JMenuItem getBoundaryChangeItem() {
		return boundaryChangeItem;
	}

	public JMenuItem getMarkerItem() {
		return markerItem;
	}

	public JMenuItem getBarLineDecoratedItem() {
		return barLineDecoratedItem;
	}

	public JMenuItem getClefItem() {
		return clefItem;
	}

	public JMenuItem getDynamicItem() {
		return dynamicItem;
	}

	public JMenuItem getDynamicVarianceItem() {
		return dynamicVarianceItem;
	}

	public JMenuItem getFlowDirectionItem() {
		return flowDirectionItem;
	}

	public JMenuItem getKeySignatureItem() {
		return keySignatureItem;
	}

	public JMenuItem getPerformanceStyleItem() {
		return performanceStyleItem;
	}

	public JMenuItem getSpecialEndingItem() {
		return specialEndingItem;
	}

	public JMenuItem getSustainPedalItem() {
		return sustainPedalItem;
	}

	public JMenuItem getTempoItem() {
		return tempoItem;
	}

	public JMenuItem getTempoVarianceItem() {
		return tempoVarianceItem;
	}

	public JMenuItem getTimeSignatureItem() {
		return timeSignatureItem;
	}

	public JMenuItem getInstrumentChangeItem() {
		return instrumentChangeItem;
	}

	public JMenuItem getMultiPointControllerItem() {
		return multiPointControllerItem;
	}

	public JMenuItem getObjectItem() {
		return objectItem;
	}

}

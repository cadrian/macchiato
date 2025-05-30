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
 *
 */
package net.cadrian.macchiato.gui.editor;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.GuiActions;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.HairPin;
import net.cadrian.macchiato.nwc.model.NoteDuration;
import net.cadrian.macchiato.nwc.model.StemDirection;

public class NoteEditor extends JComponent {

	private static final long serialVersionUID = 4176582520170180662L;

	private final List<StaffEditor> staves = new ArrayList<>();
	private final List<Integer> barWidths = new ArrayList<>();
	private int focusedStaff;

	private final ApplicationContext context;

	private final class GuiActionsImpl implements GuiActions {
		@Override
		public void previousStaff() {
			if (focusedStaff > 0) {
				setFocusedStaff(focusedStaff - 1);
			}
		}

		@Override
		public void nextStaff() {
			if (focusedStaff < staves.size() - 1) {
				setFocusedStaff(focusedStaff + 1);
			}
		}

		@Override
		public void newBar() {
			// TODO Auto-generated method stub

		}

		@Override
		public void openBar() {
			// TODO Auto-generated method stub

		}

		@Override
		public void saveBar() {
			// TODO Auto-generated method stub

		}

		@Override
		public void saveBarAs() {
			// TODO Auto-generated method stub

		}

		@Override
		public void saveAllBars() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showBarInfo() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showBarHistory() {
			// TODO Auto-generated method stub

		}

		@Override
		public void undo() {
			// TODO Auto-generated method stub

		}

		@Override
		public void redo() {
			// TODO Auto-generated method stub

		}

		@Override
		public void cut() {
			// TODO Auto-generated method stub

		}

		@Override
		public void copy() {
			// TODO Auto-generated method stub

		}

		@Override
		public void paste() {
			// TODO Auto-generated method stub

		}

		@Override
		public void removeChordNote() {
			// TODO Auto-generated method stub

		}

		@Override
		public void setBeam(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setTriplet(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void find() {
			// TODO Auto-generated method stub

		}

		@Override
		public void findNext() {
			// TODO Auto-generated method stub

		}

		@Override
		public void findPrevious() {
			// TODO Auto-generated method stub

		}

		@Override
		public void gotoBar() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showLyricsEditor() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showProperties() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showLabelPanel(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void showBarNumberPanel(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setLayeringInEditMode(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setViewerMode(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void zoomIn() {
			// TODO Auto-generated method stub

		}

		@Override
		public void zoomOut() {
			// TODO Auto-generated method stub

		}

		@Override
		public void resetZoom() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showStatusBar(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void addStaff() {
			// TODO Auto-generated method stub

		}

		@Override
		public void deleteStaff() {
			// TODO Auto-generated method stub

		}

		@Override
		public void moveStaffUp() {
			// TODO Auto-generated method stub

		}

		@Override
		public void moveStaffDown() {
			// TODO Auto-generated method stub

		}

		@Override
		public void setMuteStaff(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setBracketWithNext(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setBraceWithNext(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setConnectBars(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setLayerWithNext(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void showStaffProperties() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertNote() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertRest() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertChordMember() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertBarLine() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertMultiMeasureRest() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertSpacer() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertBoundaryChange() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertMarker() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertBarLineDecorated() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertClef() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertDynamic() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertDynamicVariance() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertFlowDirection() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertKeySignature() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertPerformanceStyle() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertSpecialEnding() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertSustainPedal() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertTempo() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertTempoVariance() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertText() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertTimeSignature() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertInstrumentChange() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertMultiPointController() {
			// TODO Auto-generated method stub

		}

		@Override
		public void insertObject() {
			// TODO Auto-generated method stub

		}

		@Override
		public void setNoteDuration(final NoteDuration duration) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setGraceNote(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setAccidental(final Accidental accidental) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setHairPin(final HairPin hairPin) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setAccent(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setDot(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setDoubleDot(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setMarcato(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setSlur(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setStaccatissimo(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setStaccato(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setTenuto(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setTie(final boolean selected) {
			// TODO Auto-generated method stub

		}

		@Override
		public void setStemDirection(final StemDirection stemDirection) {
			// TODO Auto-generated method stub

		}

		@Override
		public void showMuteList() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showTransposeStaff() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showOptions() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showHelp() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showAbout() {
			// TODO Auto-generated method stub

		}
	}

	public NoteEditor(final ApplicationContext context) {
		this.context = context;
		setLayout(null);
		setBackground(Color.lightGray);
		setForeground(Color.black);
		setOpaque(true);
		setFocusable(true);
		setPreferredSize(new Dimension(0, 0));

		context.setGuiActions(new GuiActionsImpl());

		addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(final KeyEvent e) {
				context.onKeyPressed(e.getKeyCode(), e.getModifiersEx());
			}
		});
	}

	private void setFocusedStaff(final int index) {
		if (focusedStaff >= 0 && focusedStaff < staves.size()) {
			staves.get(focusedStaff).setFocused(false);
		}
		focusedStaff = index;
		staves.get(index).setFocused(true);
		repaint();
	}

	public void setFocusedStaff(final StaffEditor staffEditor) {
		final int index = staves.indexOf(staffEditor);
		if (index >= 0) {
			setFocusedStaff(index);
		}
	}

	@Override
	public void addNotify() {
		super.addNotify();
		requestFocusInWindow();
		repaint();
	}

	public StaffEditor addStaff() {
		final StaffEditor result = new StaffEditor(context, this);

		final int nextFocus = staves.size();
		staves.add(result);

		for (int i = 0; i < barWidths.size(); i++) {
			result.addBar().setWidth(barWidths.get(i));
		}

		computePreferredSize();

		setFocusedStaff(nextFocus);

		return result;
	}

	void computePreferredSize() {
		int preferredWidth = 0;
		int preferredHeight = 0;
		for (final StaffEditor staffEditor : staves) {
			final Dimension size = staffEditor.getPreferredSize();
			preferredWidth = Math.max(preferredWidth, size.width);
			preferredHeight += size.height;
		}
		System.out.println("preferred width: " + preferredWidth + ", preferred height: " + preferredHeight);
		setPreferredSize(new Dimension(preferredWidth, preferredHeight));
		revalidate();
	}

	@Override
	protected void paintComponent(final Graphics g) {
		super.paintComponent(g);

		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

		g2.setColor(getBackground());
		g2.fillRect(clip.x, clip.y, clip.width, clip.height);

		for (final StaffEditor staff : staves) {
			staff.setBounds(0, staves.indexOf(staff) * 100, getWidth(), 100);
			if (clip.intersects(staff.getBounds())) {
				final Graphics2D gs = (Graphics2D) g2.create();
				gs.setClip(staff.getBounds());
				gs.translate(0, staves.indexOf(staff) * 100);
				staff.paint(gs);
			}
		}
	}

	public void addBar() {
		barWidths.add(0);
		for (final StaffEditor staff : staves) {
			staff.addBar();
		}
	}

	void preferredWidthChanged(final StaffEditor staffEditor, final int index, final int preferredBarWidth) {
		int barWidth = 0;
		for (final StaffEditor staff : staves) {
			if (staff != staffEditor) {
				barWidth = Math.max(preferredBarWidth, staff.getBar(index).getPreferredWidth());
			}
		}
		System.out.println("Bar width: bar#" + index + " => " + barWidth);
		for (final StaffEditor staff : staves) {
			staff.getBar(index).setWidth(barWidth);
			barWidths.set(index, barWidth);
		}
		computePreferredSize();
	}

}

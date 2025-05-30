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
		public void setBeam(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setTriplet(boolean selected) {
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
		public void showLabelPanel(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void showBarNumberPanel(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setLayeringInEditMode(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setViewerMode(boolean selected) {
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
		public void showStatusBar(boolean selected) {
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
		public void setMuteStaff(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setBracketWithNext(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setBraceWithNext(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setConnectBars(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setLayerWithNext(boolean selected) {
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
		public void setNoteDuration(NoteDuration duration) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setGraceNote(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setAccidental(Accidental accidental) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setHairPin(HairPin hairPin) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setAccent(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setDot(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setDoubleDot(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setMarcato(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setSlur(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setStaccatissimo(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setStaccato(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setTenuto(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setTie(boolean selected) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void setStemDirection(StemDirection stemDirection) {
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

	private static final long serialVersionUID = 4176582520170180662L;

	private final List<StaffEditor> staves = new ArrayList<>();
	private int focusedStaff;

	private final ApplicationContext context;

	public NoteEditor(final ApplicationContext context) {
		this.context = context;
		setLayout(null);
		setBackground(Color.lightGray);
		setForeground(Color.black);
		setOpaque(true);
		setFocusable(true);
		setPreferredSize(new Dimension(1000, 1000));
		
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

	@Override
	public void addNotify() {
		super.addNotify();
		requestFocusInWindow();
		repaint();
	}

	public void addStaff(final StaffEditor staff) {
		final int nextFocus = staves.size();
		staves.add(staff);

		int preferredWidth = 0;
		int preferredHeight = 0;
		for (final StaffEditor staffEditor : staves) {
			final Dimension size = staffEditor.getPreferredSize();
			preferredWidth = Math.max(preferredWidth, size.width);
			preferredHeight += size.height;
		}
		setPreferredSize(new Dimension(preferredWidth, preferredHeight));

		setFocusedStaff(nextFocus);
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

}

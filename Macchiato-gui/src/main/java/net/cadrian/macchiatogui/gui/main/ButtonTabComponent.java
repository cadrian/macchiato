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
package net.cadrian.macchiatogui.gui.main;

/*
 * Original Copyright (c) 1995, 2008, Oracle and/or its affiliates. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *   - Redistributions of source code must retain the above copyright
 *     notice, this list of conditions and the following disclaimer.
 *
 *   - Redistributions in binary form must reproduce the above copyright
 *     notice, this list of conditions and the following disclaimer in the
 *     documentation and/or other materials provided with the distribution.
 *
 *   - Neither the name of Oracle or the names of its
 *     contributors may be used to endorse or promote products derived
 *     from this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS
 * IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO,
 * THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR
 * PURPOSE ARE DISCLAIMED.  IN NO EVENT SHALL THE COPYRIGHT OWNER OR
 * CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL,
 * EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO,
 * PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
 * NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicButtonUI;

import com.formdev.flatlaf.FlatLaf;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

/**
 * Inspired from
 * https://docs.oracle.com/javase/tutorial/uiswing/examples/components/TabComponentsDemoProject/src/components/ButtonTabComponent.java
 * with slight adjustments for personal taste, modern Java, and specific use in
 * Macchiato
 */
class ButtonTabComponent extends JPanel {

	private static final long serialVersionUID = 2942137408981539750L;

	private final JTabbedPane pane;
	private final ScoreEditor editor;

	interface TabClosing {
		boolean tabClosing(int index);
	}

	ButtonTabComponent(final ScoreEditor editor, final JTabbedPane pane, final TabClosing action) {
		super(new FlowLayout(FlowLayout.LEFT, 0, 0));
		this.pane = Objects.requireNonNull(pane);
		this.editor = Objects.requireNonNull(editor);
		setOpaque(false);

		final JLabel label = new JLabel() {
			private static final long serialVersionUID = 6642431354686113865L;

			@Override
			public String getText() {
				final String title = editor.getName();
				return editor.isDirty() ? title + "*" : title;
			}

			@Override
			public Color getForeground() {
				if (editor.isDirty()) {
					return ThemeColor.DIRTY_TAB.getColor();
				}
				return super.getForeground();
			}
		};

		add(label);
		label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 5));

		final JButton button = new CloseTabButton(action);
		add(button);

		setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));

		editor.addDirtyChangeListener(() -> {
			label.revalidate();
			label.repaint();
		});
	}

	private class CloseTabButton extends JButton {
		private static final long serialVersionUID = 4092251289425958443L;

		public CloseTabButton(final TabClosing action) {
			final int size = 18;
			setPreferredSize(new Dimension(size, size));
			setToolTipText("close this tab");
			setUI(new BasicButtonUI());
			setContentAreaFilled(false);
			setFocusable(false);
			setBorder(BorderFactory.createEtchedBorder());
			setBorderPainted(false);
			addMouseListener(buttonMouseListener);
			setRolloverEnabled(true);
			addActionListener(e -> {
				final int i = pane.indexOfTabComponent(ButtonTabComponent.this);
				if (i != -1 && (action == null || action.tabClosing(i))) {
					pane.remove(i);
				}
			});
		}

		// we don't want to update UI for this button
		@Override
		public void updateUI() {
		}

		// paint the cross
		@Override
		protected void paintComponent(final Graphics g) {
			super.paintComponent(g);
			final Graphics2D g2 = (Graphics2D) g.create();
			// shift the image for pressed buttons
			if (getModel().isPressed()) {
				g2.translate(1, 1);
			}
			g2.setStroke(new BasicStroke(1.5f));
			g2.setColor(FlatLaf.isLafDark() ? Color.white : Color.black);
			if (getModel().isRollover()) {
				g2.setColor(UIManager.getColor("Button.select"));
			}
			final int delta = 6;
			g2.drawLine(delta, delta, getWidth() - delta, getHeight() - delta);
			g2.drawLine(getWidth() - delta, delta, delta, getHeight() - delta);
			g2.dispose();
		}
	}

	private final static MouseListener buttonMouseListener = new MouseAdapter() {
		@Override
		public void mouseEntered(final MouseEvent e) {
			final Component component = e.getComponent();
			if (component instanceof final CloseTabButton button) {
				button.setBorderPainted(true);
			}
		}

		@Override
		public void mouseExited(final MouseEvent e) {
			final Component component = e.getComponent();
			if (component instanceof final CloseTabButton button) {
				button.setBorderPainted(false);
			}
		}
	};
}

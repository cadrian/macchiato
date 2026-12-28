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
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;

import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;

public class LyricsDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final Lyrics working;
	private final JSpinner lineCount;
	private final JComboBox<LabeledValue<LyricsPlacement>> placement;
	private final JComboBox<LabeledValue<LyricsAlignment>> alignment;
	private final JSpinner offset;
	private final JTextArea[] lines = new JTextArea[8];
	private final JTabbedPane tabs = new JTabbedPane();
	private boolean ok;

	public LyricsDialog(final Window parent, final Lyrics source) {
		super(parent, "Lyrics", ModalityType.APPLICATION_MODAL);
		working = source.copy();
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		lineCount = DialogSupport.intSpinner(working.getLyricsCount(), 0, 8, 1);
		placement = DialogSupport.enumCombo(LyricsPlacement.values(), e -> e == LyricsPlacement.TOP ? "Top" : "Bottom");
		alignment = DialogSupport.enumCombo(LyricsAlignment.values(),
				e -> e == LyricsAlignment.START ? "Start of Accidental/Note" : "Standard Rules");
		offset = DialogSupport.intSpinner(working.getOffset(), -1000, 1000, 1);
		DialogSupport.select(placement, working.getPlacement());
		DialogSupport.select(alignment, working.getAlignment());

		final FormPanel config = new FormPanel();
		config.addRow("Line Count", lineCount);
		config.addRow("Placement", placement);
		config.addRow("Align Syllable Using", alignment);
		config.addRow("Offset", offset);
		tabs.addTab("Configuration", config);

		for (int i = 0; i < lines.length; i++) {
			lines[i] = new JTextArea(10, 40);
			lines[i].setLineWrap(true);
			lines[i].setWrapStyleWord(true);
			final String text = working.getLyrics(i);
			if (text != null) {
				lines[i].setText(text);
			}
			final JPanel panel = new JPanel(new BorderLayout());
			panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
			final JScrollPane scroll = new JScrollPane(lines[i]);
			scroll.setPreferredSize(new Dimension(420, 220));
			panel.add(scroll, BorderLayout.CENTER);
			tabs.addTab("Lyric " + (i + 1), panel);
		}
		lineCount.addChangeListener(e -> updateEnabledTabs());
		updateEnabledTabs();

		final JButton okButton = new JButton("OK");
		okButton.addActionListener(e -> {
			ok = true;
			dispose();
		});
		final JButton cancelButton = new JButton("Cancel");
		cancelButton.addActionListener(e -> cancel());

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(tabs, BorderLayout.CENTER);
		content.add(DialogSupport.createButtonBar(okButton, cancelButton), BorderLayout.SOUTH);
		setContentPane(content);
		DialogSupport.bindEscapeToCancel(this, this::cancel);
		getRootPane().setDefaultButton(okButton);
	}

	private void updateEnabledTabs() {
		final int count = (Integer) lineCount.getValue();
		for (int i = 0; i < lines.length; i++) {
			tabs.setEnabledAt(i + 1, i < count);
		}
		if (tabs.getSelectedIndex() > count) {
			tabs.setSelectedIndex(0);
		}
	}

	private void cancel() {
		ok = false;
		dispose();
	}

	public boolean showDialog() {
		pack();
		setLocationRelativeTo(getOwner());
		setVisible(true);
		return ok;
	}

	public Lyrics getLyrics() {
		final Lyrics result = new Lyrics();
		result.setPlacement(DialogSupport.selected(placement));
		result.setAlignment(DialogSupport.selected(alignment));
		result.setOffset(((Number) offset.getValue()).intValue());
		final int count = (Integer) lineCount.getValue();
		result.setLineCount(count);
		for (int i = 0; i < count; i++) {
			result.setLyrics(i, lines[i].getText());
		}
		return result;
	}

}

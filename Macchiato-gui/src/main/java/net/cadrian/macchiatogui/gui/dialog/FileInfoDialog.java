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
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import net.cadrian.macchiatogui.nwc.model.SongInfo;

public class FileInfoDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final JTextField title = new JTextField(36);
	private final JTextField author = new JTextField(36);
	private final JTextField lyricist = new JTextField(36);
	private final JTextField copyright1 = new JTextField(36);
	private final JTextField copyright2 = new JTextField(36);
	private final JTextArea comments = new JTextArea(6, 36);
	private boolean ok;

	public FileInfoDialog(final Window parent, final SongInfo source) {
		super(parent, "File Info", ModalityType.APPLICATION_MODAL);
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		title.setText(value(source.getTitle()));
		author.setText(value(source.getAuthor()));
		lyricist.setText(value(source.getLyricist()));
		copyright1.setText(value(source.getCopyright1()));
		copyright2.setText(value(source.getCopyright2()));
		comments.setText(value(source.getComments()));
		comments.setLineWrap(true);
		comments.setWrapStyleWord(true);

		final FormPanel form = new FormPanel();
		form.addRow("Title", title);
		form.addRow("Author", author);
		form.addRow("Lyricist", lyricist);
		form.addRow("Copyright 1", copyright1);
		form.addRow("Copyright 2", copyright2);
		form.addRow("Comments", new JScrollPane(comments));

		final JButton okButton = new JButton("OK");
		okButton.addActionListener(e -> {
			ok = true;
			dispose();
		});
		final JButton cancelButton = new JButton("Cancel");
		cancelButton.addActionListener(e -> cancel());

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(form, BorderLayout.CENTER);
		content.add(DialogSupport.createButtonBar(okButton, cancelButton), BorderLayout.SOUTH);
		setContentPane(content);
		DialogSupport.bindEscapeToCancel(this, this::cancel);
		getRootPane().setDefaultButton(okButton);
	}

	private static String value(final String source) {
		return source == null ? "" : source;
	}

	private static String trimmed(final JTextField field) {
		return trimmed(field.getText());
	}

	private static String trimmed(final String text) {
		return text == null || text.isBlank() ? null : text;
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

	public SongInfo getSongInfo() {
		final SongInfo result = new SongInfo();
		result.setTitle(trimmed(title));
		result.setAuthor(trimmed(author));
		result.setLyricist(trimmed(lyricist));
		result.setCopyright1(trimmed(copyright1));
		result.setCopyright2(trimmed(copyright2));
		result.setComments(trimmed(comments.getText()));
		return result;
	}

}

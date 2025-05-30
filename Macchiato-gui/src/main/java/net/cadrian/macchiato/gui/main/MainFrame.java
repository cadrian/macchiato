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
package net.cadrian.macchiato.gui.main;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.WindowConstants;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.NoteEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 8333866962573842094L;

	private final NoteEditor noteEditor;

	private final ApplicationContext context;

	public MainFrame(final ApplicationContext context) {
		super("Macchiato - Music Notation Editor");
		setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		setLocationRelativeTo(null); // Center the frame on the screen
		setResizable(true);

		this.context = context;
		noteEditor = new NoteEditor(context);

		final JPanel content = new JPanel();
		content.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane(noteEditor);
		content.add(noteEditorScroll, BorderLayout.CENTER);

		// TODO this is an example, remove it later
		final StaffEditor staff1 = new StaffEditor(context);
		staff1.setFocused(true); // Set the first staff as focused
		final StaffEditor staff2 = new StaffEditor(context);
		final StaffEditor staff3 = new StaffEditor(context);
		noteEditor.addStaff(staff1);
		noteEditor.addStaff(staff2);
		noteEditor.addStaff(staff3);

		setContentPane(content);

		noteEditor.requestFocusInWindow();
		
		setJMenuBar(new MainMenuBar(context));

		setSize(800, 600);
	}

}

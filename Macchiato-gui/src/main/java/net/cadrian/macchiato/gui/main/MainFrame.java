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

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.KeyActions;
import net.cadrian.macchiato.gui.editor.BarEditor;
import net.cadrian.macchiato.gui.editor.NoteEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.BarNote;
import net.cadrian.macchiato.gui.menu.MainMenuBar;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 8333866962573842094L;

	private final ApplicationContext context;

	private final JTabbedPane tabs;

	private final MainMenuBar menubar;

	public MainFrame(final ApplicationContext context) {
		super("Macchiato - Music Notation Editor");
		setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		setLocationRelativeTo(null); // Center the frame on the screen
		setResizable(true);

		this.context = context;

		menubar = new MainMenuBar(context);
		setJMenuBar(menubar);

		tabs = new JTabbedPane(SwingConstants.BOTTOM, JTabbedPane.SCROLL_TAB_LAYOUT);
		setContentPane(tabs);

		openExample();
		setSize(800, 600);
	}

	private void openExample() {
		final NoteEditor noteEditor = new NoteEditor(context);

		final JPanel noteEditorPanel = new JPanel();
		noteEditorPanel.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane(noteEditor);
		noteEditorPanel.add(noteEditorScroll, BorderLayout.CENTER);

		// TODO this is an example, remove it later

		final StaffEditor staff1 = noteEditor.addStaff();
		final StaffEditor staff2 = noteEditor.addStaff();
		final StaffEditor staff3 = noteEditor.addStaff();

		noteEditor.setFocusedStaff(staff1); // Set the focused staff in the note editor
		for (int i = 0; i < 32; i++) {
			noteEditor.addBar();
		}

		for (int i = 0; i < 32; i++) {
			final BarEditor bar = staff1.getBar(i);

			bar.addElement(new BarNote(context));
			bar.addElement(new BarNote(context));
			bar.addElement(new BarNote(context));
			bar.addElement(new BarNote(context));
		}

		// end of example

		noteEditor.requestFocusInWindow();

		addTab("example", noteEditorPanel);
	}

	private void addTab(final String title, final JPanel noteEditorPanel) {
		tabs.addTab(title, noteEditorPanel);
		final JMenuItem item = new JMenuItem(title);
		item.addActionListener(e -> tabs.setSelectedIndex(tabs.indexOfComponent(noteEditorPanel)));

		final int index = tabs.indexOfComponent(noteEditorPanel);
		tabs.setTabComponentAt(index, new ButtonTabComponent(title, tabs, (i) -> {
			// TODO need to ask to save before closing (if modified)
			menubar.getWindowMenu().add(item);
			return true;
		}));

		menubar.getWindowMenu().add(item);
	}

}

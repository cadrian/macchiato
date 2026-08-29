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

import javax.swing.JMenuBar;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class MainMenuBar extends JMenuBar {

	private static final long serialVersionUID = 5237335232850181080L;

	private final FileMenu fileMenu;
	private final EditMenu editMenu;
	private final ViewMenu viewMenu;
	private final StaffMenu staffMenu;
	private final InsertMenu insertMenu;
	private final NotesMenu notesMenu;
	private final ToolsMenu toolsMenu;
	private final WindowMenu windowMenu;
	private final HelpMenu helpMenu;

	public MainMenuBar(final ApplicationContext context) {
		fileMenu = new FileMenu(context);
		editMenu = new EditMenu(context);
		viewMenu = new ViewMenu(context);
		staffMenu = new StaffMenu(context);
		insertMenu = new InsertMenu(context);
		notesMenu = new NotesMenu(context);
		toolsMenu = new ToolsMenu(context);
		windowMenu = new WindowMenu(context);
		helpMenu = new HelpMenu(context);

		add(fileMenu);
		add(editMenu);
		add(viewMenu);
		add(staffMenu);
		add(insertMenu);
		add(notesMenu);
		add(toolsMenu);
		add(windowMenu);
		add(helpMenu);
	}

	public FileMenu getFileMenu() {
		return fileMenu;
	}

	public EditMenu getEditMenu() {
		return editMenu;
	}

	public ViewMenu getViewMenu() {
		return viewMenu;
	}

	public StaffMenu getStaffMenu() {
		return staffMenu;
	}

	public NotesMenu getNotesMenu() {
		return notesMenu;
	}

	public ToolsMenu getToolsMenu() {
		return toolsMenu;
	}

	public WindowMenu getWindowMenu() {
		return windowMenu;
	}

	@Override
	public HelpMenu getHelpMenu() {
		return helpMenu;
	}

}

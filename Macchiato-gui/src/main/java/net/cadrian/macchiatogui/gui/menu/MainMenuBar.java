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

	public InsertMenu getInsertMenu() {
		return insertMenu;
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

	public HelpMenu getHelpMenu() {
		return helpMenu;
	}

}

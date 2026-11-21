package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class SaveAllFilesAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onSaveAll;

	public SaveAllFilesAction(final Runnable onSaveAll) {
		super(ActionId.FILE_SAVE_ALL, "Save All");
		this.onSaveAll = onSaveAll;
		withMnemonic(KeyEvent.VK_L);
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onSaveAll != null) {
			onSaveAll.run();
		}
	}

}

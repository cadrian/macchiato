package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

public class OpenFileAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onOpenFile;

	public OpenFileAction(final Runnable onOpenFile) {
		super(ActionId.FILE_OPEN, "Open…");
		this.onOpenFile = onOpenFile;
		withMnemonic(KeyEvent.VK_O);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onOpenFile != null) {
			onOpenFile.run();
		}
	}

}

package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

public class NewFileAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onNewFile;

	public NewFileAction(final Runnable onNewFile) {
		super(ActionId.FILE_NEW, "New…");
		this.onNewFile = onNewFile;
		withMnemonic(KeyEvent.VK_N);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onNewFile != null) {
			onNewFile.run();
		}
	}

}

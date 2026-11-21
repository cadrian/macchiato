package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

public class QuitAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onQuit;

	public QuitAction(final Runnable onQuit) {
		super(ActionId.FILE_QUIT, "Quit");
		this.onQuit = onQuit;
		withMnemonic(KeyEvent.VK_Q);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onQuit != null) {
			onQuit.run();
		}
	}

}

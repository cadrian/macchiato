package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ShowFileInfoAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Consumer<ScoreEditor> onShowInfo;

	public ShowFileInfoAction(final Consumer<ScoreEditor> onShowInfo) {
		super(ActionId.FILE_INFO, "Info");
		this.onShowInfo = onShowInfo;
		withMnemonic(KeyEvent.VK_I);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (onShowInfo != null) {
			onShowInfo.accept(editor);
		}
	}

}

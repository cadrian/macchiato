package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class SaveFileAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Consumer<ScoreEditor> onSave;

	public SaveFileAction(final Consumer<ScoreEditor> onSave) {
		super(ActionId.FILE_SAVE, "Save");
		this.onSave = onSave;
		withMnemonic(KeyEvent.VK_S);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (onSave != null) {
			onSave.accept(editor);
		}
	}

}

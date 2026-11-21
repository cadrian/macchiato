package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class SaveFileAsAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Consumer<ScoreEditor> onSaveAs;

	public SaveFileAsAction(final Consumer<ScoreEditor> onSaveAs) {
		super(ActionId.FILE_SAVE_AS, "Save As…");
		this.onSaveAs = onSaveAs;
		withMnemonic(KeyEvent.VK_A);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (onSaveAs != null) {
			onSaveAs.accept(editor);
		}
	}

}

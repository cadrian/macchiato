package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ShowFileHistoryAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Consumer<ScoreEditor> onShowHistory;

	public ShowFileHistoryAction(final Consumer<ScoreEditor> onShowHistory) {
		super(ActionId.FILE_HISTORY, "History");
		this.onShowHistory = onShowHistory;
		withMnemonic(KeyEvent.VK_H);
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (onShowHistory != null) {
			onShowHistory.accept(editor);
		}
	}

}

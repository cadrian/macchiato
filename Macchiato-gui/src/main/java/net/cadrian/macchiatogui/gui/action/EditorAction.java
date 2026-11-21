package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public abstract class EditorAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private ScoreEditor currentEditor;

	protected EditorAction(final String id, final String name) {
		super(id, name);
		setEnabled(false);
	}

	public void setEditor(final ScoreEditor editor) {
		this.currentEditor = editor;
		updateState(editor);
	}

	public ScoreEditor getEditor() {
		return currentEditor;
	}

	public void updateState(final ScoreEditor editor) {
		setEnabled(editor != null);
	}

	@Override
	public final void actionPerformed(final ActionEvent e) {
		if (currentEditor != null && isEnabled()) {
			actionPerformed(e, currentEditor);
		}
	}

	protected abstract void actionPerformed(ActionEvent e, ScoreEditor editor);

}

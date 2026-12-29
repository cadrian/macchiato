package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public abstract class EditorAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private static final Logger LOGGER = LoggerFactory.getLogger(EditorAction.class);

	private ScoreEditor currentEditor;

	protected EditorAction(final String id, final String name) {
		super(id, name);
		setEnabled(false);
	}

	protected EditorAction(final ActionMetadata metadata) {
		this(metadata.id(), metadata.name());
		withMnemonic(metadata.mnemonic());
		withAccelerator(metadata.accelerator());
		withDescription(metadata.name());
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
		LOGGER.debug("action {} performed: editor={}, enabled={}", getValue(NAME), currentEditor, isEnabled());
		if (currentEditor != null && isEnabled()) {
			actionPerformed(e, currentEditor);
		}
	}

	protected abstract void actionPerformed(ActionEvent e, ScoreEditor editor);

}

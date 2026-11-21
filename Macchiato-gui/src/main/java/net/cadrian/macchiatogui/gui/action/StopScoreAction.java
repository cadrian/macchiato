package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class StopScoreAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onStop;

	public StopScoreAction(final Runnable onStop) {
		super(ActionId.STOP_SCORE, "Stop");
		this.onStop = onStop;
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F6, 0));
		withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (onStop != null) {
			onStop.run();
		}
	}

}

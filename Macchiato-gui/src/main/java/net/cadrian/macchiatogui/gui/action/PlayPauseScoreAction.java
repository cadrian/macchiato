package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class PlayPauseScoreAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onPlayPause;

	public PlayPauseScoreAction(final Runnable onPlayPause) {
		super(ActionId.PLAY_PAUSE_SCORE, "Play / Pause");
		this.onPlayPause = onPlayPause;
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (onPlayPause != null) {
			onPlayPause.run();
		}
	}

}

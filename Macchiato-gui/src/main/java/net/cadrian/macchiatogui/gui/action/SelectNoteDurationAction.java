package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public class SelectNoteDurationAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final NoteDuration duration;

	public SelectNoteDurationAction(final String id, final String name, final NoteDuration duration,
			final int keyEvent, final int numpadKeyEvent) {
		super(id, name);
		this.duration = duration;
		withAccelerator(KeyStroke.getKeyStroke(keyEvent, 0));
		withSecondaryKeyStroke(KeyStroke.getKeyStroke(numpadKeyEvent, 0));
	}

	public SelectNoteDurationAction(final String id, final String name, final NoteDuration duration) {
		super(id, name);
		this.duration = duration;
	}

	public NoteDuration getDuration() {
		return duration;
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.selectDuration(duration);
	}

}

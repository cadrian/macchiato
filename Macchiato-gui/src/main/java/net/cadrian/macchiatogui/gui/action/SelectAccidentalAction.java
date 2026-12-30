package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.Accidental;

public class SelectAccidentalAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Accidental accidental;

	public SelectAccidentalAction(final String id, final String name, final Accidental accidental) {
		super(id, name);
		this.accidental = accidental;
	}

	public SelectAccidentalAction(final String id, final String name, final Accidental accidental,
			final int keyEvent, final int numpadKeyEvent) {
		this(id, name, accidental);
		withAccelerator(KeyStroke.getKeyStroke(keyEvent, 0));
		withSecondaryKeyStroke(KeyStroke.getKeyStroke(numpadKeyEvent, 0));
	}

	public Accidental getAccidental() {
		return accidental;
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.selectAccidental(accidental);
	}

}

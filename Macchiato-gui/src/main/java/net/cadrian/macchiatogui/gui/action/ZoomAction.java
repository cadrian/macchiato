package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ZoomAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Type {
		IN(ActionId.VIEW_ZOOM_IN, "Zoom In", KeyEvent.VK_I, KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK)),
		OUT(ActionId.VIEW_ZOOM_OUT, "Zoom Out", KeyEvent.VK_O, KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK)),
		RESET(ActionId.VIEW_RESET_ZOOM, "Reset Zoom", KeyEvent.VK_R, KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.CTRL_DOWN_MASK));

		private final String id;
		private final String name;
		private final int mnemonic;
		private final KeyStroke accelerator;

		Type(final String id, final String name, final int mnemonic, final KeyStroke accelerator) {
			this.id = id;
			this.name = name;
			this.mnemonic = mnemonic;
			this.accelerator = accelerator;
		}
	}

	private final Type type;

	public ZoomAction(final Type type) {
		super(type.id, type.name);
		this.type = type;
		withMnemonic(type.mnemonic);
		withAccelerator(type.accelerator);
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		switch (type) {
		case IN -> editor.zoomIn();
		case OUT -> editor.zoomOut();
		case RESET -> editor.resetZoom();
		}
	}

}

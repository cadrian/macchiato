package net.cadrian.macchiatogui.gui.action;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.KeyStroke;

public abstract class BaseAction extends AbstractAction {

	private static final long serialVersionUID = 1L;

	private final String id;
	private final List<KeyStroke> secondaryKeyStrokes = new ArrayList<>();

	protected BaseAction(final String id, final String name) {
		super(name);
		this.id = id;
		putValue(Action.ACTION_COMMAND_KEY, id);
	}

	public String getId() {
		return id;
	}

	public BaseAction withMnemonic(final int mnemonic) {
		putValue(Action.MNEMONIC_KEY, mnemonic);
		return this;
	}

	public BaseAction withAccelerator(final KeyStroke accelerator) {
		putValue(Action.ACCELERATOR_KEY, accelerator);
		return this;
	}

	public BaseAction withDescription(final String description) {
		putValue(Action.SHORT_DESCRIPTION, description);
		return this;
	}

	public BaseAction withIcon(final Icon icon) {
		putValue(Action.SMALL_ICON, icon);
		return this;
	}

	public BaseAction withSecondaryKeyStroke(final KeyStroke keyStroke) {
		if (keyStroke != null) {
			secondaryKeyStrokes.add(keyStroke);
		}
		return this;
	}

	public List<KeyStroke> getSecondaryKeyStrokes() {
		return Collections.unmodifiableList(secondaryKeyStrokes);
	}

}

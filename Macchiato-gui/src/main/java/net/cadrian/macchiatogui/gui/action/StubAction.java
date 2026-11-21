package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StubAction extends BaseAction {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LoggerFactory.getLogger(StubAction.class);

	public StubAction(final String id, final String name) {
		super(id, name);
		setEnabled(false);
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		LOGGER.debug("Stub action triggered: {}", getId());
	}

}

package net.cadrian.macchiato.gui.editor.element;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.MusicalElement;

abstract class AbstractMusicalElement implements MusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(AbstractMusicalElement.class);

	private long startTime;
	private long duration;
	private int position;

	protected AbstractMusicalElement(final long startTime) {
		LOGGER.debug("{}: {}", getClass().getSimpleName(), startTime);
		this.startTime = startTime;
	}

	@Override
	public long getStartTime() {
		return startTime;
	}

	public void setStartTime(final long startTime) {
		this.startTime = startTime;
	}

	@Override
	public long getDuration() {
		return duration;
	}

	public void setDuration(final long duration) {
		this.duration = duration;
	}

	@Override
	public int getPosition() {
		return position;
	}

	@Override
	public void setPosition(final int position) {
		this.position = position;
	}

}

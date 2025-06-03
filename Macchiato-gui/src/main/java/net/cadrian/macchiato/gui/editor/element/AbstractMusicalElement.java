/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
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
	
	@Override
	public double getAccidentalWidth(double zoom) {
		return 0;
	}
	
	@Override
	public int getAccidentalOffset() {
		return 0;
	}
	
	@Override
	public void setAccidentalOffset(int offset) {
		// ignored
	}

}

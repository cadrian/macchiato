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
package net.cadrian.macchiatogui.gui.editor.element;

import net.cadrian.macchiatogui.nwc.model.Visibility;

abstract class AbstractTimedMusicalElement extends AbstractMusicalElement {

	private long duration;
	private boolean playing;

	protected AbstractTimedMusicalElement(final long startTime, final String color, final Visibility visibility,
			final boolean wide) {
		super(startTime, color, visibility, wide);
	}

	@Override
	public long getDuration() {
		return duration;
	}

	protected void setDuration(final long duration) {
		this.duration = duration;
	}

	@Override
	public boolean playAt(final long time) {
		playing = time >= getStartTime() && time < getStartTime() + duration;
		return playing;
	}

	@Override
	public void stopPlaying() {
		playing = false;
	}

	protected boolean isPlaying() {
		return playing;
	}

	@Override
	public String toString() {
		return "AbstractTimedMusicalElement [duration=" + duration + ", toString()=" + super.toString() + "]";
	}

}

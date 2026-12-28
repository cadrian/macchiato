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
package net.cadrian.macchiatogui.nwc.model;

public class Rest extends VisibleElement {

	private Duration duration;
	private SlurDirection slurDirection = SlurDirection.AUTO;
	private LyricSyllableMode lyricSyllableMode = LyricSyllableMode.DEFAULT;
	private float extraDotSpacing;

	public Rest() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitRest(this);
	}

	public Duration getDuration() {
		return duration;
	}

	public void setDuration(final Duration duration) {
		this.duration = duration;
	}

	public SlurDirection getSlurDirection() {
		return slurDirection;
	}

	public void setSlurDirection(final SlurDirection slurDirection) {
		this.slurDirection = slurDirection;
	}

	public boolean isLyricNever() {
		return lyricSyllableMode == LyricSyllableMode.NEVER;
	}

	public void setLyricNever(final boolean lyricNever) {
		this.lyricSyllableMode = lyricNever ? LyricSyllableMode.NEVER : LyricSyllableMode.DEFAULT;
	}

	public LyricSyllableMode getLyricSyllableMode() {
		return lyricSyllableMode;
	}

	public void setLyricSyllableMode(final LyricSyllableMode mode) {
		lyricSyllableMode = mode == null ? LyricSyllableMode.DEFAULT : mode;
	}

	public float getExtraDotSpacing() {
		return extraDotSpacing;
	}

	public void setExtraDotSpacing(final float extraDotSpacing) {
		this.extraDotSpacing = extraDotSpacing;
	}

	@Override
	public String toString() {
		return "Rest [duration=" + duration + ", slurDirection=" + slurDirection + ", lyricMode=" + lyricSyllableMode
				+ ", extraDotSpacing=" + extraDotSpacing + ", " + super.toString() + "]";
	}

}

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
package net.cadrian.macchiato.nwc.model;

public class StaffProperties {

	private EndingBar endingBar = EndingBar.SECTION_CLOSE;
	private boolean visible;
	private int boundaryTop;
	private int boundaryBottom;
	private int lines;
	private final WithNextStaff withNextStaff = new WithNextStaff();
	private String color;
	private boolean muted;
	private int volume;
	private int stereoPan;
	private int device;
	private int channel;

	StaffProperties() {
		// package only
	}

	public EndingBar getEndingBar() {
		return endingBar;
	}

	public void setEndingBar(final EndingBar endingBar) {
		this.endingBar = endingBar;
	}

	public boolean isVisible() {
		return visible;
	}

	public void setVisible(final boolean visible) {
		this.visible = visible;
	}

	public int getBoundaryTop() {
		return boundaryTop;
	}

	public void setBoundaryTop(final int boundaryTop) {
		this.boundaryTop = boundaryTop;
	}

	public int getBoundaryBottom() {
		return boundaryBottom;
	}

	public void setBoundaryBottom(final int boudaryBottom) {
		this.boundaryBottom = boudaryBottom;
	}

	public int getLines() {
		return lines;
	}

	public void setLines(final int lines) {
		this.lines = lines;
	}

	public String getColor() {
		return color;
	}

	public void setColor(final String color) {
		this.color = color;
	}

	public WithNextStaff getWithNextStaff() {
		return withNextStaff;
	}

	public boolean isMuted() {
		return muted;
	}

	public void setMuted(final boolean muted) {
		this.muted = muted;
	}

	public int getVolume() {
		return volume;
	}

	public void setVolume(final int volume) {
		this.volume = volume;
	}

	public int getStereoPan() {
		return stereoPan;
	}

	public void setStereoPan(final int stereoPan) {
		this.stereoPan = stereoPan;
	}

	public int getDevice() {
		return device;
	}

	public void setDevice(final int device) {
		this.device = device;
	}

	public int getChannel() {
		return channel;
	}

	public void setChannel(final int channel) {
		this.channel = channel;
	}

}

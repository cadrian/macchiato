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

public class StaffProperties {

	private EndingBar endingBar = EndingBar.SECTION_CLOSE;
	private boolean visible = true;
	private int boundaryTop;
	private int boundaryBottom;
	private int lines = 5;
	private boolean linesSpecified;
	private final WithNextStaff withNextStaff = new WithNextStaff();
	private String color;
	private boolean muted;
	private int volume;
	private int stereoPan;
	private int device;
	private int channel;
	private boolean layeredLowerVoiceDotPlacement;

	StaffProperties() {
		// package only
	}

	public StaffProperties copy() {
		final StaffProperties result = new StaffProperties();
		result.copyFrom(this);
		return result;
	}

	public void copyFrom(final StaffProperties source) {
		endingBar = source.endingBar;
		visible = source.visible;
		boundaryTop = source.boundaryTop;
		boundaryBottom = source.boundaryBottom;
		lines = source.lines;
		linesSpecified = source.linesSpecified;
		final WithNextStaff sourceWithNext = source.withNextStaff;
		withNextStaff.setBracket(sourceWithNext.isBracket());
		withNextStaff.setBrace(sourceWithNext.isBrace());
		withNextStaff.setConnectBars(sourceWithNext.isConnectBars());
		withNextStaff.setLayer(sourceWithNext.isLayer());
		color = source.color;
		muted = source.muted;
		volume = source.volume;
		stereoPan = source.stereoPan;
		device = source.device;
		channel = source.channel;
		layeredLowerVoiceDotPlacement = source.layeredLowerVoiceDotPlacement;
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
		boundaryBottom = boudaryBottom;
	}

	public int getLines() {
		return lines;
	}

	public boolean isLinesSpecified() {
		return linesSpecified;
	}

	public void setLines(final int lines) {
		this.lines = lines;
		this.linesSpecified = true;
	}

	/** Restore the model default (5) while omitting the explicit nwctxt field. */
	public void clearLinesSpecified() {
		this.lines = 5;
		this.linesSpecified = false;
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

	public boolean isLayeredLowerVoiceDotPlacement() {
		return layeredLowerVoiceDotPlacement;
	}

	public void setLayeredLowerVoiceDotPlacement(final boolean layeredLowerVoiceDotPlacement) {
		this.layeredLowerVoiceDotPlacement = layeredLowerVoiceDotPlacement;
	}

}

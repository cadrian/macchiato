package net.cadrian.macchiatogui.gui.menu;

import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class DefaultToolBarActions implements ToolBarActions {

	private volatile boolean muteStaff;
	private volatile boolean viewerMode;
	private volatile boolean layeringMode;
	private volatile boolean slur;
	private volatile boolean tie;
	private volatile StemDirection stemDirection = StemDirection.AUTO;

	@Override
	public void setMuteStaff(final boolean selected) {
		this.muteStaff = selected;
	}

	@Override
	public boolean isMuteStaff() {
		return muteStaff;
	}

	@Override
	public void setViewerMode(final boolean selected) {
		this.viewerMode = selected;
	}

	@Override
	public boolean isViewerMode() {
		return viewerMode;
	}

	@Override
	public void setLayeringMode(final boolean selected) {
		this.layeringMode = selected;
	}

	@Override
	public boolean isLayeringMode() {
		return layeringMode;
	}

	@Override
	public void setSlur(final boolean selected) {
		this.slur = selected;
	}

	@Override
	public boolean isSlur() {
		return slur;
	}

	@Override
	public void setTie(final boolean selected) {
		this.tie = selected;
	}

	@Override
	public boolean isTie() {
		return tie;
	}

	@Override
	public void setStemDirection(final StemDirection direction) {
		this.stemDirection = direction == null ? StemDirection.AUTO : direction;
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	@Override
	public void refresh() {
	}

}

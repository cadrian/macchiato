package net.cadrian.macchiatogui.gui.menu;

public class DefaultToolBarActions implements ToolBarActions {

	private volatile boolean muteStaff;
	private volatile boolean viewerMode;
	private volatile boolean layeringMode;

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
	public void refresh() {
	}

}

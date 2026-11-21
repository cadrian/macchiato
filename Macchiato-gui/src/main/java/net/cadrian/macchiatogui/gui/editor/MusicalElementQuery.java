package net.cadrian.macchiatogui.gui.editor;

import java.awt.Graphics2D;

public class MusicalElementQuery implements MusicalElement {

	private final long startTime;
	private final long duration;
	private final double position;

	public MusicalElementQuery(final long startTime, final long duration, final double position) {
		this.startTime = startTime;
		this.duration = duration;
		this.position = position;
	}

	@Override
	public long getStartTime() {
		return startTime;
	}

	@Override
	public long getDuration() {
		return duration;
	}

	@Override
	public double getWidth() {
		return 0;
	}

	@Override
	public double getPosition() {
		return position;
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void setPosition(final double position) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public int getAccidentalOffset() {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void setAccidentalOffset(final int offset) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public StaffEditor getStaff() {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public boolean isTimeless() {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void setStaff(final StaffEditor staff) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public boolean isVisible() {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public boolean playAt(final long time) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void stopPlaying() {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public void setStartTime(final long startTime) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

	@Override
	public boolean isSelected() {
		return false;
	}

	@Override
	public void setSelected(final boolean selected) {
		throw new RuntimeException("NOT IMPLEMENTED");
	}

}

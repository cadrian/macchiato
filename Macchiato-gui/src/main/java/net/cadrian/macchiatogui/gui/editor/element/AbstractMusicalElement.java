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

import java.awt.Color;
import java.awt.Font;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public abstract class AbstractMusicalElement implements MusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(AbstractMusicalElement.class);

	private static final Font FONT_BOLD = new Font(Font.SERIF, Font.BOLD, 2);
	private static final Font FONT_ITALIC = new Font(Font.SERIF, Font.BOLD & Font.ITALIC, 2);

	private StaffEditor staff;

	private volatile long startTime;
	private volatile double position;
	private volatile double width;
	private final String color;
	private final Visibility visibility;
	private final boolean wide;
	private boolean selected;

	protected AbstractMusicalElement(final long startTime, final String color, final Visibility visibility,
			final boolean wide) {
		LOGGER.debug("{}: {}", getClass().getSimpleName(), startTime);
		this.startTime = startTime;
		this.color = color;
		this.wide = wide;
		this.visibility = visibility == null ? Visibility.DEFAULT : visibility;
	}

	@Override
	public StaffEditor getStaff() {
		return staff;
	}

	@Override
	public void setStaff(final StaffEditor staff) {
		this.staff = staff;
	}

	@Override
	public long getStartTime() {
		return startTime;
	}

	@Override
	public void setStartTime(final long startTime) {
		this.startTime = startTime;
	}

	@Override
	public double getPosition() {
		return position;
	}

	@Override
	public void setPosition(final double position) {
		this.position = position;
	}

	@Override
	public double getWidth() {
		return width;
	}

	public void setWidth(final double width) {
		this.width = width;
	}

	public boolean isWide() {
		return wide;
	}

	@Override
	public boolean isVisible() {
		switch (visibility) {
		case ALWAYS, DEFAULT:
			return true;
		case NEVER:
			return false;
		case MULTI_STAFF_PRINTS:
		case SINGLE_STAFF_PRINTS:
			// TODO
			return true;
		case TOP_STAFF:
			return staff.getIndex() == 0;
		default:
			return true;
		}
	}

	public boolean isSelected() {
		return selected;
	}

	public void setSelected(final boolean selected) {
		this.selected = selected;
	}

	public Color getColor() {
		return isVisible() ? visibleColor() : invisibleColor();
	}

	protected Color visibleColor() {
		return color == null ? null : ThemeColor.highlight(color).getColor();
	}

	protected Color invisibleColor() {
		return staff.isFocused() ? ThemeColor.ACTIVE_HIDDEN_NOTATION.getColor()
				: ThemeColor.INACTIVE_HIDDEN_NOTATION.getColor();
	}

	public static final Font getBoldTextFont(final double zoom) {
		return FONT_BOLD.deriveFont((float) zoom);
	}

	public static final Font getItalicTextFont(final double zoom) {
		return FONT_ITALIC.deriveFont((float) zoom);
	}

	@Override
	public int getAccidentalOffset() {
		return 0;
	}

	@Override
	public void setAccidentalOffset(final int offset) {
		// ignored
	}

	@Override
	public String toString() {
		return "AbstractMusicalElement [staff=" + staff.getId() + ", startTime=" + startTime + ", position=" + position
				+ "]";
	}

}

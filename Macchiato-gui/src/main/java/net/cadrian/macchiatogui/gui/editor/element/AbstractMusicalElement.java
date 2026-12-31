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
import java.awt.FontMetrics;
import java.awt.Graphics2D;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.VisibilityResolver;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public abstract class AbstractMusicalElement implements MusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(AbstractMusicalElement.class);

	private static final Font FONT_BOLD = new Font(Font.SERIF, Font.BOLD, 2);
	private static final Font FONT_ITALIC = new Font(Font.SERIF, Font.ITALIC, 2);

	private StaffEditor staff;

	private volatile long startTime;
	private volatile double position;
	private volatile double width;
	private String color;
	private final Visibility visibility;
	private final boolean wide;

	protected AbstractMusicalElement(final long startTime, final ElementStyle style) {
		LOGGER.debug("{}: {}", getClass().getSimpleName(), startTime);
		this.startTime = startTime;
		this.color = style.color();
		this.wide = style.wide();
		this.visibility = style.visibility() == null ? Visibility.DEFAULT : style.visibility();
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

	/**
	 * Width reserved for a non-preserve-width mark in edit mode: the cursor width
	 * plus a 2px margin, so the anchor is a little wider than the cursor.
	 */
	protected double getAnchorWidth(final double zoom) {
		final int cursorHeight = Math.max(1, (int) Math.round(zoom / 4.0));
		final int cursorWidth = Math.max(2, (int) Math.round(cursorHeight / 3.0));
		return Math.max(2.0, (cursorWidth + 2.0) * anchorSize());
	}

	protected boolean usesExpressionAnchor() {
		return false;
	}

	private double anchorSize() {
		if (staff == null) {
			return 1.0;
		}
		final ApplicationOptions options = staff.getViewContext().getOptions();
		return usesExpressionAnchor() ? options.getExpressionAnchorSize() : options.getObjectAnchorSize();
	}

	private boolean customExpressionAnchor() {
		return usesExpressionAnchor() && staff != null
				&& staff.getViewContext().getOptions().isCustomExpressionAnchor();
	}

	/**
	 * Draws the small NWC-style ship anchor used in edit mode for marks that do
	 * not preserve their width. The glyph is centered within the element's
	 * reserved width, so the selection band covers the anchor and the mark is
	 * drawn to its right.
	 */
	protected void drawAnchor(final Graphics2D g2, final int posx, final int posy, final double zoom) {
		if (staff != null && staff.getViewContext().isPrintMode()) {
			return;
		}
		final double reservedWidth = getAnchorWidth(zoom);
		final Font anchorFont = new Font(Font.DIALOG, Font.PLAIN,
				(int) Math.max(8.0, zoom / 2.0 * anchorSize()));
		final FontMetrics metrics = g2.getFontMetrics(anchorFont);
		final String anchor = customExpressionAnchor() ? "\u2192" : "\u2693";
		final int glyphWidth = metrics.stringWidth(anchor);
		final int x = posx + (int) ((reservedWidth - glyphWidth) / 2.0);
		final int y = posy + metrics.getAscent() / 2;

		final Color previousColor = g2.getColor();
		g2.setFont(anchorFont);
		g2.setColor(invisibleColor());
		g2.drawString(anchor, x, y);
		g2.setColor(previousColor);
	}

	protected VisibilityResolver.Context visibilityContext(final boolean viewerMode) {
		if (staff == null) {
			return new VisibilityResolver.Context(viewerMode, 0, 1);
		}
		return new VisibilityResolver.Context(viewerMode, staff.getIndex(),
				staff.getViewContext().getStaffCount());
	}

	public boolean isPrintVisible(final boolean viewerMode) {
		return VisibilityResolver.isPrintVisible(visibility, visibilityContext(viewerMode));
	}

	@Override
	public boolean isVisible() {
		return isVisible(staff != null && staff.isViewerMode());
	}

	@Override
	public boolean isVisible(final boolean viewerMode) {
		return VisibilityResolver.isVisible(visibility, visibilityContext(viewerMode));
	}

	@Override
	public boolean isSelected() {
		return staff != null && staff.isSelected(this);
	}

	@Override
	public double[] getVerticalDrawExtent(final boolean viewerMode, final double zoom) {
		double center = 0;
		final VisibleElement model = getModelElement();
		if (model != null && model.getPositionCount() > 0 && staff != null) {
			center = -EditorUtils.getPosition(model.getPosition(0), staff.getMusicFont(), zoom);
		}
		final double pad = 4 * zoom;
		return new double[] { center - pad, center + pad };
	}

	public void updateColor(final String color) {
		this.color = color;
	}

	public Color getColor() {
		final boolean viewerMode = staff != null && staff.isViewerMode();
		return isPrintVisible(viewerMode) ? visibleColor() : invisibleColor();
	}

	protected Color visibleColor() {
		if (color != null) {
			final Color resolved = staff != null ? staff.getViewContext().resolveElementColor(color)
					: ThemeColor.highlight(color).getColor();
			if (resolved != null) {
				return resolved;
			}
		}
		if (staff != null) {
			return staff.getColor();
		}
		return Color.BLACK;
	}

	protected Color invisibleColor() {
		if (staff != null) {
			return staff.getViewContext().getHiddenNotationColor(staff.isFocused());
		}
		return ThemeColor.INACTIVE_HIDDEN_NOTATION.getColor();
	}

	public static final Font getBoldTextFont(final double zoom) {
		return FONT_BOLD.deriveFont((float) zoom);
	}

	public static final Font getItalicTextFont(final double zoom) {
		return FONT_ITALIC.deriveFont((float) zoom);
	}

	protected final Font getConfiguredTextFont(final String styleKey, final double scaleFactor, final double zoom) {
		final StaffEditor current = getStaff();
		if (current != null) {
			return current.getViewContext().getScoreFonts().getFont(styleKey, scaleFactor, zoom);
		}
		return FONT_ITALIC.deriveFont((float) (zoom * scaleFactor));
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

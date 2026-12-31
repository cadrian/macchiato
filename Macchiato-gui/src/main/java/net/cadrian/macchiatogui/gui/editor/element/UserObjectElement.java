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

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.UserObject;

/**
 * NWC custom User object backed by an Object Plugin Lua script. Plugin width is
 * computed on the building thread and cached; layout/getPreferredWidth never
 * invokes Lua.
 */
public class UserObjectElement extends AbstractTimelessMusicalElement {

	private static final String NOTEHEAD_GLYPH = "noteheadHalfFilled";

	private final ApplicationContext context;
	private final UserObject modelElement;
	private final MusicFont musicFont;
	private boolean pluginAvailable;
	private boolean widthComputed;
	private double widthUnits;

	public UserObjectElement(final long startTime, final ApplicationContext context, final UserObject userObject) {
		super(startTime, ElementStyle.of(userObject));
		this.context = context;
		modelElement = userObject;
		musicFont = context.getMusicFont();
	}

	@Override
	public void setStaff(final StaffEditor staff) {
		super.setStaff(staff);
		if (staff != null && !widthComputed) {
			final String target = staff.getViewContext().isPrintMode() ? "print"
					: staff.getViewContext().isViewerMode() ? "view" : "edit";
			final double computed = context.getPluginRuntime().computeWidth(modelElement, staff, target);
			if (!Double.isNaN(computed)) {
				pluginAvailable = true;
				widthUnits = computed;
			}
			widthComputed = true;
		}
	}

	private String label() {
		return "[" + modelElement.getObjectType() + "]";
	}

	private double noteheadWidth(final double zoom) {
		final String glyph = Character.toString(musicFont.getGlyph(NOTEHEAD_GLYPH).getCharacter());
		return Math.max(1, EditorUtils.getWidth(glyph, musicFont, zoom));
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode)) {
			return;
		}
		final StaffEditor staff = getStaff();
		if (pluginAvailable && staff != null
				&& context.getPluginRuntime().draw(modelElement, staff, this, g2, x, y, viewerMode, zoom, sdc)) {
			return;
		}
		if (viewerMode || (staff != null && staff.getViewContext().isPrintMode())) {
			return;
		}
		final boolean anchorMode = !isWide();
		final double baseX = anchorMode ? x + getAnchorWidth(zoom) : x;
		final Font font = getConfiguredTextFont("StaffItalic", 1.0, zoom);
		final double dy = EditorUtils.getPosition(modelElement.getPosition(), musicFont, zoom);
		final int posy = (int) (y + .5 - dy);
		g2.setColor(invisibleColor());
		g2.setFont(font);
		g2.drawString(label(), (float) (baseX + .5), posy);
		if (anchorMode) {
			drawAnchor(g2, (int) (x + .5), posy, zoom);
		}
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		if (pluginAvailable && widthComputed) {
			return widthUnits * noteheadWidth(zoom);
		}
		final StaffEditor staff = getStaff();
		if (viewerMode || (staff != null && staff.getViewContext().isPrintMode())) {
			return 0;
		}
		if (!isWide()) {
			return getAnchorWidth(zoom);
		}
		final Font font = getConfiguredTextFont("StaffItalic", 1.0, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		return font.getStringBounds(label(), frc).getWidth();
	}

	@Override
	public double[] getVerticalDrawExtent(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return new double[] { 0, 0 };
		}
		final StaffEditor staff = getStaff();
		final double center = staff == null ? 0
				: -EditorUtils.getPosition(modelElement.getPosition(), staff.getMusicFont(), zoom);
		final double pad = 8 * zoom;
		return new double[] { center - pad, center + pad };
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitUserObjectElement(this);
	}

	@Override
	public UserObject getModelElement() {
		return modelElement;
	}

	@Override
	public String toString() {
		return "UserObjectElement [objectType=" + modelElement.getObjectType() + ", pluginAvailable="
				+ pluginAvailable + ", " + super.toString() + "]";
	}

	@Override
	protected boolean usesExpressionAnchor() {
		return true;
	}

}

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

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.UserObject;

/**
 * Phase 1 placeholder for an NWC custom User object. It preserves selection
 * and layout presence in the editor; rendering/playback through the Lua plugin
 * runtime arrives in the Object Plugin phases.
 */
public class UserObjectElement extends AbstractTimelessMusicalElement {

	private final UserObject modelElement;
	private final MusicFont musicFont;

	public UserObjectElement(final long startTime, final MusicFont musicFont, final UserObject userObject) {
		super(startTime, ElementStyle.of(userObject));
		modelElement = userObject;
		this.musicFont = musicFont;
	}

	private String label() {
		return "[" + modelElement.getObjectType() + "]";
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode || !isVisible(viewerMode)) {
			return;
		}
		final StaffEditor staff = getStaff();
		if (staff != null && staff.getViewContext().isPrintMode()) {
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
		if (viewerMode || !isVisible(viewerMode)) {
			return 0;
		}
		final StaffEditor staff = getStaff();
		if (staff != null && staff.getViewContext().isPrintMode()) {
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
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitUserObjectElement(this);
	}

	@Override
	public UserObject getModelElement() {
		return modelElement;
	}

	@Override
	public String toString() {
		return "UserObjectElement [objectType=" + modelElement.getObjectType() + ", " + super.toString() + "]";
	}

	@Override
	protected boolean usesExpressionAnchor() {
		return true;
	}

}

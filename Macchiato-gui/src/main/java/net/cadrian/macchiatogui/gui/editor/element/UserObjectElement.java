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
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

import org.luaj.vm2.Varargs;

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
	private boolean pluginTimedOut;
	private boolean autoInsert;
	private boolean spanEndComputed;
	private long spanEndTick = -1;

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
			if (context.getPluginRuntime().lastEventTimedOut(modelElement.getObjectType())) {
				pluginTimedOut = true;
			} else if (!Double.isNaN(computed)) {
				pluginAvailable = true;
				widthUnits = computed;
			}
			widthComputed = true;
		}
	}

	/**
	 * End tick of a Span class object, computed once from the plugin span hook so
	 * layout never calls Lua. Returns -1 when no span end can be determined.
	 */
	public long getSpanEndTick() {
		if (spanEndComputed) {
			return spanEndTick;
		}
		spanEndComputed = true;
		final StaffEditor staff = getStaff();
		final Staff model = staff == null ? null : staff.getModelStaff();
		if (staff == null || model == null) {
			return -1;
		}
		final int modelIndex = model.indexOf(modelElement);
		if (modelIndex < 0) {
			return -1;
		}
		final Varargs span = context.getPluginRuntime().span(modelElement, model, modelIndex);
		if (span == null || span.arg1().isnil() || !span.arg1().isnumber()) {
			return -1;
		}
		final double size = span.arg1().todouble();
		final String type = span.arg(2).isnil() ? "notes" : span.arg(2).optjstring("notes");
		if (size <= 0) {
			return -1;
		}
		if ("ticks".equalsIgnoreCase(type)) {
			spanEndTick = getStartTime() + (long) size;
			return spanEndTick;
		}
		int selfIndex = -1;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) == this) {
				selfIndex = i;
				break;
			}
		}
		if (selfIndex < 0) {
			return -1;
		}
		int remaining = (int) Math.ceil(size - 1e-9);
		for (int i = selfIndex + 1; i < staff.getElementsCount(); i++) {
			final net.cadrian.macchiatogui.gui.editor.MusicalElement element = staff.getElement(i);
			final boolean counts = switch (type.toLowerCase(java.util.Locale.ENGLISH)) {
			case "bars" -> element instanceof BarElement;
			case "syllables" -> element instanceof final PositionedMusicalElement p && !p.getLyrics().isEmpty();
			case "items" -> element.getModelElement() != null;
			default -> isNoteOrRest(element);
			};
			if (counts) {
				remaining--;
				if (remaining <= 0) {
					spanEndTick = element.getStartTime();
					return spanEndTick;
				}
			}
		}
		return -1;
	}

	private static boolean isNoteOrRest(final net.cadrian.macchiatogui.gui.editor.MusicalElement element) {
		final VisibleElement model = element.getModelElement();
		if (model instanceof Rest || model instanceof RestChord) {
			return true;
		}
		if (model instanceof final SoundingElement sounding) {
			return !sounding.isGrace();
		}
		return false;
	}

	public boolean isAutoInsert() {
		return autoInsert;
	}

	/** Reserved plugin width in notehead units, computed during layout. */
	public double getReservedWidthUnits() {
		return pluginAvailable ? widthUnits : 0;
	}

	public void setAutoInsert(final boolean autoInsert) {
		this.autoInsert = autoInsert;
	}

	/**
	 * Create a print-time auto-inserted copy at another system start, reusing the
	 * cached plugin width from this element (no Lua call during layout).
	 */
	public UserObjectElement copyAt(final long newStartTime) {
		final UserObjectElement copy = new UserObjectElement(newStartTime, context, modelElement);
		copy.pluginAvailable = pluginAvailable;
		copy.widthComputed = widthComputed;
		copy.widthUnits = widthUnits;
		copy.pluginTimedOut = pluginTimedOut;
		copy.autoInsert = true;
		copy.spanEndComputed = spanEndComputed;
		copy.spanEndTick = spanEndTick;
		return copy;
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
		if (!pluginTimedOut && pluginAvailable && staff != null
				&& context.getPluginRuntime().draw(modelElement, staff, this, g2, x, y, viewerMode, zoom, sdc)) {
			if (context.getPluginRuntime().lastEventTimedOut(modelElement.getObjectType())) {
				pluginTimedOut = true;
				return;
			}
			if (showUserObjectAnchor(staff, viewerMode)) {
				final double reservedPx = getReservedWidthUnits() * noteheadWidth(zoom);
				final double anchorX;
				final double anchorY = y - EditorUtils.getPosition(modelElement.getPosition(), musicFont, zoom);
				if (reservedPx > 0) {
					anchorX = x + reservedPx;
					drawPluginWidthAnchorLine(g2, x, anchorX, anchorY, zoom);
				} else {
					anchorX = x + getAnchorWidth(zoom) / 2.0;
				}
				drawTearDropAnchor(g2, anchorX, anchorY, zoom);
			}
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
			if (showUserObjectAnchor(staff, viewerMode)) {
				drawTearDropAnchor(g2, x + getAnchorWidth(zoom) / 2.0, posy, zoom);
			} else {
				drawAnchor(g2, (int) (x + .5), posy, zoom);
			}
		}
	}

	private boolean showUserObjectAnchor(final StaffEditor staff, final boolean viewerMode) {
		return !viewerMode && staff != null && !staff.getViewContext().isPrintMode();
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		if (pluginAvailable && widthComputed) {
			final double pluginWidth = widthUnits * noteheadWidth(zoom);
			if (pluginWidth <= 0 && !viewerMode && getStaff() != null
					&& showUserObjectAnchor(getStaff(), viewerMode)) {
				return getAnchorWidth(zoom);
			}
			return pluginWidth;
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
		// Keep the extent local to the plugin anchor. A font-em-sized pad would
		// make the generic top padding track Pos and cancel vertical movement.
		final double pad = 2 * zoom;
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

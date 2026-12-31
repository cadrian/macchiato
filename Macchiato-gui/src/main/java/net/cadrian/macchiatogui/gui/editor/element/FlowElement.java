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
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.TextJustify;

public class FlowElement extends AbstractTimelessMusicalElement {

	private record Part(String text, boolean glyph) {
	}

	private final Flow modelElement;
	private final MusicFont musicFont;
	private final List<Part> parts;

	public FlowElement(final long startTime, final MusicFont musicFont, final Flow flow) {
		super(startTime, ElementStyle.of(flow));
		modelElement = flow;
		this.musicFont = musicFont;
		parts = partsFor(flow.getStyle());
	}

	private static List<Part> partsFor(final FlowStyle style) {
		final List<Part> result = new ArrayList<>();
		switch (style) {
		case CODA -> {
			result.add(new Part("coda", true));
			result.add(new Part("Coda", false));
		}
		case SEGNO -> result.add(new Part("segno", true));
		case FINE -> result.add(new Part("Fine", false));
		case TO_CODA -> {
			result.add(new Part("To Coda ", false));
			result.add(new Part("coda", true));
		}
		case DA_CAPO -> result.add(new Part("D.C.", false));
		case DC_AL_CODA -> result.add(new Part("D.C. al Coda", false));
		case DC_AL_FINE -> result.add(new Part("D.C. al Fine", false));
		case DAL_SEGNO -> {
			result.add(new Part("D.S. ", false));
			result.add(new Part("segno", true));
		}
		case DS_AL_CODA -> {
			result.add(new Part("D.S. ", false));
			result.add(new Part("segno", true));
			result.add(new Part(" al Coda", false));
		}
		case DS_AL_FINE -> {
			result.add(new Part("D.S. ", false));
			result.add(new Part("segno", true));
			result.add(new Part(" al Fine", false));
		}
		default -> throw new IllegalStateException("unexpected flow style");
		}
		return List.copyOf(result);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode)) {
			return;
		}
		final StaffEditor staff = getStaff();
		final double centerY = staff != null ? staff.getStaffPositionY(modelElement.getPosition())
				: y - EditorUtils.getPosition(modelElement.getPosition(), musicFont, zoom);
		final Font textFont = getConfiguredTextFont("StaffItalic", 1.0, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		final double totalWidth = getPreferredWidth(viewerMode, zoom);
		double drawX = x;
		if (modelElement.getJustify() == TextJustify.RIGHT) {
			drawX = x - totalWidth;
		} else if (modelElement.getJustify() == TextJustify.CENTER) {
			drawX = x - totalWidth / 2.0;
		}
		final double textBaseline = centerY + (textFont.getLineMetrics("M", frc).getAscent()
				- textFont.getLineMetrics("M", frc).getDescent()) / 2.0;
		g2.setColor(getColor());
		if (modelElement.getStyle() == FlowStyle.CODA) {
			final String codaGlyph = Character.toString(musicFont.getGlyph("coda").getCharacter());
			final String codaText = "Coda";
			final double textWidth = textFont.getStringBounds(codaText, frc).getWidth();
			final double glyphWidth = EditorUtils.getWidth(codaGlyph, musicFont, zoom);
			final double codaWidth = Math.max(textWidth, glyphWidth);
			final double codaX = modelElement.getJustify() == TextJustify.RIGHT ? x - codaWidth
					: modelElement.getJustify() == TextJustify.CENTER ? x - codaWidth / 2.0 : x;
			g2.setFont(musicFont.getFont(zoom));
			g2.drawString(codaGlyph, (float) codaX, (float) (centerY - zoom * 0.55));
			g2.setFont(textFont);
			g2.drawString(codaText, (float) codaX, (float) textBaseline);
			return;
		}
		for (final Part part : parts) {
			if (part.glyph()) {
				final String glyph = Character.toString(musicFont.getGlyph(part.text()).getCharacter());
				g2.setFont(musicFont.getFont(zoom));
				g2.drawString(glyph, (float) drawX, (float) textBaseline);
				drawX += EditorUtils.getWidth(glyph, musicFont, zoom);
			} else {
				g2.setFont(textFont);
				g2.drawString(part.text(), (float) drawX, (float) textBaseline);
				drawX += textFont.getStringBounds(part.text(), frc).getWidth();
			}
		}
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		final Font textFont = getConfiguredTextFont("StaffItalic", 1.0, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		if (modelElement.getStyle() == FlowStyle.CODA) {
			final double textWidth = textFont.getStringBounds("Coda", frc).getWidth();
			final double glyphWidth = EditorUtils
					.getWidth(Character.toString(musicFont.getGlyph("coda").getCharacter()), musicFont, zoom);
			return Math.max(textWidth, glyphWidth);
		}
		double width = 0;
		for (final Part part : parts) {
			if (part.glyph()) {
				width += EditorUtils.getWidth(Character.toString(musicFont.getGlyph(part.text()).getCharacter()),
						musicFont, zoom);
			} else {
				width += textFont.getStringBounds(part.text(), frc).getWidth();
			}
		}
		return width;
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitFlowElement(this);
	}

	@Override
	public Flow getModelElement() {
		return modelElement;
	}

	@Override
	public String toString() {
		return "FlowElement [style=" + modelElement.getStyle() + ", pos=" + modelElement.getPosition() + "]";
	}

}

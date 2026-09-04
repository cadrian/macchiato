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
package net.cadrian.macchiatogui.gui.editor;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.AbstractMusicalElement;
import net.cadrian.macchiatogui.gui.main.ThemeColor;

public class ScoreEditorStavesHeader extends ScoreEditorAbstractHeader {

	private static final long serialVersionUID = 2255088320514036427L;

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreEditorStavesHeader.class);

	private final static class Label {
		final StaffEditor staff;
		String label;

		Label(final StaffEditor staff, final String label) {
			this.staff = staff;
			this.label = label;
		}
	}

	private final List<Label> labels = new ArrayList<>();
	private double zoom;

	ScoreEditorStavesHeader(final ApplicationContext context, final ScoreEditor scoreEditor) {
		super(context, scoreEditor);
	}

	public void clearLabel(final int index) {
		while (labels.size() <= index) {
			labels.add(null);
		}
		labels.set(index, null);
	}

	public double setLabel(final int index, final StaffEditor staff, final int y, final double zoom) {		this.zoom = zoom;
		while (labels.size() <= index) {
			labels.add(null);
		}

		final String label = staff.getLabel();
		final String labelAbbr = staff.getLabelAbbr();
		if (label == null && labelAbbr == null) {
			return 0.0;
		}

		final Font textFont = getTextFont(zoom);
		final double maxWidth = zoom * 4;

		final FontRenderContext frc = new FontRenderContext(null, true, true); // transform, AA, fractional
		final Rectangle2D bounds = label == null ? null : textFont.getStringBounds(label, frc);
		final Rectangle2D boundsAbbr = labelAbbr == null ? null : textFont.getStringBounds(labelAbbr, frc);

		if (label != null) {
			final double width = bounds.getWidth();
			if (width < maxWidth) {
				labels.set(index, new Label(staff, label));
				return width;
			}
			if (labelAbbr == null) {
				return maxWidth;
			}
		}

		final double widthAbbr = boundsAbbr.getWidth();
		if (widthAbbr < maxWidth) {
			labels.set(index, new Label(staff, labelAbbr));
			return widthAbbr;
		}

		return maxWidth;
	}

	public Font getTextFont(final double zoom) {
		return AbstractMusicalElement.getBoldTextFont(zoom / 2.0);
	}

	@Override
	void drawBackground(final Graphics g, final int width, final int height) {
		final Graphics2D g2 = (Graphics2D) g.create();

		// Fill (and outline) at least the content width, but extend further to
		// cover the whole component width when it's wider (e.g. a wide window
		// with a short score) — matches NWC, which doesn't bound the staff's
		// row to its actual content on the right.
		final int fillHeight = Math.max(height, scoreEditor.getHeight());

		g2.setColor(ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor());
		g2.fillRect(0, 0, width, fillHeight);

		g2.dispose();
	}

	@Override
	void drawContent(final Graphics g, final int width, final int height) {
		final Graphics2D g2 = (Graphics2D) g.create();
		final Font textFont = getTextFont(zoom);

		g2.setFont(textFont);
		final FontRenderContext frc = g2.getFontRenderContext();
		for (final Label label : labels) {
			if (label != null) {
				String text = label.label;
				Rectangle2D bounds = textFont.getStringBounds(text, frc);
				if (bounds.getWidth() <= width) {
					drawLabel(g2, label, textFont, frc);
				} else {
					int i = label.label.length() - 1;
					do {
						text = label.label.substring(0, i) + "…";
						bounds = textFont.getStringBounds(text, frc);
						if (bounds.getWidth() <= width) {
							label.label = text;
							drawLabel(g2, label, textFont, frc);
							i = 0;
						}
						i--;
					} while (i > 0);
				}
			}
		}

		g2.dispose();
	}

	public void drawLabel(final Graphics2D g2, final Label label, final Font textFont, final FontRenderContext frc) {
		g2.setColor(label.staff.getColor());
		final LineMetrics metrics = textFont.getLineMetrics(label.label, frc);
		// center the glyphs on the label Y (the text block spans
		// [baseline - ascent, baseline + descent])
		g2.drawString(label.label, 0, (int) (label.staff.getLabelY()
				+ (metrics.getAscent() - metrics.getDescent()) / 2.0 + .5));
	}

}

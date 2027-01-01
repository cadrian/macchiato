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

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.FontStyle;

public class ScoreEditorBarsHeader extends ScoreEditorAbstractHeader {

	private static final long serialVersionUID = 4414357164913940682L;

	List<Double> barPositions = new ArrayList<>();
	List<Integer> barNumbers = new ArrayList<>();

	private final MusicFont musicFont;
	private final String glyphs;

	ScoreEditorBarsHeader(final ApplicationContext context, final ScoreEditor scoreEditor) {
		super(context, scoreEditor);

		final StringBuilder glyphs = new StringBuilder();

		musicFont = context.getMusicFont();
		final Glyph barGlyph = musicFont.getGlyph("barlineSingle");
		glyphs.append(barGlyph.getCharacter());
		this.glyphs = glyphs.toString();
	}

	void updateForStaff(final StaffEditor staff) {
		final List<Double> positions = new ArrayList<>();
		final List<Bar> models = new ArrayList<>();
		positions.add(0.0);
		models.add(null);
		double lastPosition = 0.0;
		if (staff != null) {
			for (final BarElement bar : staff.getBars()) {
				final double position = bar.getPosition();
				if (position > lastPosition) {
					positions.add(position);
					models.add(bar.getModelElement());
					lastPosition = position;
				}
			}
		}
		final List<Integer> numbers = new ArrayList<>(positions.size());
		for (int i = 0; i < positions.size(); i++) {
			numbers.add(MeasureCounter.NUMBER_NONE);
		}
		final MeasureCounter counter = new MeasureCounter(scoreEditor.getPageSetup().getStartingBar());
		for (int barnum = 1; barnum < positions.size() - 1; barnum++) {
			final Bar endingBar = barnum + 1 < models.size() ? models.get(barnum + 1) : null;
			final boolean excluded = endingBar != null && endingBar.isExcludeFromBarCount();
			numbers.set(barnum, counter.allocate(excluded));
		}
		barPositions = positions;
		barNumbers = numbers;
		repaint();
	}

	@Override
	void drawBackground(final Graphics g, final int width, final int height) {
		final Graphics2D g2 = (Graphics2D) g.create();

		// Fill (and outline) at least the content width, but extend further to
		// cover the whole component width when it's wider (e.g. a wide window
		// with a short score) — matches NWC, which doesn't bound the staff's
		// row to its actual content on the right.
		final int fillWidth = Math.max(width, scoreEditor.getWidth());

		g2.setColor(ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor());
		EditorUtils.fillBackground(g2, 0, 0, fillWidth, height);

		g2.dispose();
	}

	@Override
	void drawContent(final Graphics g, final int width, final int height) {
		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		g2.setColor(ThemeColor.INACTIVE_STAFF.getColor());

		final double zoom = scoreEditor.getZoom();
		final float strokeWidth = (float) (zoom / 33.0);
		final Stroke stroke = new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f);
		g2.setStroke(stroke);

		final double clipRight = clip == null ? Double.MAX_VALUE : clip.x + clip.width;
		final int size = barPositions.size();

		// Draw bars
		g2.setFont(musicFont.getFont(zoom));
		for (int barnum = 0; barnum < size; barnum++) {
			final double position = barPositions.get(barnum);
			if (position > 0) {
				if (position > clipRight) {
					break;
				}
				g2.drawString(glyphs, (int) (position + 0.5), height);
			}
		}

		// Draw bar numbers: the editor header always shows measure numbers;
		// PageSetup.BarNumbers controls print output and optional circle/box style.
		final BarNumbers barNumberStyle = scoreEditor.getPageSetup().getBarNumbers();
		final Font barnumFont = scoreEditor.getScoreFonts().getFont(FontStyle.STAFF_BOLD, 1.0, zoom);
		g2.setFont(barnumFont);
		final FontRenderContext frc = g2.getFontRenderContext();
		for (int barnum = 1; barnum < size - 1; barnum++) {
			final double position = barPositions.get(barnum);
			if (position > 0) {
				if (position > clipRight) {
					break;
				}
				final double nextPosition = barPositions.get(barnum + 1);
				if (clip != null && (nextPosition < clip.x || position > clipRight)) {
					continue;
				}
				final int number = barnum < barNumbers.size() ? barNumbers.get(barnum) : MeasureCounter.NUMBER_NONE;
				if (number == MeasureCounter.NUMBER_NONE) {
					continue;
				}
				final String text = Integer.toString(number);
				final TextLayout layout = new TextLayout(text, barnumFont, frc);
				final Rectangle2D bounds = layout.getBounds();
				final double textWidth = bounds.getWidth();
				final double textHeight = layout.getAscent() + layout.getDescent();
				try {
					final int x = (int) ((position + nextPosition - textWidth) / 2.0 + 0.5);
					final int y = (int) (height - textHeight / 2 + 0.5);
					g2.drawString(text, x, y);
					if (barNumberStyle == BarNumbers.CIRCLED) {
						g2.drawOval(x - 2, y - (int) textHeight - 1, (int) textWidth + 4, (int) textHeight + 2);
					} else if (barNumberStyle == BarNumbers.BOXED) {
						g2.drawRect(x - 2, y - (int) textHeight - 1, (int) textWidth + 4, (int) textHeight + 2);
					}
				} catch (final NullPointerException e) {
					// current font cannot layout this number; skip
				}
			}
		}

		g2.dispose();
	}

	int getBarCount() {
		return barPositions != null ? barPositions.size() : 0;
	}

	double getBarPosition(final int index) {
		if (barPositions == null || index < 0 || index >= barPositions.size()) {
			return 0.0;
		}
		return barPositions.get(index);
	}

	List<Integer> getBarNumbers() {
		return barNumbers == null ? List.of() : List.copyOf(barNumbers);
	}

}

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
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JComponent;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.gui.main.ThemeColor;

public class ScoreEditorBarsHeader extends JComponent {

	private static final long serialVersionUID = 4414357164913940682L;

	private final ScoreEditor scoreEditor;
	List<Double> barPositions;

	private int x;
	private int y;
	private int width;
	private int height;

	private final MusicFont musicFont;
	private final String glyphs;

	ScoreEditorBarsHeader(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.scoreEditor = scoreEditor;

		final StringBuilder glyphs = new StringBuilder();

		musicFont = context.getMusicFont();
		final Glyph barGlyph = musicFont.getGlyph("barlineSingle");
		glyphs.append(barGlyph.getCharacter());
		this.glyphs = glyphs.toString();
	}

	public void setTimeSlices(final List<TimeSlice> timeSlices) {
		final AtomicInteger bar = new AtomicInteger();
		barPositions = new ArrayList<>();
		final double[] lastPosition = { 0.0 };
		final MusicalEventVisitor v = new MusicalEventVisitor() {

			@Override
			public void visitTimeSignatureElement(final TimeSignatureElement timeSignatureElement) {
			}

			@Override
			public void visitTempoElement(final TempoElement tempoElement) {
			}

			@Override
			public void visitDynamicElement(final DynamicElement dynamicElement) {
			}

			@Override
			public void visitPositionedMusicalElement(final PositionedMusicalElement positionedMusicalElement) {
			}

			@Override
			public void visitMultiBarRestStartElement(final MultiBarRestStartElement multiBarRestElement) {
			}

			@Override
			public void visitMultiBarRestEndElement(final MultiBarRestEndElement multiBarRestEndElement) {
			}

			@Override
			public void visitKeySignatureElement(final KeySignatureElement keySignatureElement) {
			}

			@Override
			public void visitClefElement(final ClefElement clefElement) {
			}

			@Override
			public void visitSustainPedalElement(final SustainPedalElement sustainPedalElement) {
			}

			@Override
			public void visitBarElement(final BarElement barElement) {
				final double position = barElement.getPosition();
				if (position > lastPosition[0]) {
					final int barPosition = bar.incrementAndGet();
					while (barPositions.size() <= barPosition) {
						barPositions.add(0.0);
					}
					barPositions.set(barPosition, position);
					lastPosition[0] = position;
				}
			}
		};

		for (final TimeSlice timeSlice : timeSlices) {
			final int n = timeSlice.getEventsCount();
			for (int i = 0; i < n; i++) {
				final MusicalEvent event = timeSlice.getEvent(i);
				if (event.getStaff().isFocused()) {
					for (final MusicalEvent e : event.getElementsToDraw()) {
						e.accept(v);
					}
				}
			}
		}
	}

	@Override
	protected void paintComponent(final Graphics g) {
		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

		g2.setColor(getBackground());
		if (clip != null) {
			g2.fillRect(clip.x, clip.y, clip.width, clip.height);
		} else {
			g2.fillRect(0, 0, getWidth(), getHeight());
		}

		// Y-cull: skip header if its band misses clip
		final double hY = getY();
		final int hH = getHeight();
		if (clip == null || hY < clip.y + clip.height && hY + hH > clip.y) {
			drawBackground(g2);
			drawContent(g2);
		}
	}

	void drawBackground(final Graphics g) {
		final Graphics2D g2 = (Graphics2D) g.create();

		// Fill (and outline) at least the content width, but extend further to
		// cover the whole component width when it's wider (e.g. a wide window
		// with a short score) — matches NWC, which doesn't bound the staff's
		// row to its actual content on the right.
		final int fillWidth = Math.max(width, scoreEditor.getWidth() - (int) (x + .5));

		g2.setColor(ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor());
		g2.fillRect((int) (x + .5), (int) (y + .5), fillWidth, height);

		g2.dispose();
	}

	void drawContent(final Graphics g) {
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
			if (position > 0 && position >= x) {
				if (position > clipRight) {
					break;
				}
				g2.drawString(glyphs, (int) (position + 0.5), height);
			}
		}

		// Draw bar numbers
		final Font barnumFont = UIManager.getFont("Label.font").deriveFont(Font.BOLD);
		g2.setFont(barnumFont);
		final FontRenderContext frc = g2.getFontRenderContext();
		for (int barnum = 0; barnum < size; barnum++) {
			final double position = barPositions.get(barnum);
			if (position > 0 && position >= x) {
				if (position > clipRight) {
					break;
				}
				if (barnum < size - 1) {
					final double nextPosition = barPositions.get(barnum + 1);
					// Only draw number if the interval [position, nextPosition] intersects clip
					if (clip != null && (nextPosition < clip.x || position > clipRight)) {
						continue;
					}
					final String text = Integer.toString(barnum);

					final TextLayout layout = new TextLayout(text, barnumFont, frc);

					// Get visual bounds (more accurate than stringWidth for specific glyphs)
					final Rectangle2D bounds = layout.getBounds();

					final double width = bounds.getWidth();
					final double height = layout.getAscent() + layout.getDescent();

					g2.drawString(text, (int) ((position + nextPosition - width) / 2.0 + 0.5),
							(int) (this.height - height / 2 + 0.5));
				}
			}
		}

		g2.dispose();
	}

	public void setX(final int x) {
		this.x = x;
		super.setBounds(x, y, width, height);
	}

	public void setY(final int y) {
		this.y = y;
		super.setBounds(x, y, width, height);
	}

	public void setWidth(final int width) {
		this.width = width;
		super.setBounds(x, y, width, height);
	}

	public void setHeight(final int height) {
		this.height = height;
		super.setBounds(x, y, width, height);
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

}

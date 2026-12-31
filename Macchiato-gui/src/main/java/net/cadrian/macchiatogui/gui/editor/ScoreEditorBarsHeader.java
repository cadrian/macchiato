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
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.FlowElement;
import net.cadrian.macchiatogui.gui.editor.element.RestChordElement;
import net.cadrian.macchiatogui.gui.editor.element.MarkerElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.gui.editor.element.InstrumentChangeElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.TextElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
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

	public void setTimeSlices(final List<TimeSlice> timeSlices) {
		final AtomicInteger bar = new AtomicInteger();
		barPositions = new ArrayList<>();
		final List<Bar> barModels = new ArrayList<>();
		final double[] lastPosition = { 0.0 };
		final MusicalEventVisitor v = new MusicalEventVisitor() {

			@Override
			public void visitTimeSignatureElement(final TimeSignatureElement timeSignatureElement) {
			}

			@Override
			public void visitUserObjectElement(final UserObjectElement userObjectElement) {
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
			public void visitDynamicVarianceElement(final DynamicVarianceElement dynamicVarianceElement) {
			}

			@Override
			public void visitEndingElement(final EndingElement endingElement) {
			}

			@Override
			public void visitTextElement(final TextElement textElement) {
			}

			@Override
			public void visitTempoVarianceElement(final TempoVarianceElement tempoVarianceElement) {
			}

			@Override
			public void visitInstrumentChangeElement(final InstrumentChangeElement instrumentChangeElement) {
			}

			@Override
			public void visitMpcElement(final MpcElement mpcElement) {
			}

			@Override
			public void visitBoundaryElement(final BoundaryElement boundaryElement) {
			}

			@Override
			public void visitMarkerElement(final MarkerElement markerElement) {
			}

			@Override
			public void visitFlowElement(final FlowElement flowElement) {
			}

			@Override
			public void visitRestChordElement(final RestChordElement restChordElement) {
			}

			@Override
			public void visitBarElement(final BarElement barElement) {
				final double position = barElement.getPosition();
				if (position > lastPosition[0]) {
					final int barPosition = bar.incrementAndGet();
					while (barPositions.size() <= barPosition) {
						barPositions.add(0.0);
						barModels.add(null);
					}
					barPositions.set(barPosition, position);
					barModels.set(barPosition, barElement.getModelElement());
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
		barNumbers = new ArrayList<>(barPositions.size());
		for (int i = 0; i < barPositions.size(); i++) {
			barNumbers.add(MeasureCounter.NUMBER_NONE);
		}
		final MeasureCounter counter = new MeasureCounter(scoreEditor.getPageSetup().getStartingBar());
		for (int barnum = 1; barnum < barPositions.size() - 1; barnum++) {
			final Bar endingBar = barnum + 1 < barModels.size() ? barModels.get(barnum + 1) : null;
			final boolean excluded = endingBar != null && endingBar.isExcludeFromBarCount();
			barNumbers.set(barnum, counter.allocate(excluded));
		}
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

		// Draw bar numbers
		final BarNumbers barNumberStyle = scoreEditor.getPageSetup().getBarNumbers();
		if (barNumberStyle == BarNumbers.NONE) {
			g2.dispose();
			return;
		}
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

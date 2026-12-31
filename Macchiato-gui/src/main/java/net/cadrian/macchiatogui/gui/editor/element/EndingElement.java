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
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.FontStyle;

public class EndingElement extends AbstractTimelessMusicalElement {

	private static final String DEFAULT_DC_LABEL = "D.";

	private final MusicFont musicFont;
	private final String label;
	private final boolean defaultDc;
	private final boolean closedBracket;
	private final int bracketHeight;
	private final int verticalOffset;
	private final Ending modelEnding;
	private BarElement nextBar;

	public EndingElement(final long startTime, final MusicFont musicFont, final Ending ending) {
		super(startTime, ElementStyle.of(ending));

		this.musicFont = musicFont;
		defaultDc = ending.getEndings().contains("D");
		closedBracket = ending.isClosedBracket();
		bracketHeight = ending.getBracketHeight();
		verticalOffset = ending.getVerticalOffset();
		modelEnding = ending;

		final String text = ending.getText();
		if (text != null && !text.isBlank()) {
			label = text;
		} else if (ending.isNwcCompat()) {
			label = nwcLabel(ending.getEndings());
		} else {
			label = numericLabel(ending.getEndings());
		}
	}

	private static String nwcLabel(final List<String> endings) {
		final StringBuilder result = new StringBuilder();
		for (final String ending : endings) {
			if (!"D".equals(ending)) {
				result.append(ending).append('.');
			}
		}
		return result.toString();
	}

	private static String numericLabel(final List<String> endings) {
		final List<Integer> numbers = new ArrayList<>();
		for (final String ending : endings) {
			if (!"D".equals(ending)) {
				numbers.add(Integer.valueOf(ending));
			}
		}
		if (numbers.isEmpty()) {
			return "";
		}
		numbers.sort(null);

		boolean consecutive = true;
		for (int i = 1; i < numbers.size(); i++) {
			if (numbers.get(i) != numbers.get(i - 1) + 1) {
				consecutive = false;
				break;
			}
		}

		if (numbers.size() == 1) {
			return numbers.get(0) + ".";
		}
		if (consecutive) {
			return numbers.get(0) + "–" + numbers.get(numbers.size() - 1) + ".";
		}

		final StringBuilder result = new StringBuilder();
		for (int i = 0; i < numbers.size(); i++) {
			if (i > 0) {
				result.append(", ");
			}
			result.append(numbers.get(i)).append('.');
		}
		return result.toString();
	}

	public void setNextBar(final BarElement nextBar) {
		this.nextBar = nextBar;
	}

	public Ending getModelEnding() {
		return modelEnding;
	}

	@Override
	public Ending getModelElement() {
		return modelEnding;
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitEndingElement(this);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode)) {
			return;
		}

		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double staffTop = getStaff().getY();
		final double bracketY = staffTop - EditorUtils.getPosition(verticalOffset, musicFont, zoom);
		final double endX = nextBar == null ? x + 2 * pps : x + nextBar.getPosition() - getPosition();
		final double dropY = bracketY + EditorUtils.getPosition(bracketHeight, musicFont, zoom);

		final Font labelFont = getConfiguredTextFont(FontStyle.STAFF_BOLD.getKey(), 1.0, zoom);
		g2.setFont(labelFont);
		final FontMetrics fm = g2.getFontMetrics(labelFont);
		final int labelBaseline = (int) (bracketY + fm.getAscent() + 0.25 * pps + .5);

		double labelX = x + 0.5 * pps;
		if (!label.isBlank()) {
			g2.setColor(getColor());
			g2.drawString(label, (int) (labelX + .5), labelBaseline);
			labelX += fm.stringWidth(label) + 0.25 * pps;
		}
		if (defaultDc && !viewerMode) {
			g2.setColor(invisibleColor());
			g2.drawString(DEFAULT_DC_LABEL, (int) (labelX + .5), labelBaseline);
		}

		g2.setColor(getColor());
		g2.drawLine((int) (x + .5), (int) (bracketY + .5), (int) (endX + .5), (int) (bracketY + .5));
		g2.drawLine((int) (x + .5), (int) (bracketY + .5), (int) (x + .5), (int) (dropY + .5));
		if (closedBracket) {
			g2.drawLine((int) (endX + .5), (int) (bracketY + .5), (int) (endX + .5), (int) (dropY + .5));
		}
	}

	@Override
	public double[] getVerticalDrawExtent(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return new double[] { 0, 0 };
		}
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double bracketOffset = -EditorUtils.getPosition(verticalOffset, musicFont, zoom);
		final double drop = EditorUtils.getPosition(bracketHeight, musicFont, zoom);
		final double top = bracketOffset - 1.5 * pps;
		final double bottom = bracketOffset + drop + 1.5 * pps;
		return new double[] { Math.min(top, bottom), Math.max(top, bottom) };
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		return 0;
	}

	@Override
	public double getSelectionMaxX(final boolean viewerMode, final double zoom) {
		final Font labelFont = getConfiguredTextFont(FontStyle.STAFF_BOLD.getKey(), 1.0, zoom);
		final AffineTransform affineTransform = new AffineTransform();
		final FontRenderContext frc = new FontRenderContext(affineTransform, true, true);
		double width = labelFont.getStringBounds(label, frc).getWidth();
		if (defaultDc) {
			width += labelFont.getStringBounds(DEFAULT_DC_LABEL, frc).getWidth() + 0.25 * pps(zoom);
		}
		return getPosition() + 0.5 * pps(zoom) + width;
	}

	private double pps(final double zoom) {
		return EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
	}

	@Override
	public double getDrawMaxX(final boolean viewerMode, final double zoom) {
		if (nextBar != null) {
			return nextBar.getPosition();
		}
		return getPosition() + 2 * EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
	}

	@Override
	public String toString() {
		return "EndingElement [label=" + label + ", defaultDc=" + defaultDc + ", nextBar=" + nextBar + ", "
				+ super.toString() + "]";
	}

}
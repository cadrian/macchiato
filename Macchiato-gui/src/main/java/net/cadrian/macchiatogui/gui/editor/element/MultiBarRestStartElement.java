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
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class MultiBarRestStartElement extends AbstractTimedMusicalElement {

	private final MultiRestBar multiRestBar;
	private final ApplicationContext context;
	private final MusicFont musicFont;
	private final String leftGlyphs;
	private final String middleGlyphs;
	private final String countGlyphs;
	private final boolean showBars;
	private final boolean showRests;
	private final MultiBarRestEndElement endElement;
	private final List<MusicalElement> viewerBars = new ArrayList<>();

	public MultiBarRestStartElement(final long startTime, final ApplicationContext context,
			final TimeSignature timeSignature, final MultiRestBar multiRestBar, final Visibility visibility) {
		super(startTime, new ElementStyle(multiRestBar.getColor(), visibility, multiRestBar.isWide()));
		this.multiRestBar = multiRestBar;
		this.context = context;
		showBars = multiRestBar.isShowBars();
		showRests = multiRestBar.isShowRests();

		final int count = multiRestBar.getBarCount();
		musicFont = context.getMusicFont();

		final long barDuration;
		switch (timeSignature.getSig()) {
		case COMMON_TIME:
			barDuration = 4 * NoteDuration.Tick.QUARTER;
			break;
		case ALLA_BREVE:
			barDuration = 2 * NoteDuration.Tick.HALF;
			break;
		case STANDARD:
			final long dur;
			dur = switch (timeSignature.getBeatValue()) {
			case WHOLE -> NoteDuration.Tick.WHOLE;
			case HALF -> NoteDuration.Tick.HALF;
			case QUARTER -> NoteDuration.Tick.QUARTER;
			case EIGHTH -> NoteDuration.Tick.EIGHTH;
			case SIXTEENTH -> NoteDuration.Tick.SIXTEENTH;
			case THIRTY_SECOND -> NoteDuration.Tick.THIRTY_SECOND;
			case SIXTY_FOURTH -> NoteDuration.Tick.SIXTY_FOURTH;
			default -> throw new IllegalStateException("unexpected beat value");
			};
			barDuration = timeSignature.getBeats() * dur;
			break;
		default:
			throw new IllegalStateException("unexpected time signature");
		}
		final long duration = barDuration * multiRestBar.getBarCount();

		long barStartTime = startTime;
		final Bar bar = new Bar();
		bar.setVisibility(showBars ? visibility : Visibility.NEVER);
		final RestItem restItem = new RestItem(musicFont, 0, new Duration(), StemDirection.AUTO);
		for (int i = 0; i < count; i++) {
			if (i > 0) {
				viewerBars.add(new BarElement(barStartTime, musicFont, bar));
			}
			final PositionedMusicalElement newRest = new PositionedMusicalElement(barStartTime, musicFont,
					new ElementStyle(multiRestBar.getColor(), showRests ? visibility : Visibility.NEVER,
							multiRestBar.isWide()),
					PositionedMusicalElement.LayoutSpec.DEFAULT);
			newRest.addItem(restItem);
			viewerBars.add(newRest);
			barStartTime += barDuration;
		}

		final long endTime = startTime + duration;
		endElement = new MultiBarRestEndElement(endTime, musicFont, visibility, this);
		setDuration(duration);

		// TODO "restHBar" if count==1 ? (don't think so)

		final StringBuilder countGlyphs = new StringBuilder();
		for (final char c : Integer.toString(count).toCharArray()) {
			countGlyphs.append(musicFont.getGlyph("timeSig" + c).getCharacter());
		}
		this.countGlyphs = countGlyphs.toString();

		leftGlyphs = Character.toString(musicFont.getGlyph("restHBarLeft").getCharacter());
		middleGlyphs = Character.toString(musicFont.getGlyph("restHBarMiddle").getCharacter());
	}

	@Override
	public void setStaff(final StaffEditor staff) {
		super.setStaff(staff);
		for (final MusicalElement event : viewerBars) {
			event.setStaff(staff);
		}
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitMultiBarRestStartElement(this);
	}

	@Override
	public MultiRestBar getModelElement() {
		return multiRestBar;
	}

	public MultiBarRestEndElement getEndElement() {
		return endElement;
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		return !isVisible(viewerMode) ? 0 : EditorUtils.getWidth(leftGlyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public boolean isTimeless() {
		return true;
	}

	@Override
	public double getDrawMaxX(final boolean viewerMode, final double zoom) {
		return endElement.getPosition() + endElement.getPreferredWidth(viewerMode, zoom);
	}

	@Override
	public List<MusicalEvent> getElementsToDraw() {
		// Show normal rests & bars instead of multi-bar count
		// TODO The rests must be centered (if restGlyphs != null)
		final StaffEditor staff = getStaff();
		final boolean viewerMode = staff != null ? staff.isViewerMode() : context.getToolBarActions().isViewerMode();
		if (viewerMode) {
			return Collections.unmodifiableList(viewerBars);
		}
		return super.getElementsToDraw();
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode) {
			return;
		}

		g2.setFont(musicFont.getFont(zoom));

		final Color color = getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(color);
		}

		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(4, musicFont, zoom));

		final double lw = EditorUtils.getWidth(leftGlyphs, musicFont, zoom);
		final double mw = EditorUtils.getWidth(middleGlyphs, musicFont, zoom) - 1;
		final double rw = EditorUtils.getWidth(endElement.rightGlyphs, musicFont, zoom);

		final double width = endElement.getPosition() + endElement.getPreferredWidth(viewerMode, zoom) - getPosition();

		final int xmin = posx + (int) (zoom / 10);
		final int xmax = posx + (int) (width - zoom / 10 - rw);

		int midx = (int) (xmin + lw) - 1;
		g2.drawString(middleGlyphs, midx, posy);
		while (midx < xmax - mw) {
			midx = (int) (midx + mw);
			g2.drawString(middleGlyphs, midx, posy);
		}
		int midx2 = (int) (xmax + 1 - mw);
		g2.drawString(middleGlyphs, midx2, posy);
		while (midx2 >= midx) {
			midx2 -= mw;
			g2.drawString(middleGlyphs, midx2, posy);
		}

		g2.drawString(leftGlyphs, xmin, posy);
		g2.drawString(endElement.rightGlyphs, xmax - 1, posy);

		// centered count

		final double cw = EditorUtils.getWidth(countGlyphs, musicFont, zoom);
		final int cx = posx + (int) ((width - cw) / 2);
		final int cy = (int) (y + .5 - EditorUtils.getPosition(11, musicFont, zoom));
		g2.drawString(countGlyphs, cx, cy);
	}

	@Override
	public String toString() {
		return "MultiBarRestStartElement [musicFont=" + musicFont + ", leftGlyphs=" + leftGlyphs + ", middleGlyphs="
				+ middleGlyphs + ", countGlyphs=" + countGlyphs + ", endElement=" + endElement + ", toString()="
				+ super.toString() + "]";
	}

}

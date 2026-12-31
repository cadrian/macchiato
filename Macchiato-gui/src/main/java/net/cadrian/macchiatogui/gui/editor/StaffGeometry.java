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
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;

/**
 * Staff geometry calculations and staff-line glyph tiling for one
 * {@link StaffEditor}.
 */
final class StaffGeometry {

	private final StaffEditor staff;
	private final MusicFont musicFont;
	private double groupIndent;

	StaffGeometry(final StaffEditor staff) {
		this.staff = staff;
		musicFont = staff.getMusicFont();
	}

	void setGroupIndent(final double groupIndent) {
		this.groupIndent = groupIndent;
	}

	double getLeftMarginStart(final double zoom) {
		return StaffEditor.LEFT_MARGIN_FACTOR * zoom + groupIndent;
	}

	double getStaffBottomY() {
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, staff.getViewContext().getZoom());
		return getStaffCenterY() + (getGeometryLines() - 1) * pps / 2.0;
	}

	double getStaffTopY() {
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, staff.getViewContext().getZoom());
		return getStaffCenterY() - (getGeometryLines() - 1) * pps / 2.0;
	}

	int getLines() {
		final StaffProperties properties = staff.getProperties();
		final int lines = properties != null ? properties.getLines() : 5;
		return Math.min(6, Math.max(0, lines));
	}

	/** A zero-line staff keeps the normal (5-line) position/vertical grid. */
	private int getGeometryLines() {
		final int lines = getLines();
		return lines == 0 ? 5 : lines;
	}

	String getStaffGlyphName() {
		final int lines = getLines();
		if (lines == 0) {
			return "";
		}
		return lines == 1 ? "staff1LineWide" : "staff" + lines + "LinesWide";
	}

	double getStaffCenterY() {
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, staff.getViewContext().getZoom());
		return getStaffOriginY() - 2 * pps;
	}

	private int getStaffPositionZeroOffset() {
		return getGeometryLines() % 2 == 0 ? 5 : 4;
	}

	double getStaffPositionY(final double position) {
		final double zoom = staff.getViewContext().getZoom();
		return getStaffOriginY() - EditorUtils.getPosition(getStaffPositionZeroOffset() + position, musicFont, zoom);
	}

	double getElementOriginY() {
		final double zoom = staff.getViewContext().getZoom();
		return getStaffOriginY() + EditorUtils.getPosition(4 - getStaffPositionZeroOffset(), musicFont, zoom);
	}

	double getStaffOriginY() {
		final int boundaryTop = staff.getBoundaryTop();
		final int boundaryBottom = staff.getBoundaryBottom();
		final double zoom = staff.getViewContext().getZoom();
		final double lyricsTop = getLyricsTopExtraHeight(zoom);
		if (boundaryTop == 0 && boundaryBottom == 0) {
			if (getGeometryLines() == 5) {
				return staff.getY() + lyricsTop + staff.getHeight() * 3 / 4;
			}
			return staff.getY() + lyricsTop + staff.getHeight() / 2.0 + EditorUtils.getPosition(4, musicFont, zoom);
		}
		return staff.getY() + lyricsTop + EditorUtils.getPosition(boundaryTop + 4, musicFont, zoom);
	}

	double getLyricsTopExtraHeight(final double zoom) {
		final Lyrics lyrics = staff.getLyrics();
		if (lyrics == null || lyrics.getLyricsCount() == 0 || lyrics.getPlacement() != LyricsPlacement.TOP) {
			return 0;
		}
		final double offset = -EditorUtils.getPosition(lyrics.getOffset(), musicFont, zoom);
		return getLyricsLineHeight(zoom) * lyrics.getLyricsCount() + zoom * 0.35 + Math.max(0, offset);
	}

	double getLyricsBottomExtraHeight(final double zoom) {
		final Lyrics lyrics = staff.getLyrics();
		if (lyrics == null || lyrics.getLyricsCount() == 0 || lyrics.getPlacement() != LyricsPlacement.BOTTOM) {
			return 0;
		}
		final double offset = -EditorUtils.getPosition(lyrics.getOffset(), musicFont, zoom);
		return getLyricsLineHeight(zoom) * lyrics.getLyricsCount() + zoom * 0.35 + Math.max(0, offset);
	}

	private double getLyricsLineHeight(final double zoom) {
		final ScoreViewContext viewContext = staff.getViewContext();
		final Font font = viewContext.getScoreFonts().getFont(FontStyle.STAFF_LYRIC, 1.0, zoom);
		final FontMetrics metrics = viewContext.getFontMetrics(font);
		return metrics.getAscent() + metrics.getDescent() + zoom * 0.15;
	}

	void drawStaff(final Graphics2D g2, final double zoom, final double y, final Rectangle clip) {
		if (getLines() == 0) {
			return;
		}
		g2.setFont(musicFont.getFont(zoom));

		final String glyph = Character.toString(musicFont.getGlyph(getStaffGlyphName()).getCharacter());
		final double dx = EditorUtils.getWidth(glyph, musicFont, zoom) - 1;

		final int width = staff.getWidth();
		final int ws = (int) (width - dx);
		final double marginStart = getLeftMarginStart(zoom);

		final double clipLocalX;
		final double clipLocalRight;
		if (clip != null) {
			clipLocalX = clip.x - staff.getX();
			clipLocalRight = clip.x + clip.width - staff.getX();
		} else {
			clipLocalX = 0;
			clipLocalRight = ws;
		}

		final double tileStart = PlayHighlight.staffLineTileStart(clipLocalX, dx, marginStart);
		final double tileEnd = PlayHighlight.staffLineTileEnd(clipLocalRight, dx);

		double x = tileStart;
		while (x < tileEnd && x < ws) {
			g2.drawString(glyph, (int) (x + .5), (int) (y + .5));
			x += dx;
		}
		final double lx = width - dx - 1;
		if (lx >= tileStart && lx < tileEnd && lx >= marginStart) {
			g2.drawString(glyph, (int) (lx + .5), (int) (y + .5));
		}
	}

}

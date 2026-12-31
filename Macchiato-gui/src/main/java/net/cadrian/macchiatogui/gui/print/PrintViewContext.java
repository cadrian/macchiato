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
package net.cadrian.macchiatogui.gui.print;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.ScoreFonts;
import net.cadrian.macchiatogui.gui.editor.ScoreViewContext;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

/**
 * Reader-mode context for a detached print view: fixed print zoom, print
 * palette, print visibility, and no editor/theme state.
 */
public final class PrintViewContext implements ScoreViewContext {

	private final MusicFont musicFont;
	private final PageSetup pageSetup;
	private final SongInfo songInfo;
	private final ScoreFonts scoreFonts;
	private final ApplicationOptions options;
	private final double zoom;
	private final int staffCount;
	private final Graphics2D metricsGraphics;

	PrintViewContext(final ApplicationContext applicationContext, final PageSetup pageSetup, final SongInfo songInfo,
			final double zoom, final int staffCount) {
		musicFont = applicationContext.getMusicFont();
		this.pageSetup = pageSetup;
		this.songInfo = songInfo;
		scoreFonts = new ScoreFonts(pageSetup);
		options = applicationContext.getOptions();
		this.zoom = zoom;
		this.staffCount = staffCount;
		metricsGraphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
	}

	@Override
	public MusicFont getMusicFont() {
		return musicFont;
	}

	@Override
	public ScoreFonts getScoreFonts() {
		return scoreFonts;
	}

	@Override
	public PageSetup getPageSetup() {
		return pageSetup;
	}

	@Override
	public SongInfo getSongInfo() {
		return songInfo;
	}

	@Override
	public ApplicationOptions getOptions() {
		return options;
	}

	@Override
	public double getZoom() {
		return zoom;
	}

	@Override
	public boolean isViewerMode() {
		return true;
	}

	@Override
	public boolean isPrintMode() {
		return true;
	}

	@Override
	public int getStaffCount() {
		return staffCount;
	}

	@Override
	public Color resolveElementColor(final String colorName) {
		return PrintColorPalette.resolve(colorName);
	}

	@Override
	public Color getDefaultStaffColor(final boolean focused) {
		return PrintColorPalette.INK;
	}

	@Override
	public Color getHiddenNotationColor(final boolean focused) {
		return PrintColorPalette.INK;
	}

	@Override
	public Color getSelectionColor() {
		return PrintColorPalette.INK;
	}

	@Override
	public Color getPlayHighlightColor() {
		return PrintColorPalette.INK;
	}

	@Override
	public synchronized FontMetrics getFontMetrics(final Font font) {
		return metricsGraphics.getFontMetrics(font);
	}

}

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

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

/**
 * Render-time view of a score: what a staff/element needs for measuring,
 * visibility, colors, and drawing, independent of the live editor component.
 */
public interface ScoreViewContext {

	MusicFont getMusicFont();

	ScoreFonts getScoreFonts();

	PageSetup getPageSetup();

	/**
	 * File > Info metadata, used by page-level custom objects.
	 */
	default SongInfo getSongInfo() {
		return null;
	}

	ApplicationOptions getOptions();

	double getZoom();

	boolean isViewerMode();

	boolean isPrintMode();

	int getStaffCount();

	/**
	 * Resolve an explicit NWC highlight color token. Returns {@code null} when no
	 * explicit color applies (the element inherits the current ink).
	 */
	Color resolveElementColor(String colorName);

	Color getDefaultStaffColor(boolean focused);

	Color getHiddenNotationColor(boolean focused);

	Color getSelectionColor();

	Color getPlayHighlightColor();

	FontMetrics getFontMetrics(Font font);

}

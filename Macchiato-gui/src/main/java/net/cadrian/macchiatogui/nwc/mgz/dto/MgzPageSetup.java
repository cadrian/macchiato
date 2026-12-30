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
package net.cadrian.macchiatogui.nwc.mgz.dto;

import java.util.Map;

public record MgzPageSetup(float staffSize, int zoom, boolean titlePage, boolean justifyVertically,
		boolean printSystemSeparatorMark, boolean extendLastSystem, Boolean durationPadding, int pageNumbers,
		String staffLabels, String barNumbers, int startingBar, MgzMargins margins, Map<String, MgzFont> fonts,
		Boolean allowLayering, String notationTypeface, String marginUnits, Boolean proportionallyScaleStaffFonts,
		String pageFormatMode, MgzPaperFormat paperFormat) {
}

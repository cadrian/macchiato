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

import net.cadrian.macchiatogui.nwc.model.Visibility;

/**
 * Pure visibility evaluation for view elements. Editor mode always paints an
 * element (hidden/conditional items use the hidden-notation color so they
 * remain selectable); viewer/print mode paints only print-visible items and
 * collapses hidden ones to zero width. Single-staff print mode is approximated
 * by the score having one staff (printing is not implemented yet).
 */
public final class VisibilityResolver {

	public record Context(boolean viewerMode, int staffIndex, int staffCount) {
	}

	private VisibilityResolver() {
	}

	public static boolean isPrintVisible(final Visibility visibility, final Context context) {
		final Visibility value = visibility == null ? Visibility.DEFAULT : visibility;
		return switch (value) {
		case DEFAULT, ALWAYS -> true;
		case NEVER -> false;
		case TOP_STAFF -> context.staffIndex() == 0;
		case SINGLE_STAFF_PRINTS -> context.staffCount() == 1;
		case MULTI_STAFF_PRINTS -> context.staffCount() > 1;
		};
	}

	public static boolean isVisible(final Visibility visibility, final Context context) {
		return !context.viewerMode() || isPrintVisible(visibility, context);
	}

}

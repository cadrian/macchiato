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

/**
 * NWC-compatible editor zoom levels: level 1 = 33%, level 3 = 100%, ...,
 * level 25 = 833%.
 */
public final class ZoomLevels {

	public static final int MIN = 1;
	public static final int MAX = 25;
	public static final int DEFAULT = 3;

	private ZoomLevels() {
		// utility class
	}

	public static int clamp(final int level) {
		return Math.max(MIN, Math.min(MAX, level));
	}

	public static int percent(final int level) {
		return (int) Math.round(clamp(level) * 100.0 / DEFAULT);
	}

	public static double factor(final int level) {
		return clamp(level) / (double) DEFAULT;
	}

	public static String label(final int level) {
		final int clamped = clamp(level);
		return clamped + " (" + percent(clamped) + "%)";
	}

	public static int nearest(final double factor) {
		return clamp((int) Math.round(factor * DEFAULT));
	}

}

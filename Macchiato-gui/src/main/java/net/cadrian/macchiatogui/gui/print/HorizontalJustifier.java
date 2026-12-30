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

/**
 * Distributes extra horizontal space without shrinking any minimum width.
 */
public final class HorizontalJustifier {

	private HorizontalJustifier() {
		// utility class
	}

	/**
	 * Spread extraWidth evenly over gapCount gaps, putting the rounding remainder on
	 * the last gap.
	 */
	public static double[] distribute(final double extraWidth, final int gapCount) {
		final double[] result = new double[Math.max(0, gapCount)];
		if (result.length == 0 || !Double.isFinite(extraWidth) || extraWidth <= 0) {
			return result;
		}
		final double share = extraWidth / result.length;
		double used = 0.0;
		for (int i = 0; i < result.length - 1; i++) {
			result[i] = share;
			used += share;
		}
		result[result.length - 1] = extraWidth - used;
		return result;
	}

}

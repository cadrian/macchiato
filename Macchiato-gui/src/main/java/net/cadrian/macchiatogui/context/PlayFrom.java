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
package net.cadrian.macchiatogui.context;

public enum PlayFrom {

	BEGINNING("from beginning", 0), INSERTION_POINT("from insertion point", 0),
	CURRENT_MEASURE("from current measure", 0), ONE_MEASURE_BACK("from 1 measure back", 1),
	TWO_MEASURES_BACK("from 2 measures back", 2), THREE_MEASURES_BACK("from 3 measures back", 3);

	private final String label;
	private final int measuresBack;

	PlayFrom(final String label, final int measuresBack) {
		this.label = label;
		this.measuresBack = measuresBack;
	}

	public String getLabel() {
		return label;
	}

	public int getMeasuresBack() {
		return measuresBack;
	}

	public boolean isMeasureBased() {
		return this == CURRENT_MEASURE || measuresBack > 0;
	}

	@Override
	public String toString() {
		return label;
	}

}

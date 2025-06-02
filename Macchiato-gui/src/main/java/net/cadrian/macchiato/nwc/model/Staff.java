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
package net.cadrian.macchiato.nwc.model;

import java.util.ArrayList;
import java.util.List;

public class Staff {

	private String name;
	private String label;
	private String labelAbbr;
	private String group;
	private final StaffProperties properties = new StaffProperties();
	private final StaffInstrument instrument = new StaffInstrument();
	private final Lyrics lyrics = new Lyrics();
	private final List<Bar> bars = new ArrayList<>();
	private final StandardBar closingBar = new StandardBar();

	public Staff() {
		bars.add(new StandardBar());
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(final String label) {
		this.label = label;
	}

	public String getLabelAbbr() {
		return labelAbbr;
	}

	public void setLabelAbbr(final String labelAbbr) {
		this.labelAbbr = labelAbbr;
	}

	public String getGroup() {
		return group;
	}

	public void setGroup(final String group) {
		this.group = group;
	}

	public StaffProperties getProperties() {
		return properties;
	}

	public StaffInstrument getInstrument() {
		return instrument;
	}

	public Lyrics getLyrics() {
		return lyrics;
	}

	public StandardBar addStandardBar() {
		final StandardBar bar = new StandardBar();
		bars.add(bar);
		return bar;
	}

	public MultiRestStartBar addMultiBar(final int count) {
		final MultiRestStartBar newBar = new MultiRestStartBar();
		newBar.setBarCount(count);
		if (bars.get(bars.size() - 1) instanceof final StandardBar stdBar) {
			newBar.copy(stdBar);
		}
		bars.set(bars.size() - 1, newBar);
		if (count > 1) {
			for (int i = 1; i < count - 1; i++) {
				bars.add(new MultiRestBar(newBar));
			}
			bars.add(new MultiRestEndBar(newBar));
		}
		return newBar;
	}

	public int getBarCount() {
		return bars.size();
	}

	public Bar getBar(final int index) {
		return bars.get(index);
	}

	public Bar getLastBar() {
		return bars.get(bars.size() - 1);
	}

	public Bar getClosingBar() {
		return closingBar;
	}

	void reconcileProperties() {
		final EndingBar endingBar = properties.getEndingBar();
		if (endingBar != null) {
			closingBar.setStyle(endingBar.barStyle);
		} else {
			closingBar.setStyle(BarStyle.SECTION_CLOSE);
		}
	}

}

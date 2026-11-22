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
package net.cadrian.macchiatogui.nwc.model;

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

	private final Bar closingBar = new Bar();

	private final List<VisibleElement> elements = new ArrayList<>();

	public Staff() {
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

	public int getElementsCount() {
		return elements.size();
	}

	public List<VisibleElement> getElements() {
		return elements;
	}

	public VisibleElement getElement(final int index) {
		return elements.get(index);
	}

	public void addElement(final VisibleElement element) {
		elements.add(element);
	}

	public void insertElement(final int index, final VisibleElement element) {
		elements.add(index, element);
	}

	public void removeElement(final int index) {
		elements.remove(index);
	}

	public int indexOf(final VisibleElement element) {
		return elements.indexOf(element);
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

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

/**
 * Editable snapshot of a staff's header, properties, and instrument settings.
 * Used by the staff properties dialog and its undoable edit.
 */
public final class StaffSettings {

	private String name;
	private String label;
	private String labelAbbr;
	private String group;
	private final StaffProperties properties;
	private final StaffInstrument instrument;

	public StaffSettings(final Staff staff) {
		name = staff.getName();
		label = staff.getLabel();
		labelAbbr = staff.getLabelAbbr();
		group = staff.getGroup();
		properties = staff.getProperties().copy();
		instrument = staff.getInstrument().copy();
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

	public void applyTo(final Staff staff) {
		staff.setName(name);
		staff.setLabel(label);
		staff.setLabelAbbr(labelAbbr);
		staff.setGroup(group);
		staff.getProperties().copyFrom(properties);
		staff.getInstrument().copyFrom(instrument);
		staff.reconcileProperties();
	}

}

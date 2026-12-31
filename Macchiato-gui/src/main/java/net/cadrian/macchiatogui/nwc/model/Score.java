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

import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;

public class Score {

	private final String header;
	private final ScoreProperties properties = new ScoreProperties();
	private final List<Staff> staves = new ArrayList<>();
	private NwctxtDocument sourceDocument;

	public Score(final String header) {
		this.header = header;
	}

	public String getHeader() {
		return header;
	}

	public ScoreProperties getProperties() {
		return properties;
	}

	public void addStaff(final Staff staff) {
		staff.reconcileProperties();
		staves.add(staff);
	}

	public void insertStaff(final int index, final Staff staff) {
		staff.reconcileProperties();
		staves.add(index, staff);
	}

	public void removeStaff(final int index) {
		staves.remove(index);
	}

	public void moveStaff(final int from, final int to) {
		final Staff staff = staves.remove(from);
		staff.reconcileProperties();
		staves.add(to, staff);
	}

	public int getStaffCount() {
		return staves.size();
	}

	public List<Staff> getStaves() {
		return staves;
	}

	public Staff getStaff(final int index) {
		return staves.get(index);
	}

	public NwctxtDocument getSourceDocument() {
		return sourceDocument;
	}

	public void setSourceDocument(final NwctxtDocument sourceDocument) {
		this.sourceDocument = sourceDocument;
	}

	/**
	 * Replace this score's properties and staves with the contents of another
	 * parsed score, keeping this instance referenced by open editors.
	 */
	public void replaceWith(final Score other) {
		final var otherProps = other.getProperties();
		getProperties().getSongInfo().copyFrom(otherProps.getSongInfo());
		getProperties().getPageSetup().copyFrom(otherProps.getPageSetup());
		getProperties().getEditor().setActiveStaff(otherProps.getEditor().getActiveStaff());
		getProperties().getEditor().setCaretIndex(otherProps.getEditor().getCaretIndex());
		getProperties().getEditor().setCaretPos(otherProps.getEditor().getCaretPos());
		staves.clear();
		for (int i = 0; i < other.getStaffCount(); i++) {
			staves.add(other.getStaff(i));
		}
		sourceDocument = other.getSourceDocument();
	}

}

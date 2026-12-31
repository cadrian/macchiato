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
package net.cadrian.macchiatogui.nwc.parser;

import java.util.ArrayList;
import java.util.List;

public class NwcText {

	private final List<NwcTextElement> elements = new ArrayList<>();
	private final String header;
	private final String footer;

	NwcText(final String header, final String footer) {
		this.header = header;
		this.footer = footer;
	}

	void addElement(final NwcTextElement element) {
		elements.add(element);
	}

	public int size() {
		return elements.size();
	}

	public NwcTextElement get(final int index) {
		return elements.get(index);
	}

	public String getHeader() {
		return header;
	}

	public String getFooter() {
		return footer;
	}

	@Override
	public String toString() {
		return "NwcText [elements=" + elements + ", header=" + header + ", footer=" + footer + "]";
	}

}

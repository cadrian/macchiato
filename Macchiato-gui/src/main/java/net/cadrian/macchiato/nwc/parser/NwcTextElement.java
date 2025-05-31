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
 *
 */
package net.cadrian.macchiato.nwc.parser;

import java.util.HashMap;
import java.util.Map;

public class NwcTextElement {

	private final String elementType;
	private final Map<String, NwcTextValue> values = new HashMap<>();
	private final String tag;

	NwcTextElement(final String elementType) {
		this(elementType, null);
	}

	public NwcTextElement(final String elementType, final String tag) {
		this.elementType = elementType;
		this.tag = tag;
	}

	public String getElementType() {
		return elementType;
	}

	public String getTag() {
		return tag;
	}

	void addValue(final String identifier, final NwcTextValue value) {
		if (values.containsKey(identifier)) {
			throw new IllegalArgumentException("Duplicate identifier: " + identifier);
		}
		values.put(identifier, value);
	}

	@Override
	public String toString() {
		return "NwcTextElement [elementType=" + elementType + ", tag=" + tag + ", values=" + values + "]";
	}

}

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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.cadrian.macchiato.common.parser.Position;

public class NwcTextElement {

	private final String elementType;
	private final Map<String, NwcTextValue> values = new LinkedHashMap<>();
	private final String tag;
	private final Position startPosition;

	NwcTextElement(final String elementType, final Position startPosition) {
		this(elementType, null, startPosition);
	}

	public NwcTextElement(final String elementType, final String tag, final Position startPosition) {
		this.elementType = elementType;
		this.tag = tag;
		this.startPosition = startPosition;
	}

	public String getElementType() {
		return elementType;
	}

	public String getTag() {
		return tag;
	}

	public Position getStartPosition() {
		return startPosition;
	}

	public NwcTextValue getValue(final String identifier) {
		return values.get(identifier);
	}

	public Map<String, NwcTextValue> getValues() {
		return Collections.unmodifiableMap(values);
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

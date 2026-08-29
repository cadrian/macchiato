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

import net.cadrian.macchiato.common.parser.Position;

public class NwcTextValue {

	public enum Type {
		STRING, NUMBER, SPECIAL, POSITION, DURATION, SIGNATURE
	}

	private final Type type;
	private final Object value;
	private final Position startPosition;

	NwcTextValue(final Type type, final Object value, final Position startPosition) {
		this.type = type;
		this.value = value;
		this.startPosition = startPosition;
	}

	public Type getType() {
		return type;
	}

	public Object getValue() {
		return value;
	}

	public Position getStartPosition() {
		return startPosition;
	}

	@Override
	public String toString() {
		return "NwcTextValue [type=" + type + ", value=" + value + "]";
	}

}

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

public class NwcTextProperty implements NwcTextSpecial<NwcTextValue> {

	private final String key;
	private final NwcTextValue value;
	private final Position startPosition;

	public NwcTextProperty(final String key, final NwcTextValue value, final Position startPosition) {
		this.key = key;
		this.value = value;
		this.startPosition = startPosition;
	}

	public String getKey() {
		return key;
	}

	@Override
	public NwcTextValue getValue() {
		return value;
	}

	@Override
	public Position getStartPosition() {
		return startPosition;
	}

	@Override
	public String toString() {
		return "NwcTextProperty [key=" + key + ", value=" + value + ", startPosition=" + startPosition + "]";
	}

}

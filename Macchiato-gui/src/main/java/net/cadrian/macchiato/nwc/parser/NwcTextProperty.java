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

public class NwcTextProperty implements NwcTextSpecial {

	private final String key;
	private final NwcTextValue value;

	public NwcTextProperty(final String key, final NwcTextValue val) {
		this.key = key;
		value = val;
	}

	public String getKey() {
		return key;
	}

	public NwcTextValue getValue() {
		return value;
	}

}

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
package net.cadrian.macchiato.common.parser;

import java.io.IOException;
import java.io.Serializable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Position implements Serializable {

	private static final long serialVersionUID = -2289057144490764020L;

	private static final Logger LOGGER = LoggerFactory.getLogger(Position.class);

	public static final Position NONE = new Position(null, null, 0);

	private final ParserBuffer buffer;
	public final String path;
	public final int offset;

	Position(final ParserBuffer buffer, final String path, final int offset) {
		this.buffer = buffer;
		this.path = path;
		this.offset = offset;
	}

	public String error(final String message) {
		try {
			return buffer == null ? message : buffer.error(message, this);
		} catch (final IOException e) {
			LOGGER.error("Cannot build error message", e);
			return message;
		}
	}

	@Override
	public String toString() {
		return "{Position " + path + "@" + offset + "}";
	}

}

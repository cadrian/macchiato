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

import net.cadrian.macchiato.common.parser.ParserException;

/**
 * One lossless element line of an nwctxt document.
 *
 * <p>Properties are kept in source order. Unknown element types, User tags and
 * unknown property values are preserved as-is so a user tool or round-trip does
 * not drop fields Macchiato does not model yet.
 */
public final class NwctxtLine {

	private final String elementType;
	private final String tag;
	private final Map<String, NwctxtValue> fields = new LinkedHashMap<>();
	private boolean trailingPipe;

	public NwctxtLine(final String elementType) {
		this(elementType, null);
	}

	public NwctxtLine(final String elementType, final String tag) {
		if (elementType == null || elementType.isBlank()) {
			throw new IllegalArgumentException("element type must not be empty");
		}
		this.elementType = elementType;
		this.tag = tag;
	}

	public static NwctxtLine parse(final String line) {
		if (line == null || !line.startsWith("|")) {
			throw new ParserException("Invalid nwctxt line: " + line);
		}
		final int len = line.length();
		int pos = 1;
		final int typeEnd = line.indexOf('|', pos);
		final String elementType;
		boolean trailingPipe = false;
		if (typeEnd < 0) {
			elementType = line.substring(pos);
			pos = len;
		} else {
			elementType = line.substring(pos, typeEnd);
			pos = typeEnd;
		}
		if (elementType.isBlank()) {
			throw new ParserException("Invalid element type in line: " + line);
		}
		String tag = null;
		if ("User".equals(elementType)) {
			if (pos >= len || line.charAt(pos) != '|') {
				throw new ParserException("Invalid User element: " + line);
			}
			pos++;
			final int tagEnd = line.indexOf('|', pos);
			if (tagEnd < 0) {
				tag = line.substring(pos);
				pos = len;
			} else {
				tag = line.substring(pos, tagEnd);
				pos = tagEnd;
			}
		}
		final NwctxtLine lined = new NwctxtLine(elementType, tag);
		while (pos < len) {
			if (line.charAt(pos) != '|') {
				throw new ParserException("Invalid field separator in line: " + line);
			}
			pos++;
			if (pos == len) {
				trailingPipe = true;
				break;
			}
			final int colon = line.indexOf(':', pos);
			if (colon < 0) {
				throw new ParserException("Expected ':' in line: " + line);
			}
			if (colon == pos) {
				throw new ParserException("Empty field name in line: " + line);
			}
			final String key = line.substring(pos, colon);
			if (key.indexOf('|') >= 0 || key.indexOf('"') >= 0) {
				throw new ParserException("Invalid field name in line: " + line);
			}
			pos = colon + 1;
			final int valueStart = pos;
			boolean inString = false;
			boolean escaped = false;
			while (pos < len) {
				final char c = line.charAt(pos);
				if (inString) {
					if (escaped) {
						escaped = false;
					} else if (c == '\\') {
						escaped = true;
					} else if (c == '"') {
						inString = false;
					}
				} else if (c == '"') {
					inString = true;
				} else if (c == '|') {
					break;
				}
				pos++;
			}
			if (inString) {
				throw new ParserException("Unterminated string in line: " + line);
			}
			final String value = line.substring(valueStart, pos);
			try {
				lined.setValue(key, NwctxtValue.parse(value));
			} catch (final IllegalArgumentException e) {
				throw new ParserException(e.getMessage());
			}
		}
		lined.trailingPipe = trailingPipe;
		return lined;
	}

	public String getElementType() {
		return elementType;
	}

	public String getTag() {
		return tag;
	}

	public Map<String, NwctxtValue> getFields() {
		return Collections.unmodifiableMap(fields);
	}

	public NwctxtValue getValue(final String key) {
		return fields.get(key);
	}

	public NwctxtValue setValue(final String key, final NwctxtValue value) {
		if (key == null || key.isEmpty()) {
			throw new IllegalArgumentException("field name must not be empty");
		}
		if (value == null) {
			return fields.remove(key);
		}
		return fields.put(key, value);
	}

	public NwctxtValue removeValue(final String key) {
		return fields.remove(key);
	}

	public String getString(final String key) {
		final NwctxtValue value = fields.get(key);
		return value == null ? null : value.getScalarText();
	}

	public void setString(final String key, final String value) {
		setValue(key, value == null ? null : NwctxtValue.ofQuoted(value));
	}

	public void setScalar(final String key, final String value) {
		setValue(key, value == null ? null : NwctxtValue.ofScalar(value));
	}

	public String toNwctxt() {
		return NwctxtWriter.write(this);
	}

	boolean isTrailingPipe() {
		return trailingPipe;
	}

	@Override
	public String toString() {
		return "NwctxtLine [elementType=" + elementType + ", tag=" + tag + ", fields=" + fields + "]";
	}

}

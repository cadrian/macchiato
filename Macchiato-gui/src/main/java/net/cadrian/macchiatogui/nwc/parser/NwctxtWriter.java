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

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Serializes the typed nwctxt AST and the line-level user-tool DOM back to
 * nwctxt text, including quoted-string escaping.
 */
public final class NwctxtWriter {

	private NwctxtWriter() {
	}

	public static String write(final NwcText text) {
		final StringBuilder result = new StringBuilder();
		result.append('!').append(text.getHeader()).append('\n');
		for (int i = 0; i < text.size(); i++) {
			result.append(write(text.get(i))).append('\n');
		}
		result.append('!').append(text.getFooter()).append('\n');
		return result.toString();
	}

	public static String write(final NwcTextElement element) {
		final StringBuilder result = new StringBuilder();
		result.append('|').append(element.getElementType());
		if (element.getTag() != null) {
			result.append('|').append(element.getTag());
		}
		for (final Map.Entry<String, NwcTextValue> entry : element.getValues().entrySet()) {
			result.append('|').append(entry.getKey()).append(':').append(valueText(entry.getValue()));
		}
		return result.toString();
	}

	public static String valueText(final NwcTextValue value) {
		return switch (value.getType()) {
		case STRING -> encodeString((String) value.getValue());
		case NUMBER -> numbersText(value);
		case SPECIAL, POSITION, DURATION, SIGNATURE -> specialsText(value);
		};
	}

	public static String encodeString(final String value) {
		final StringBuilder result = new StringBuilder(value.length() + 2);
		result.append('"');
		for (int i = 0; i < value.length(); i++) {
			final char c = value.charAt(i);
			switch (c) {
			case '\\' -> result.append("\\\\");
			case '"' -> result.append("\\\"");
			case '\n' -> result.append("\\n");
			case '\t' -> result.append("\\t");
			case '\r' -> result.append("\\r");
			default -> result.append(c);
			}
		}
		result.append('"');
		return result.toString();
	}

	private static String numbersText(final NwcTextValue value) {
		@SuppressWarnings("unchecked")
		final List<BigDecimal> numbers = (List<BigDecimal>) value.getValue();
		final StringBuilder result = new StringBuilder();
		for (int i = 0; i < numbers.size(); i++) {
			if (i > 0) {
				result.append(',');
			}
			result.append(numbers.get(i).toPlainString());
		}
		return result.toString();
	}

	private static String specialsText(final NwcTextValue value) {
		@SuppressWarnings("unchecked")
		final List<NwcTextSpecial<?>> specials = (List<NwcTextSpecial<?>>) value.getValue();
		final StringBuilder result = new StringBuilder();
		for (int i = 0; i < specials.size(); i++) {
			if (i > 0) {
				result.append(',');
			}
			result.append(specialText(specials.get(i)));
		}
		return result.toString();
	}

	private static String specialText(final NwcTextSpecial<?> special) {
		if (special instanceof final NwcTextString string) {
			return string.getValue();
		}
		if (special instanceof final NwcTextProperty property) {
			return property.getKey() + '=' + valueText(property.getValue());
		}
		throw new IllegalStateException("Unexpected nwctxt special: " + special);
	}

	public static String write(final NwctxtDocument document) {
		final StringBuilder result = new StringBuilder();
		result.append('!').append(document.getHeader()).append('\n');
		for (final NwctxtLine line : document.getLines()) {
			result.append(write(line)).append('\n');
		}
		result.append('!').append(document.getFooter()).append('\n');
		return result.toString();
	}

	public static String write(final NwctxtLine line) {
		final StringBuilder result = new StringBuilder();
		result.append('|').append(line.getElementType());
		if (line.getTag() != null) {
			result.append('|').append(line.getTag());
		}
		for (final Map.Entry<String, NwctxtValue> entry : line.getFields().entrySet()) {
			result.append('|').append(entry.getKey()).append(':').append(write(entry.getValue()));
		}
		if (line.isTrailingPipe()) {
			result.append('|');
		}
		return result.toString();
	}

	public static String write(final NwctxtValue value) {
		final StringBuilder result = new StringBuilder();
		final List<NwctxtValue.Item> items = value.getItems();
		for (int i = 0; i < items.size(); i++) {
			if (i > 0) {
				result.append(',');
			}
			final NwctxtValue.Item item = items.get(i);
			if (item instanceof final NwctxtValue.Scalar scalar) {
				result.append(scalar.toNwctxt());
			} else if (item instanceof final NwctxtValue.Property property) {
				result.append(property.toNwctxt());
			} else {
				throw new IllegalStateException("Unexpected nwctxt value item: " + item);
			}
		}
		return result.toString();
	}

}

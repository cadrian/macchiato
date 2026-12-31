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

/**
 * Mutable parsed representation of one nwctxt field value.
 *
 * <p>A value is an ordered comma-separated list of items. An item is either a
 * scalar token/string/number or a {@code key=value} property. Nested properties
 * are represented recursively; this is the structure used by user tools for
 * fields such as {@code Opts}, {@code Dur}, and extended User properties.
 */
public final class NwctxtValue {

	public sealed interface Item permits Scalar, Property {
	}

	public record Scalar(String raw, String text, boolean quoted) implements Item {

		public Scalar {
			if (raw == null) {
				throw new IllegalArgumentException("raw scalar must not be null");
			}
			if (text == null) {
				throw new IllegalArgumentException("scalar text must not be null");
			}
		}

		public String toNwctxt() {
			return raw;
		}

	}

	public record Property(String key, NwctxtValue value) implements Item {

		public Property {
			if (key == null || key.isEmpty()) {
				throw new IllegalArgumentException("property key must not be empty");
			}
			if (value == null) {
				throw new IllegalArgumentException("property value must not be null");
			}
		}

		public String toNwctxt() {
			return key + '=' + value.toNwctxt();
		}

	}

	private final List<Item> items = new ArrayList<>();

	public NwctxtValue() {
	}

	public NwctxtValue(final List<Item> items) {
		this.items.addAll(items);
	}

	public static NwctxtValue parse(final String raw) {
		final NwctxtValue result = new NwctxtValue();
		if (raw.isEmpty()) {
			result.items.add(new Scalar("", "", false));
			return result;
		}
		final List<String> segments = splitTopLevel(raw, ',');
		for (final String segment : segments) {
			final int equals = indexOfTopLevel(segment, '=');
			if (equals >= 0) {
				final String key = segment.substring(0, equals);
				final String value = segment.substring(equals + 1);
				if (key.isEmpty()) {
					throw new IllegalArgumentException("empty property key in nwctxt value: " + raw);
				}
				result.items.add(new Property(key, parse(value)));
			} else {
				result.items.add(parseScalar(segment));
			}
		}
		return result;
	}

	public static NwctxtValue ofScalar(final String text) {
		final NwctxtValue result = new NwctxtValue();
		result.items.add(new Scalar(text, text, false));
		return result;
	}

	public static NwctxtValue ofQuoted(final String text) {
		final NwctxtValue result = new NwctxtValue();
		result.items.add(new Scalar(NwctxtWriter.encodeString(text), text, true));
		return result;
	}

	public static NwctxtValue ofProperty(final String key, final NwctxtValue value) {
		final NwctxtValue result = new NwctxtValue();
		result.items.add(new Property(key, value));
		return result;
	}

	public List<Item> getItems() {
		return items;
	}

	public String getScalarText() {
		if (items.size() == 1 && items.get(0) instanceof final Scalar scalar) {
			return scalar.text();
		}
		return null;
	}

	public NwctxtValue getProperty(final String key) {
		for (final Item item : items) {
			if (item instanceof final Property property && property.key().equals(key)) {
				return property.value();
			}
		}
		return null;
	}

	public void setProperty(final String key, final NwctxtValue value) {
		if (value == null) {
			removeProperty(key);
			return;
		}
		for (int i = 0; i < items.size(); i++) {
			final Item item = items.get(i);
			if (item instanceof final Property property && property.key().equals(key)) {
				items.set(i, new Property(key, value));
				return;
			}
		}
		items.add(new Property(key, value));
	}

	public void removeProperty(final String key) {
		items.removeIf(item -> item instanceof final Property property && property.key().equals(key));
	}

	public String toNwctxt() {
		return NwctxtWriter.write(this);
	}

	@Override
	public String toString() {
		return "NwctxtValue [items=" + items + "]";
	}

	static String decodeQuoted(final String value) {
		final StringBuilder result = new StringBuilder(value.length());
		boolean escaped = false;
		for (int i = 0; i < value.length(); i++) {
			final char c = value.charAt(i);
			if (escaped) {
				switch (c) {
				case 'n' -> result.append('\n');
				case 't' -> result.append('\t');
				case 'r' -> result.append('\r');
				default -> result.append(c);
				}
				escaped = false;
			} else if (c == '\\') {
				escaped = true;
			} else {
				result.append(c);
			}
		}
		if (escaped) {
			result.append('\\');
		}
		return result.toString();
	}

	private static Scalar parseScalar(final String raw) {
		if (raw.length() >= 2 && raw.charAt(0) == '"' && raw.charAt(raw.length() - 1) == '"') {
			final String inner = raw.substring(1, raw.length() - 1);
			if (closesQuoteAtEnd(raw)) {
				return new Scalar(raw, decodeQuoted(inner), true);
			}
		}
		return new Scalar(raw, raw, false);
	}

	private static boolean closesQuoteAtEnd(final String raw) {
		boolean inString = false;
		boolean escaped = false;
		for (int i = 0; i < raw.length(); i++) {
			final char c = raw.charAt(i);
			if (inString) {
				if (escaped) {
					escaped = false;
				} else if (c == '\\') {
					escaped = true;
				} else if (c == '"') {
					inString = false;
					if (i != raw.length() - 1) {
						return false;
					}
				}
			} else if (c == '"') {
				if (i != 0) {
					return false;
				}
				inString = true;
			} else {
				return false;
			}
		}
		return !inString;
	}

	private static List<String> splitTopLevel(final String raw, final char separator) {
		final List<String> result = new ArrayList<>();
		int start = 0;
		boolean inString = false;
		boolean escaped = false;
		for (int i = 0; i < raw.length(); i++) {
			final char c = raw.charAt(i);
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
			} else if (c == separator) {
				result.add(raw.substring(start, i));
				start = i + 1;
			}
		}
		result.add(raw.substring(start));
		return result;
	}

	private static int indexOfTopLevel(final String raw, final char target) {
		boolean inString = false;
		boolean escaped = false;
		for (int i = 0; i < raw.length(); i++) {
			final char c = raw.charAt(i);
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
			} else if (c == target) {
				return i;
			}
		}
		return -1;
	}

}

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
package net.cadrian.macchiato.doc;

/**
 * Parses the leading OKF YAML-style frontmatter block from a Markdown document.
 */
final class FrontmatterParser {

	record Frontmatter(boolean present, int bodyStart, String type, String title, String description,
			String okfVersion, String license) {

		static Frontmatter none() {
			return new Frontmatter(false, 0, null, null, null, null, null);
		}
	}

	private FrontmatterParser() {
	}

	static Frontmatter parse(final String markdown) {
		if (!markdown.startsWith("---\n")) {
			return Frontmatter.none();
		}
		final int closing = markdown.indexOf("\n---\n", 4);
		if (closing < 0) {
			return Frontmatter.none();
		}

		boolean present = true;
		final int bodyStart = closing + 5;
		String type = null;
		String title = null;
		String description = null;
		String okfVersion = null;
		String license = null;
		for (final String line : markdown.substring(4, closing).split("\n", -1)) {
			final int colon = line.indexOf(':');
			if (colon < 0) {
				continue;
			}
			final String key = line.substring(0, colon).trim();
			final String value = unquote(line.substring(colon + 1).trim());
			switch (key) {
			case "type" -> type = value;
			case "title" -> title = value;
			case "description" -> description = value;
			case "okf_version" -> okfVersion = value;
			case "license" -> license = value;
			default -> {
				// Extension keys are legal in OKF; consumers preserve them.
			}
			}
		}
		return new Frontmatter(present, bodyStart, type, title, description, okfVersion, license);
	}

	private static String unquote(final String value) {
		if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
			return value.substring(1, value.length() - 1)
				.replace("\\\"", "\"").replace("\\\\", "\\");
		}
		if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
			return value.substring(1, value.length() - 1).replace("''", "'");
		}
		return value;
	}

}

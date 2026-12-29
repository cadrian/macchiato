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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Injects heading IDs and the generated table of contents into rendered page
 * HTML.
 */
final class TocBuilder {

	private static final Pattern HEADING = Pattern.compile("<h([1-6])([^>]*)>(.*?)</h\\1>", Pattern.DOTALL);

	private TocBuilder() {
	}

	static String insertToc(final String body, final boolean titleInBody) {
		final List<TocHeading> headings = new ArrayList<>();
		final Matcher matcher = HEADING.matcher(body);
		while (matcher.find()) {
			headings.add(new TocHeading(matcher.start(), matcher.end(),
				Integer.parseInt(matcher.group(1)), matcher.group(2), matcher.group(3)));
		}
		final int tocStartIndex = titleInBody ? 1 : 0;
		if (headings.isEmpty() || tocStartIndex >= headings.size()) {
			return body;
		}

		final Set<String> usedIds = new HashSet<>();
		for (final TocHeading heading : headings) {
			heading.id = uniqueId(slugify(HtmlSupport.plainText(heading.innerHtml)), usedIds);
		}

		final String toc = buildToc(headings.subList(tocStartIndex, headings.size()));
		final StringBuilder result = new StringBuilder(body.length() + toc.length());
		int last = 0;
		for (int i = 0; i < headings.size(); i++) {
			final TocHeading heading = headings.get(i);
			result.append(body, last, heading.start);
			if (i == tocStartIndex) {
				result.append(toc);
			}
			result.append(openTag(heading));
			result.append(heading.innerHtml);
			result.append("</h").append(heading.level).append('>');
			last = heading.end;
		}
		result.append(body, last, body.length());
		return result.toString();
	}

	private static String buildToc(final List<TocHeading> headings) {
		final TocNode root = new TocNode(null);
		final Deque<TocNode> stack = new ArrayDeque<>();
		stack.push(root);
		final int minLevel = headings.get(0).level;
		for (final TocHeading heading : headings) {
			final int depth = Math.max(0, heading.level - minLevel);
			final TocNode node = new TocNode(heading);
			while (stack.size() > depth + 1) {
				stack.pop();
			}
			stack.peek().children.add(node);
			stack.push(node);
		}

		final StringBuilder result = new StringBuilder();
		result.append("<nav class=\"toc\">\n<div class=\"toc-title\">Contents</div>\n");
		renderToc(root, result);
		result.append("</nav>\n");
		return result.toString();
	}

	private static void renderToc(final TocNode node, final StringBuilder result) {
		if (node.children.isEmpty()) {
			return;
		}
		result.append("<ul>\n");
		for (final TocNode child : node.children) {
			result.append("<li><a href=\"#").append(child.heading.id).append("\">")
				.append(HtmlSupport.escape(HtmlSupport.plainText(child.heading.innerHtml))).append("</a>\n");
			renderToc(child, result);
			result.append("</li>\n");
		}
		result.append("</ul>\n");
	}

	private static String openTag(final TocHeading heading) {
		return "<h" + heading.level + heading.attributes + " id=\"" + heading.id + "\">";
	}

	private static String uniqueId(final String base, final Set<String> used) {
		final String start = base.isEmpty() ? "section" : base;
		String candidate = start;
		int suffix = 2;
		while (!used.add(candidate)) {
			candidate = start + "-" + suffix++;
		}
		return candidate;
	}

	private static String slugify(final String text) {
		final String lower = text.toLowerCase(Locale.ROOT);
		return lower.replaceAll("[^\\p{L}\\p{N}]+", "-").replaceAll("^-+|-+$", "");
	}

	private static final class TocHeading {
		private final int start;
		private final int end;
		private final int level;
		private final String attributes;
		private final String innerHtml;
		private String id;

		private TocHeading(final int start, final int end, final int level, final String attributes,
				final String innerHtml) {
			this.start = start;
			this.end = end;
			this.level = level;
			this.attributes = attributes;
			this.innerHtml = innerHtml;
		}
	}

	private static final class TocNode {
		private final TocHeading heading;
		private final List<TocNode> children = new ArrayList<>();

		private TocNode(final TocHeading heading) {
			this.heading = heading;
		}
	}

}

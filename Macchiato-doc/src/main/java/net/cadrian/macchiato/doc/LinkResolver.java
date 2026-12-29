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

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves exported page targets and rewrites Markdown references, href/src
 * attributes, and bare wiki-style names to generated HTML links.
 */
final class LinkResolver {

	private static final Pattern HREF = Pattern.compile("(href=\"|src=\")([^\"]*)\"");
	private static final Pattern PRE = Pattern.compile("<pre\\b.*?</pre>", Pattern.DOTALL);
	private static final Pattern MD_REF = Pattern.compile("[A-Za-z0-9_./-]+\\.md");

	private LinkResolver() {
	}

	static final class Targets {
		final Path root;
		final Map<String, String> byPath = new HashMap<>();
		final Map<String, String> byName = new HashMap<>();
		final Map<String, String> titles = new HashMap<>();
		final Map<String, String> nameTitles = new HashMap<>();

		Targets(final Path root) {
			this.root = root;
		}
	}

	static String rewriteHrefs(final String html, final Path outDir, final List<Targets> targets) {
		final Matcher matcher = HREF.matcher(html);
		final StringBuffer result = new StringBuffer();
		while (matcher.find()) {
			final String prefix = matcher.group(1);
			final String url = matcher.group(2);
			String newUrl = url;
			if (!external(url)) {
				final String resolved = resolve(url, targets, outDir);
				if (resolved != null) {
					newUrl = resolved;
				} else if (bare(url)) {
					final String bareResolved = resolveBare(url, targets, outDir);
					if (bareResolved != null) {
						newUrl = bareResolved;
					}
				}
			}
			matcher.appendReplacement(result, Matcher.quoteReplacement(prefix + newUrl + "\""));
		}
		matcher.appendTail(result);
		return result.toString();
	}

	static String linkify(final String body, final Path outDir, final List<Targets> targets) {
		final StringBuffer result = new StringBuffer();
		int last = 0;
		final Matcher pre = PRE.matcher(body);
		while (pre.find()) {
			result.append(linkifyText(body.substring(last, pre.start()), targets, outDir));
			result.append(pre.group());
			last = pre.end();
		}
		result.append(linkifyText(body.substring(last), targets, outDir));
		return result.toString();
	}

	private static String linkifyText(final String text, final List<Targets> targets, final Path outDir) {
		final StringBuffer result = new StringBuffer();
		final Matcher matcher = MD_REF.matcher(text);
		while (matcher.find()) {
			final String token = matcher.group();
			final String href = resolve(token, targets, outDir);
			if (href == null) {
				matcher.appendReplacement(result, Matcher.quoteReplacement(token));
			} else {
				final String title = titleFor(token, targets);
				final String label = title != null ? HtmlSupport.escape(title) : token;
				matcher.appendReplacement(result,
					Matcher.quoteReplacement("<a href=\"" + href + "\">" + label + "</a>"));
			}
		}
		matcher.appendTail(result);
		return result.toString();
	}

	private static String resolve(final String token, final List<Targets> targets, final Path outDir) {
		final String rel = normalize(token);
		for (final Targets target : targets) {
			String html = target.byPath.get(rel);
			if (html == null && !rel.contains("/")) {
				html = target.byName.get(rel);
			}
			if (html != null) {
				return outDir.relativize(target.root.resolve(html)).toString().replace('\\', '/');
			}
		}
		return null;
	}

	private static String resolveBare(final String name, final List<Targets> targets, final Path outDir) {
		for (final Targets target : targets) {
			final String html = target.byName.get(name + ".md");
			if (html != null) {
				return outDir.relativize(target.root.resolve(html)).toString().replace('\\', '/');
			}
		}
		return null;
	}

	private static boolean bare(final String url) {
		return url.matches("[A-Za-z][A-Za-z0-9_-]*");
	}

	private static boolean external(final String url) {
		return url.isEmpty() || url.startsWith("#") || url.startsWith("mailto:")
			|| url.contains("://") || url.contains("//");
	}

	private static String normalize(final String token) {
		String result = token;
		final int knowledge = result.lastIndexOf("knowledge/");
		if (knowledge >= 0) {
			result = result.substring(knowledge + "knowledge/".length());
		}
		final int wiki = result.lastIndexOf("macchiato.wiki/");
		if (wiki >= 0) {
			result = result.substring(wiki + "macchiato.wiki/".length());
		}
		while (result.startsWith("/") || result.startsWith("./")) {
			result = result.substring(1);
		}
		return result;
	}

	private static String titleFor(final String token, final List<Targets> targets) {
		final String rel = normalize(token);
		for (final Targets target : targets) {
			String title = target.titles.get(rel);
			if (title == null && !rel.contains("/")) {
				title = target.nameTitles.get(rel);
			}
			if (title != null) {
				return title;
			}
		}
		return null;
	}

}

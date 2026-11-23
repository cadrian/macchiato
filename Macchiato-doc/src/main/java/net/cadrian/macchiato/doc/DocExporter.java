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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.vladsch.flexmark.ext.autolink.AutolinkExtension;
import com.vladsch.flexmark.ext.gfm.strikethrough.StrikethroughExtension;
import com.vladsch.flexmark.ext.tables.TablesExtension;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;

/**
 * Exports the Macchiato knowledge bases (and the wiki) to static HTML.
 *
 * Walks {@code Macchiato/knowledge}, {@code Macchiato-gui/knowledge} and
 * {@code macchiato.wiki} — the latter two when present — and converts every
 * Markdown file to HTML under {@code docs/html}, preserving the directory
 * layout. {@code docs/html/index.html} is the sole entry point at the top
 * level; every page lives in a subfolder. References to {@code .md} files (or
 * to wiki page names) that correspond to an exported page are turned into
 * links.
 */
public final class DocExporter {

	private static final List<String> KNOWLEDGE_DIRS = Arrays.asList("Macchiato", "Macchiato-gui");

	private static final String WIKI_DIR = "macchiato.wiki";

	private static final Pattern HREF = Pattern.compile("(href=\"|src=\")([^\"]*)\"");

	private static final Pattern PRE = Pattern.compile("<pre\\b.*?</pre>", Pattern.DOTALL);

	private static final Pattern MD_REF = Pattern.compile("[A-Za-z0-9_./-]+\\.md");

	private static final Pattern HEADING = Pattern.compile("<h([1-6])([^>]*)>(.*?)</h\\1>", Pattern.DOTALL);

	private static final Pattern MERMAID = Pattern.compile("<pre><code class=\"language-mermaid\">(.*?)</code></pre>",
			Pattern.DOTALL);

	private static final String CSS = """
		body { font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
		       line-height: 1.55; color: #222; max-width: 60rem;
		       margin: 0 auto; padding: 1rem 1.5rem 3rem; }
		nav.crumb { font-size: 0.9rem; color: #555; margin-bottom: 1rem; }
		nav.crumb a { color: #0b5fff; text-decoration: none; }
		h1 { border-bottom: 1px solid #ddd; padding-bottom: 0.3rem; }
		h2 { margin-top: 1.6rem; }
		h3 { margin-top: 1.3rem; }
		code { font-family: ui-monospace, Menlo, Consolas, monospace;
		       background: #f2f2f2; padding: 0.1rem 0.3rem; border-radius: 3px;
		       font-size: 0.92em; }
		pre { background: #f6f8fa; padding: 0.9rem; border-radius: 6px; overflow-x: auto; }
		pre code { background: none; padding: 0; }
		table { border-collapse: collapse; margin: 1rem 0; }
		th, td { border: 1px solid #ccc; padding: 0.35rem 0.6rem;
		         text-align: left; vertical-align: top; }
		th { background: #f0f0f0; }
		hr { border: 0; border-top: 1px solid #ddd; margin: 2rem 0; }
		blockquote { margin: 0 0 1rem; padding: 0.2rem 1rem;
		             border-left: 4px solid #ccc; color: #555; }
		a { color: #0b5fff; }
		.toc { background: #f6f8fa; border: 1px solid #e1e4e8; border-radius: 6px;
		       padding: 0.6rem 1rem; margin: 1rem 0; }
		.toc-title { font-weight: 600; margin-bottom: 0.4rem; }
		.toc ul { list-style: none; padding-left: 1.2rem; margin: 0; }
		.toc > ul { padding-left: 0; }
		.toc li { margin: 0.15rem 0; }
		.okf { margin: 1rem 0; }
		.okf-title { margin-top: 0; }
		.okf-description { color: #444; margin: 0.3rem 0 0.6rem; }
		.mermaid { margin: 1rem 0; padding: 0.6rem; background: #fff; }
		.foot { margin-top: 3rem; font-size: 0.85rem; color: #888;
		        border-top: 1px solid #eee; padding-top: 0.5rem; }
		""";

	private final Parser parser;
	private final HtmlRenderer renderer;
	private final Path repoRoot;
	private final Path outRoot;

	public static void main(final String[] args) throws IOException {
		final Path repoRoot = args.length > 0 ? Paths.get(args[0]) : Paths.get("..");
		new DocExporter(repoRoot.toAbsolutePath().normalize()).export();
	}

	private DocExporter(final Path repoRoot) {
		this.repoRoot = repoRoot;
		outRoot = repoRoot.resolve("docs").resolve("html");
		final MutableDataSet options = new MutableDataSet();
		options.set(Parser.EXTENSIONS,
				Arrays.asList(TablesExtension.create(), AutolinkExtension.create(),
						StrikethroughExtension.create()));
		parser = Parser.builder(options).build();
		renderer = HtmlRenderer.builder(options).build();
	}

	private void export() throws IOException {
		delete(outRoot);
		Files.createDirectories(outRoot);
		copyMermaid(outRoot);

		final Path wikiSrc = repoRoot.resolveSibling(WIKI_DIR);
		final boolean wikiPresent = Files.isDirectory(wikiSrc);
		final Targets wiki = wikiPresent ? buildTargets(wikiSrc, outRoot.resolve("wiki")) : null;

		write(outRoot.resolve("index.html"), rootPage(wikiPresent));

		for (final String name : KNOWLEDGE_DIRS) {
			final Path src = repoRoot.resolve(name).resolve("knowledge");
			if (Files.isDirectory(src)) {
				final Path knowledgeRootOut = outRoot.resolve(name);
				exportTree(src, knowledgeRootOut, resolveTargets(buildTargets(src, knowledgeRootOut), wiki));
			}
		}

		if (wiki != null) {
			exportTree(wikiSrc, outRoot.resolve("wiki"), List.of(wiki));
		}
	}

	private static void copyMermaid(final Path outRoot) throws IOException {
		final Path target = outRoot.resolve("assets").resolve("mermaid.min.js");
		Files.createDirectories(target.getParent());
		try (InputStream in = DocExporter.class.getResourceAsStream("/mermaid.min.js")) {
			if (in == null) {
				throw new IllegalStateException("Missing bundled mermaid.min.js resource");
			}
			Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static List<Targets> resolveTargets(final Targets primary, final Targets wiki) {
		return wiki == null ? List.of(primary) : List.of(primary, wiki);
	}

	private Targets buildTargets(final Path srcRoot, final Path outRoot) throws IOException {
		final List<String[]> files = new ArrayList<>();
		collectFiles(srcRoot, srcRoot, files);

		final Targets targets = new Targets(outRoot);
		final Map<String, Integer> nameCounts = new HashMap<>();
		for (final String[] file : files) {
			nameCounts.merge(basename(file[0]), Integer.valueOf(1), Integer::sum);
		}
		for (final String[] file : files) {
			final String title = documentTitle(srcRoot.resolve(file[0]));
			targets.byPath.put(file[0], file[1]);
			targets.titles.put(file[0], title);
			if (!file[0].equals("_index.md")) {
				final String base = basename(file[0]);
				if (nameCounts.get(base).intValue() == 1) {
					targets.byName.put(base, file[1]);
					if (title != null) {
						targets.nameTitles.put(base, title);
					}
				}
			}
		}
		return targets;
	}

	private void collectFiles(final Path dir, final Path srcRoot, final List<String[]> out) throws IOException {
		try (final var stream = Files.list(dir)) {
			for (final Path file : stream
				.sorted(Comparator.comparing(p -> p.getFileName().toString())).toList()) {
				if (Files.isDirectory(file)) {
					if (!hidden(file)) {
						collectFiles(file, srcRoot, out);
					}
				} else {
					final String name = file.getFileName().toString();
					if (name.endsWith(".md")) {
						final String rel = srcRoot.relativize(file).toString().replace('\\', '/');
						final String html = rel.equals("_index.md") ? "index.html"
							: rel.substring(0, rel.length() - 3) + ".html";
						out.add(new String[] { rel, html });
					}
				}
			}
		}
	}

	private static boolean hidden(final Path path) {
		return path.getFileName().toString().startsWith(".");
	}

	private static String basename(final String rel) {
		return rel.substring(rel.lastIndexOf('/') + 1);
	}

	private void exportTree(final Path src, final Path out, final List<Targets> targets) throws IOException {
		Files.createDirectories(out);
		final List<Path> children;
		try (final var stream = Files.list(src)) {
			children = stream
				.filter(p -> !hidden(p))
				.sorted(Comparator.comparing(p -> p.getFileName().toString())).toList();
		}

		final Path indexSource = children.stream()
			.filter(p -> !Files.isDirectory(p))
			.filter(p -> p.getFileName().toString().equals("_index.md"))
			.findFirst().orElse(null);

		final List<String> segments = segments(out);
		if (indexSource != null) {
			convert(indexSource, out.resolve("index.html"), segments, targets);
		}

		for (final Path child : children) {
			if (Files.isDirectory(child)) {
				exportTree(child, out.resolve(child.getFileName()), targets);
			}
		}
		for (final Path child : children) {
			if (!Files.isDirectory(child)) {
				final String name = child.getFileName().toString();
				if (name.endsWith(".md") && !name.equals("_index.md")) {
					convert(child, out.resolve(name.substring(0, name.length() - 3) + ".html"), segments,
						targets);
				}
			}
		}

		if (indexSource == null) {
			write(out.resolve("index.html"), listingPage(segments, children));
		}
	}

	private void convert(final Path src, final Path out, final List<String> segments, final List<Targets> targets)
			throws IOException {
		final String markdown = Files.readString(src, StandardCharsets.UTF_8);
		final Frontmatter frontmatter = parseFrontmatter(markdown);
		final String markdownBody = markdown.substring(frontmatter.bodyStart);
		final Node document = parser.parse(markdownBody);
		final Path outDir = outRoot.resolve(String.join("/", segments));
		String body = rewriteHrefs(renderer.render(document), outDir, targets);
		body = linkify(body, outDir, targets);
		body = mermaidize(body);
		body = insertToc(body, !frontmatter.isPresent());
		final boolean hasMermaid = body.contains("class=\"mermaid\"");
		String title = frontmatter.title;
		if (title == null || title.isBlank()) {
			title = title(markdownBody);
		}
		if (title == null || title.isBlank()) {
			title = src.getFileName().toString();
		}
		if (frontmatter.isPresent()) {
			body = okfHeader(title, frontmatter.description) + body;
		}
		write(out, page(title, body, segments, hasMermaid));
	}

	private String linkify(final String body, final Path outDir, final List<Targets> targets) {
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

	private static String mermaidize(final String body) {
		final Matcher matcher = MERMAID.matcher(body);
		final StringBuffer result = new StringBuffer();
		while (matcher.find()) {
			matcher.appendReplacement(result,
				Matcher.quoteReplacement("<pre class=\"mermaid\">" + matcher.group(1) + "</pre>"));
		}
		matcher.appendTail(result);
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
				final String label = title != null ? escape(title) : token;
				matcher.appendReplacement(result,
					Matcher.quoteReplacement("<a href=\"" + href + "\">" + label + "</a>"));
			}
		}
		matcher.appendTail(result);
		return result.toString();
	}

	private static String rewriteHrefs(final String html, final Path outDir, final List<Targets> targets) {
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

	private static String title(final String markdown) {
		for (final String line : markdown.split("\n", -1)) {
			final String trimmed = line.trim();
			if (trimmed.matches("^#{1,6}\\s+.+")) {
				return trimmed.replaceFirst("^#{1,6}\\s+", "")
					.replace("`", "").replace("*", "").replace("_", "")
					.replace("[", "").replace("]", "").trim();
			}
		}
		return "";
	}

	private static String okfHeader(final String title, final String description) {
		final StringBuilder result = new StringBuilder();
		result.append("<header class=\"okf\">\n");
		result.append("<h1 class=\"okf-title\">").append(escape(title)).append("</h1>\n");
		if (description != null && !description.isBlank()) {
			result.append("<p class=\"okf-description\">").append(escape(description)).append("</p>\n");
		}
		result.append("</header>\n");
		return result.toString();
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

	private static String documentTitle(final Path path) throws IOException {
		final String markdown = Files.readString(path, StandardCharsets.UTF_8);
		final String frontmatterTitle = parseFrontmatter(markdown).title;
		if (frontmatterTitle != null && !frontmatterTitle.isBlank()) {
			return frontmatterTitle;
		}
		final String headingTitle = title(markdown);
		return headingTitle.isBlank() ? null : headingTitle;
	}

	private static Frontmatter parseFrontmatter(final String markdown) {
		if (!markdown.startsWith("---\n")) {
			return Frontmatter.none();
		}
		final int closing = markdown.indexOf("\n---\n", 4);
		if (closing < 0) {
			return Frontmatter.none();
		}

		final Frontmatter frontmatter = new Frontmatter();
		frontmatter.present = true;
		frontmatter.bodyStart = closing + 5;
		for (final String line : markdown.substring(4, closing).split("\n", -1)) {
			final int colon = line.indexOf(':');
			if (colon < 0) {
				continue;
			}
			final String key = line.substring(0, colon).trim();
			final String value = unquote(line.substring(colon + 1).trim());
			switch (key) {
			case "type" -> frontmatter.type = value;
			case "title" -> frontmatter.title = value;
			case "description" -> frontmatter.description = value;
			case "okf_version" -> frontmatter.okfVersion = value;
			case "license" -> frontmatter.license = value;
			default -> {
				// Extension keys are legal in OKF; consumers preserve them.
			}
			}
		}
		return frontmatter;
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

	private static final class Frontmatter {
		private boolean present;
		private int bodyStart;
		private String type;
		private String title;
		private String description;
		private String okfVersion;
		private String license;

		private static Frontmatter none() {
			return new Frontmatter();
		}

		private boolean isPresent() {
			return present;
		}
	}

	private static String insertToc(final String body, final boolean titleInBody) {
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
			heading.id = uniqueId(slugify(plainText(heading.innerHtml)), usedIds);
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
				.append(escape(plainText(child.heading.innerHtml))).append("</a>\n");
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

	private static String plainText(final String html) {
		return decodeEntities(html.replaceAll("<[^>]*>", "")).trim();
	}

	private static String decodeEntities(final String text) {
		return text
			.replace("&amp;", "&")
			.replace("&lt;", "<")
			.replace("&gt;", ">")
			.replace("&quot;", "\"")
			.replace("&#39;", "'")
			.replace("&apos;", "'")
			.replace("&nbsp;", " ");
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

	private String rootPage(final boolean wikiPresent) {
		final StringBuilder body = new StringBuilder();
		body.append("<h1>Macchiato — Knowledge</h1>\n");
		body.append("<p>Exported knowledge bases for the two sub-projects.</p>\n<ul>\n");
		body.append("<li><a href=\"Macchiato/index.html\">Macchiato</a> — MIDI filter/processor</li>\n");
		body.append("<li><a href=\"Macchiato-gui/index.html\">Macchiato-gui</a> — Swing score editor</li>\n");
		if (wikiPresent) {
			body.append("<li><a href=\"wiki/index.html\">Wiki</a> — Macchiato DSL reference</li>\n");
		}
		body.append("</ul>\n");
		return page("Macchiato — Knowledge", body.toString(), List.of(), false);
	}

	private String listingPage(final List<String> segments, final List<Path> children) throws IOException {
		final String dirName = segments.isEmpty() ? "Home" : segments.get(segments.size() - 1);
		final StringBuilder body = new StringBuilder();
		body.append("<h1>").append(escape(dirName)).append("</h1>\n<ul>\n");
		for (final Path child : children) {
			final String name = child.getFileName().toString();
			if (Files.isDirectory(child)) {
				body.append("<li><a href=\"").append(escape(name)).append("/index.html\">")
					.append(escape(name)).append("/</a></li>\n");
			} else if (name.endsWith(".md") && !name.equals("_index.md")) {
				final String link = name.substring(0, name.length() - 3) + ".html";
				final String title = documentTitle(child);
				final String label = title != null ? title : name.substring(0, name.length() - 3);
				body.append("<li><a href=\"").append(escape(link)).append("\">")
					.append(escape(label)).append("</a></li>\n");
			}
		}
		body.append("</ul>\n");
		return page(dirName, body.toString(), segments, false);
	}

	private String page(final String title, final String body, final List<String> segments, final boolean mermaid) {
		final StringBuilder result = new StringBuilder();
		result.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n");
		result.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n");
		result.append("<title>").append(escape(title)).append("</title>\n");
		result.append("<style>").append(CSS).append("</style>\n</head>\n<body>\n");
		result.append(breadcrumb(segments)).append('\n');
		result.append(body).append('\n');
		result.append("<div class=\"foot\">Generated by <code>bin/export_doc.sh</code> — do not edit.</div>\n");
		if (mermaid) {
			final String assets = "../".repeat(segments.size()) + "assets/mermaid.min.js";
			result.append("<script src=\"").append(assets).append("\"></script>\n");
			result.append("<script>mermaid.initialize({ startOnLoad: true, theme: 'neutral', securityLevel: 'loose' });</script>\n");
		}
		result.append("</body>\n</html>\n");
		return result.toString();
	}

	private String breadcrumb(final List<String> segments) {
		final int depth = segments.size();
		final StringBuilder result = new StringBuilder();
		result.append("<nav class=\"crumb\"><a href=\"");
		result.append("../".repeat(depth));
		result.append("index.html\">Home</a>");
		for (int i = 0; i < depth; i++) {
			result.append(" / ");
			if (i == depth - 1) {
				result.append(escape(segments.get(i)));
			} else {
				result.append("<a href=\"").append("../".repeat(depth - 1 - i)).append("index.html\">");
				result.append(escape(segments.get(i))).append("</a>");
			}
		}
		result.append("</nav>\n");
		return result.toString();
	}

	private List<String> segments(final Path out) {
		final Path relative = outRoot.relativize(out);
		final List<String> result = new ArrayList<>();
		for (final Path part : relative) {
			result.add(part.toString());
		}
		return result;
	}

	private static String escape(final String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}

	private static void write(final Path out, final String content) throws IOException {
		Files.createDirectories(out.getParent());
		Files.writeString(out, content, StandardCharsets.UTF_8);
	}

	private static void delete(final Path path) throws IOException {
		if (!Files.exists(path)) {
			return;
		}
		try (final var walk = Files.walk(path)) {
			walk.sorted(Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.delete(p);
				} catch (final IOException e) {
					throw new UncheckedIOException(e);
				}
			});
		}
	}

	private static final class Targets {
		private final Path root;
		private final Map<String, String> byPath = new HashMap<>();
		private final Map<String, String> byName = new HashMap<>();
		private final Map<String, String> titles = new HashMap<>();
		private final Map<String, String> nameTitles = new HashMap<>();

		private Targets(final Path root) {
			this.root = root;
		}
	}

}
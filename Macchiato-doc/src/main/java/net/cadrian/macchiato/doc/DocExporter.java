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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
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
	private static final Set<String> WIKI_SPECIAL_FILES = Set.of("_Sidebar.md", "_Footer.md");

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
		final LinkResolver.Targets wiki = wikiPresent ? buildTargets(wikiSrc, outRoot.resolve("wiki")) : null;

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

	private static List<LinkResolver.Targets> resolveTargets(final LinkResolver.Targets primary,
			final LinkResolver.Targets wiki) {
		return wiki == null ? List.of(primary) : List.of(primary, wiki);
	}

	private LinkResolver.Targets buildTargets(final Path srcRoot, final Path outRoot) throws IOException {
		final List<String[]> files = new ArrayList<>();
		collectFiles(srcRoot, srcRoot, files);

		final LinkResolver.Targets targets = new LinkResolver.Targets(outRoot);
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
					if (name.endsWith(".md") && !isWikiSpecialFile(file)) {
						final String rel = srcRoot.relativize(file).toString().replace('\\', '/');
						final String html = rel.endsWith("_index.md")
								? rel.substring(0, rel.length() - "_index.md".length()) + "index.html"
								: rel.substring(0, rel.length() - 3) + ".html";
						out.add(new String[] { rel, html });
					}
				}
			}
		}
	}

	private static final Pattern PLAN_DATE = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2})-.*$");

	private static List<Path> orderChildren(final Path dir, final List<Path> children) {
		if (!isPlanListingDirectory(dir)) {
			return children;
		}
		return children.stream().sorted((a, b) -> {
			final boolean aDir = Files.isDirectory(a);
			final boolean bDir = Files.isDirectory(b);
			if (aDir != bDir) {
				return aDir ? -1 : 1;
			}
			final String aDate = planDate(a);
			final String bDate = planDate(b);
			if (aDate != null && bDate != null) {
				final int byDate = bDate.compareTo(aDate);
				if (byDate != 0) {
					return byDate;
				}
			} else if (aDate != null) {
				return -1;
			} else if (bDate != null) {
				return 1;
			}
			return a.getFileName().toString().compareTo(b.getFileName().toString());
		}).toList();
	}

	private static boolean isPlansRootDirectory(final Path dir) {
		return "plans".equals(dir.getFileName().toString());
	}

	private static boolean isPlansRootSegments(final List<String> segments) {
		return !segments.isEmpty() && "plans".equals(segments.get(segments.size() - 1));
	}

	private static boolean isPlanListingDirectory(final Path dir) {
		final Path parent = dir.getParent();
		final String name = dir.getFileName().toString();
		return parent != null && "plans".equals(parent.getFileName().toString())
				&& ("active".equals(name) || "completed".equals(name));
	}

	private static boolean isPlanListingSegments(final List<String> segments) {
		final int n = segments.size();
		return n >= 2 && "plans".equals(segments.get(n - 2))
				&& ("active".equals(segments.get(n - 1)) || "completed".equals(segments.get(n - 1)));
	}

	private static String planDate(final Path path) {
		final Matcher matcher = PLAN_DATE.matcher(path.getFileName().toString());
		return matcher.matches() ? matcher.group(1) : null;
	}

	private static boolean hidden(final Path path) {
		return path.getFileName().toString().startsWith(".");
	}

	private static boolean isWikiSpecialFile(final Path path) {
		return WIKI_SPECIAL_FILES.contains(path.getFileName().toString());
	}

	private static String basename(final String rel) {
		return rel.substring(rel.lastIndexOf('/') + 1);
	}

	private void exportTree(final Path src, final Path out, final List<LinkResolver.Targets> targets) throws IOException {
		Files.createDirectories(out);
		final List<Path> children;
		try (final var stream = Files.list(src)) {
			children = orderChildren(src, stream
				.filter(p -> !hidden(p))
				.filter(p -> !isWikiSpecialFile(p))
				.sorted(Comparator.comparing(p -> p.getFileName().toString())).toList());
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

		if (isPlansRootDirectory(src) && children.stream()
				.noneMatch(child -> Files.isDirectory(child)
						&& "active".equals(child.getFileName().toString()))) {
			final List<String> activeSegments = new ArrayList<>(segments);
			activeSegments.add("active");
			final Path activeOut = out.resolve("active");
			Files.createDirectories(activeOut);
			write(activeOut.resolve("index.html"), listingPage(activeSegments, List.of()));
		}
	}

	private void convert(final Path src, final Path out, final List<String> segments,
			final List<LinkResolver.Targets> targets) throws IOException {
		final String markdown = Files.readString(src, StandardCharsets.UTF_8);
		final FrontmatterParser.Frontmatter frontmatter = FrontmatterParser.parse(markdown);
		final String markdownBody = markdown.substring(frontmatter.bodyStart());
		final Node document = parser.parse(markdownBody);
		final Path outDir = outRoot.resolve(String.join("/", segments));
		String body = LinkResolver.rewriteHrefs(renderer.render(document), outDir, targets);
		body = LinkResolver.linkify(body, outDir, targets);
		body = MermaidTransformer.transform(body);
		body = TocBuilder.insertToc(body, !frontmatter.present());
		final boolean hasMermaid = body.contains("class=\"mermaid\"");
		String title = frontmatter.title();
		if (title == null || title.isBlank()) {
			title = title(markdownBody);
		}
		if (title == null || title.isBlank()) {
			title = src.getFileName().toString();
		}
		if (frontmatter.present()) {
			body = PageTemplate.okfHeader(title, frontmatter.description()) + body;
		}
		write(out, PageTemplate.page(title, body, segments, hasMermaid));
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

	private static String documentTitle(final Path path) throws IOException {
		final String markdown = Files.readString(path, StandardCharsets.UTF_8);
		final String frontmatterTitle = FrontmatterParser.parse(markdown).title();
		if (frontmatterTitle != null && !frontmatterTitle.isBlank()) {
			return frontmatterTitle;
		}
		final String headingTitle = title(markdown);
		return headingTitle.isBlank() ? null : headingTitle;
	}

	private String rootPage(final boolean wikiPresent) {
		final StringBuilder body = new StringBuilder();
		body.append("<h1>Macchiato — Knowledge</h1>\n");
		body.append("<p>Exported knowledge bases for the two sub-projects.</p>\n<ul>\n");
		body.append("<li><a href=\"Macchiato/index.html\">Macchiato</a> — MIDI filter/processor</li>\n");
		body.append("<li><a href=\"Macchiato-gui/index.html\">Macchiato-gui</a> — Swing score editor</li>\n");
		if (wikiPresent) {
			body.append("<li><a href=\"wiki/index.html\">Wiki</a> — User guides and Macchiato DSL reference</li>\n");
		}
		body.append("</ul>\n");
		return PageTemplate.page("Macchiato — Knowledge", body.toString(), List.of(), false);
	}

	private String listingPage(final List<String> segments, final List<Path> children) throws IOException {
		final String dirName = segments.isEmpty() ? "Home" : segments.get(segments.size() - 1);
		final boolean planListing = isPlanListingSegments(segments);
		final StringBuilder body = new StringBuilder();
		body.append("<h1>").append(HtmlSupport.escape(dirName)).append("</h1>\n");
		if (planListing) {
			body.append("<p>Ordered newest first by date.</p>\n");
		}
		body.append("<ul>\n");
		if (isPlansRootSegments(segments) && children.stream()
				.noneMatch(child -> Files.isDirectory(child)
						&& "active".equals(child.getFileName().toString()))) {
			body.append("<li><a href=\"active/index.html\">active/</a></li>\n");
		}
		for (final Path child : children) {
			final String name = child.getFileName().toString();
			if (Files.isDirectory(child)) {
				body.append("<li><a href=\"").append(HtmlSupport.escape(name)).append("/index.html\">")
					.append(HtmlSupport.escape(name)).append("/</a></li>\n");
			} else if (name.endsWith(".md") && !name.equals("_index.md")) {
				final String link = name.substring(0, name.length() - 3) + ".html";
				final String title = documentTitle(child);
				final String label = title != null ? title : name.substring(0, name.length() - 3);
				body.append("<li>");
				if (planListing) {
					final String date = planDate(child);
					if (date != null) {
						body.append("<time datetime=\"").append(date).append("\">").append(date)
							.append("</time> — ");
					}
				}
				body.append("<a href=\"").append(HtmlSupport.escape(link)).append("\">")
					.append(HtmlSupport.escape(label)).append("</a></li>\n");
			}
		}
		body.append("</ul>\n");
		return PageTemplate.page(dirName, body.toString(), segments, false);
	}

	private List<String> segments(final Path out) {
		final Path relative = outRoot.relativize(out);
		final List<String> result = new ArrayList<>();
		for (final Path part : relative) {
			result.add(part.toString());
		}
		return result;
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

}

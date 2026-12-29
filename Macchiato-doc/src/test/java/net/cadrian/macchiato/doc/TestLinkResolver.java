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

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.Test;

public class TestLinkResolver {

	private static LinkResolver.Targets targets(final Path root) {
		final LinkResolver.Targets targets = new LinkResolver.Targets(root);
		targets.byPath.put("architecture/overview.md", "architecture/overview.html");
		targets.byName.put("architecture/overview.md", "architecture/overview.html");
		targets.byName.put("overview.md", "architecture/overview.html");
		targets.titles.put("architecture/overview.md", "Overview");
		targets.nameTitles.put("overview.md", "Overview");
		return targets;
	}

	@Test
	public void rewriteHrefsResolvesKnowledgePathsAndBareWikiNames() {
		final Path root = Paths.get("/tmp/docs-root");
		final Path outDir = root.resolve("Macchiato-gui").resolve("architecture");
		final LinkResolver.Targets targets = targets(root);
		final String html = "<a href=\"knowledge/architecture/overview.md\">x</a>"
				+ "<a href=\"overview\">bare</a>"
				+ "<a href=\"https://example.com/page.md\">external</a>";
		final String result = LinkResolver.rewriteHrefs(html, outDir, List.of(targets));
		assertEquals("<a href=\"../../architecture/overview.html\">x</a>"
				+ "<a href=\"../../architecture/overview.html\">bare</a>"
				+ "<a href=\"https://example.com/page.md\">external</a>", result);
	}

	@Test
	public void linkifyUsesTitlesAndSkipsPreBlocks() {
		final Path root = Paths.get("/tmp/docs-root");
		final Path outDir = root.resolve("Macchiato-gui");
		final LinkResolver.Targets targets = targets(root);
		final String html = "<p>See architecture/overview.md for details.</p>"
				+ "<pre><code>architecture/overview.md</code></pre>"
				+ "<p>Unknown missing.md stays plain.</p>";
		final String result = LinkResolver.linkify(html, outDir, List.of(targets));
		assertEquals("<p>See <a href=\"../architecture/overview.html\">Overview</a> for details.</p>"
				+ "<pre><code>architecture/overview.md</code></pre>"
				+ "<p>Unknown missing.md stays plain.</p>", result);
	}

}

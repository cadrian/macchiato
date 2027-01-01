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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class TestDocExporter {

	@Rule
	public final TemporaryFolder temporaryFolder = new TemporaryFolder();

	@Test
	public void exportsWikiPagesWithoutSidebarOrFooterAndResolvesLinks() throws IOException {
		final Path repoRoot = temporaryFolder.newFolder("macchiato").toPath();
		final Path wikiRoot = temporaryFolder.newFolder("macchiato.wiki").toPath();
		final Path knowledge = repoRoot.resolve("Macchiato").resolve("knowledge");
		Files.createDirectories(knowledge);

		write(wikiRoot.resolve("Home.md"), "# Home\n\nSee [Page](Page) and [Macchiato usage](Macchiato-Usage).\n");
		write(wikiRoot.resolve("Page.md"), "# Page\n\nBack to [Home](Home).\n");
		write(wikiRoot.resolve("Macchiato-Usage.md"), "# Usage\n\nUsage details.\n");
		write(wikiRoot.resolve("_Sidebar.md"), "* [Home](Home)\n");
		write(wikiRoot.resolve("_Footer.md"), "Footer text\n");
		write(knowledge.resolve("overview.md"),
				"# Overview\n\nSee [Macchiato usage](Macchiato-Usage.md) and the [log](log/_index.md).\n");
		Files.createDirectories(knowledge.resolve("log"));
		write(knowledge.resolve("log/_index.md"), "# Investigation Log\n\nLog index.\n");

		DocExporter.main(new String[] { repoRoot.toString() });

		final Path out = repoRoot.resolve("docs").resolve("html");
		final Path wikiOut = out.resolve("wiki");
		assertTrue(Files.isRegularFile(wikiOut.resolve("Home.html")));
		assertTrue(Files.isRegularFile(wikiOut.resolve("Page.html")));
		assertTrue(Files.isRegularFile(wikiOut.resolve("Macchiato-Usage.html")));
		assertFalse(Files.exists(wikiOut.resolve("_Sidebar.html")));
		assertFalse(Files.exists(wikiOut.resolve("_Footer.html")));

		final String listing = Files.readString(wikiOut.resolve("index.html"), StandardCharsets.UTF_8);
		assertTrue(listing.contains("Home.html"));
		assertTrue(listing.contains("Page.html"));
		assertTrue(listing.contains("Macchiato-Usage.html"));
		assertFalse(listing.contains("_Sidebar"));
		assertFalse(listing.contains("_Footer"));

		final String home = Files.readString(wikiOut.resolve("Home.html"), StandardCharsets.UTF_8);
		assertTrue(home.contains("href=\"Page.html\""));
		assertTrue(home.contains("href=\"Macchiato-Usage.html\""));

		final String page = Files.readString(wikiOut.resolve("Page.html"), StandardCharsets.UTF_8);
		assertTrue(page.contains("href=\"Home.html\""));

		final String knowledgePage = Files.readString(out.resolve("Macchiato/overview.html"),
				StandardCharsets.UTF_8);
		assertTrue(knowledgePage.contains("href=\"../wiki/Macchiato-Usage.html\""));
		assertTrue(knowledgePage.contains("href=\"log/index.html\""));

		final String root = Files.readString(out.resolve("index.html"), StandardCharsets.UTF_8);
		assertTrue(root.contains("User guides and Macchiato DSL reference"));
	}

	private static void write(final Path path, final String content) throws IOException {
		Files.writeString(path, content, StandardCharsets.UTF_8);
	}

}

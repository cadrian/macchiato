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
package net.cadrian.macchiatogui.context;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

public class TestFileHistory {

	private static Path normalized(final String path) {
		return Paths.get(path).toAbsolutePath().normalize();
	}

	@Test
	public void addMovesFileToFrontAndDeduplicates() {
		final FileHistory history = new FileHistory();
		final Path first = Paths.get("/tmp/first.mgz");
		final Path second = Paths.get("/tmp/second.mgz");

		Assert.assertTrue(history.add(first));
		Assert.assertTrue(history.add(second));
		Assert.assertFalse(history.add(second));
		Assert.assertEquals(List.of(normalized("/tmp/second.mgz"), normalized("/tmp/first.mgz")), history.getFiles());

		Assert.assertTrue(history.add(first));
		Assert.assertEquals(List.of(normalized("/tmp/first.mgz"), normalized("/tmp/second.mgz")), history.getFiles());
	}

	@Test
	public void addCapsHistorySize() {
		final FileHistory history = new FileHistory();
		for (int i = 0; i <= FileHistory.MAX_ENTRIES; i++) {
			history.add(Paths.get("/tmp/file" + i + ".mgz"));
		}

		Assert.assertEquals(FileHistory.MAX_ENTRIES, history.getFiles().size());
		Assert.assertEquals(normalized("/tmp/file" + FileHistory.MAX_ENTRIES + ".mgz"), history.getFiles().get(0));
		Assert.assertFalse(history.getFiles().contains(normalized("/tmp/file0.mgz")));
	}

	@Test
	public void removeClearsMatchingEntries() {
		final FileHistory history = new FileHistory();
		final Path first = Paths.get("/tmp/first.mgz");
		final Path second = Paths.get("/tmp/second.mgz");
		history.add(first);
		history.add(second);

		Assert.assertTrue(history.remove(List.of(first)));
		Assert.assertEquals(List.of(normalized("/tmp/second.mgz")), history.getFiles());
		Assert.assertFalse(history.remove(List.of(first)));
	}

	@Test
	public void clearEmptiesHistory() {
		final FileHistory history = new FileHistory();
		Assert.assertFalse(history.clear());
		history.add(Paths.get("/tmp/first.mgz"));

		Assert.assertTrue(history.clear());
		Assert.assertTrue(history.getFiles().isEmpty());
	}

	@Test
	public void loadSkipsInvalidAndBlankEntriesAndDeduplicates() {
		final FileHistory history = new FileHistory();
		history.loadEntries(new String[] { "/tmp/first.mgz", null, "", "/tmp/first.mgz", "/tmp/second.mgz" });

		Assert.assertEquals(List.of(normalized("/tmp/first.mgz"), normalized("/tmp/second.mgz")), history.getFiles());
	}

}

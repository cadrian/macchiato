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
package net.cadrian.macchiatogui.gui.dialog;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Assert;
import org.junit.Test;

public class TestFileHistoryDialog {

	@Test
	public void formatsHistoryRowColumns() {
		final Path path = Paths.get("/home/user/scores/My.Song.NWCTXT");

		Assert.assertEquals("My.Song", FileHistoryDialog.filename(path));
		Assert.assertEquals("nwctxt", FileHistoryDialog.type(path));
		Assert.assertEquals("/home/user/scores", FileHistoryDialog.location(path));
	}

	@Test
	public void handlesFilenameWithoutExtension() {
		final Path path = Paths.get("/home/user/scores/draft");

		Assert.assertEquals("draft", FileHistoryDialog.filename(path));
		Assert.assertEquals("", FileHistoryDialog.type(path));
	}

}

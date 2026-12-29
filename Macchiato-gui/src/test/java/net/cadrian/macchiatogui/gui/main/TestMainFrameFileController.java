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
package net.cadrian.macchiatogui.gui.main;

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

public class TestMainFrameFileController {

	@Test
	public void normalizedSavePathAppendsMgzOnlyWhenMissing() {
		final Path dir = Paths.get("/tmp");
		assertEquals(dir.resolve("song.mgz"), MainFrameFileController.normalizedSavePath(dir.resolve("song").toFile()));
		assertEquals(dir.resolve("song.MGZ"),
				MainFrameFileController.normalizedSavePath(dir.resolve("song.MGZ").toFile()));
	}

}

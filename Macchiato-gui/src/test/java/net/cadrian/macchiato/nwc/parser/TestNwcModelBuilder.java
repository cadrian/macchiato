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
package net.cadrian.macchiato.nwc.parser;

import net.cadrian.macchiato.nwc.model.Editor;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.model.SongInfo;
import net.cadrian.macchiato.nwc.model.Staff;

public class TestNwcModelBuilder {

	public static void main(final String... args) {
		final String path = args[0];
		try {
			final NwcModelBuilder converter = new NwcModelBuilder(path);
			final Score score = converter.read();
			final Editor editor = score.getProperties().getEditor();
			System.out.println("activeStaff = " + editor.getActiveStaff());
			System.out.println("caretIndex = " + editor.getCaretIndex());
			System.out.println("caretPos = " + editor.getCaretPos());
			final SongInfo songInfo = score.getProperties().getSongInfo();
			System.out.println("Title: " + songInfo.getTitle());
			System.out.println("Author: " + songInfo.getAuthor());
			final int startingBar = score.getProperties().getPageSetup().getStartingBar();
			System.out.println("Staves:");
			for (int i = 0; i < score.getStaffCount(); i++) {
				final Staff staff = score.getStaff(i);
				System.out.println("  " + (i + 1) + " - " + staff.getName() + " -- " + staff.getBarCount() + " bars ("
						+ startingBar + "-" + (startingBar + staff.getBarCount() - 1) + ")");
			}
		} catch (final Exception e) {
			System.err.println("Error parsing NWC text: " + e.getMessage());
			e.printStackTrace();
		}
	}

}

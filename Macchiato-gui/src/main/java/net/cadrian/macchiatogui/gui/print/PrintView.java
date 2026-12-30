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
package net.cadrian.macchiatogui.gui.print;

import java.util.List;

import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

/**
 * Detached reader-mode view of a score's visible staves, ready for paged
 * layout and page rendering.
 */
public final class PrintView {

	private final PrintViewContext context;
	private final List<StaffEditor> staves;
	private final SongInfo songInfo;

	PrintView(final PrintViewContext context, final List<StaffEditor> staves, final SongInfo songInfo) {
		this.context = context;
		this.staves = List.copyOf(staves);
		this.songInfo = songInfo;
	}

	public PrintViewContext getContext() {
		return context;
	}

	public List<StaffEditor> getStaves() {
		return staves;
	}

	public SongInfo getSongInfo() {
		return songInfo;
	}

}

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

public record PrintPage(int physicalPageIndex, PageBox contentBox, double width, double height,
		List<PrintSystem> systems, List<PrintTextBlock> textBlocks) {

	public PrintPage {
		systems = List.copyOf(systems);
		textBlocks = List.copyOf(textBlocks);
	}

	public long startTick() {
		return systems.isEmpty() ? 0 : systems.get(0).startTick();
	}

	public long endTick() {
		return systems.isEmpty() ? 0 : systems.get(systems.size() - 1).endTick();
	}

}

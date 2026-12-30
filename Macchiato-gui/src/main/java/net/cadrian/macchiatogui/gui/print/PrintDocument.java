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

/**
 * Immutable paginated print result with cursor-tick page lookup.
 */
public final class PrintDocument {

	private final List<PrintPage> pages;

	PrintDocument(final List<PrintPage> pages) {
		this.pages = List.copyOf(pages);
	}

	public List<PrintPage> getPages() {
		return pages;
	}

	public int getPageCount() {
		return pages.size();
	}

	/**
	 * Resolve a score tick to the page containing it. Ticks before the document
	 * clamp to the first page; ticks at or beyond the final system end clamp to the
	 * last page. At a system boundary the following system's page wins.
	 */
	public PrintPage findPageForTick(final long tick) {
		if (pages.isEmpty()) {
			return null;
		}
		final PrintPage firstPage = pages.get(0);
		if (tick < firstPage.startTick()) {
			return firstPage;
		}
		for (final PrintPage page : pages) {
			for (final PrintSystem system : page.systems()) {
				if (tick >= system.startTick() && tick < system.endTick()) {
					return page;
				}
			}
		}
		return pages.get(pages.size() - 1);
	}

}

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

import java.util.function.BooleanSupplier;

/**
 * Cancellable pagination pipeline over a detached snapshot view.
 */
public final class PrintDocumentPaginator {

	private PrintDocumentPaginator() {
		// utility class
	}

	public static PrintDocument paginate(final PrintView view, final PrintSettings settings,
			final BooleanSupplier cancelled) {
		if (cancelled.getAsBoolean()) {
			return null;
		}
		final MeasureIndex measureIndex = MeasureIndex.build(view);
		if (cancelled.getAsBoolean()) {
			return null;
		}
		final PagedScoreLayout.Result paged = PagedScoreLayout.layout(view, measureIndex, settings);
		if (cancelled.getAsBoolean()) {
			return null;
		}
		return PageComposer.compose(view, settings, paged);
	}

}

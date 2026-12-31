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
package net.cadrian.macchiatogui.gui.editor;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import net.cadrian.macchiatogui.gui.editor.element.SlurTieArc;

/**
 * Simple data context during a single draw phase. Not kept after draw.
 */
public class ScoreDrawContext {

	private final Map<Object, Object> ctx = new HashMap<>();
	private Predicate<SlurTieArc> arcFilter;
	private PageRenderContext pageRenderContext;

	@SuppressWarnings("unchecked")
	public <S, T> T set(final S s, final T t) {
		return (T) ctx.put(s, t);
	}

	@SuppressWarnings("unchecked")
	public <S, T> T get(final S s) {
		return (T) ctx.get(s);
	}

	public void setArcFilter(final Predicate<SlurTieArc> arcFilter) {
		this.arcFilter = arcFilter;
	}

	public PageRenderContext getPageRenderContext() {
		return pageRenderContext;
	}

	public void setPageRenderContext(final PageRenderContext pageRenderContext) {
		this.pageRenderContext = pageRenderContext;
	}

	public boolean shouldDrawArc(final SlurTieArc arc) {
		return arcFilter == null || arcFilter.test(arc);
	}

}

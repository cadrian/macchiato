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

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TestMermaidTransformer {

	@Test
	public void convertsMermaidCodeBlockToContainer() {
		final String html = "<p>Diagram:</p>\n<pre><code class=\"language-mermaid\">flowchart TD\nA --&gt; B\n"
				+ "</code></pre>\n";
		final String result = MermaidTransformer.transform(html);
		assertEquals("<p>Diagram:</p>\n<div class=\"mermaid\">\nflowchart TD\nA --&gt; B\n\n</div>\n", result);
	}

	@Test
	public void convertsEveryMermaidBlockAndLeavesOtherCodeUntouched() {
		final String html = "<pre><code class=\"language-java\">int x;</code></pre>\n"
				+ "<pre><code class=\"language-mermaid\">graph LR\nX --&gt; Y</code></pre>\n"
				+ "<pre><code class=\"language-mermaid\">sequenceDiagram\nA-&gt;&gt;B: hi</code></pre>";
		final String result = MermaidTransformer.transform(html);
		assertEquals("<pre><code class=\"language-java\">int x;</code></pre>\n"
				+ "<div class=\"mermaid\">\ngraph LR\nX --&gt; Y\n</div>\n"
				+ "<div class=\"mermaid\">\nsequenceDiagram\nA-&gt;&gt;B: hi\n</div>", result);
	}

}

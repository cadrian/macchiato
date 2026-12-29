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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces fenced Mermaid code blocks in rendered HTML with Mermaid container
 * elements.
 */
final class MermaidTransformer {

	private static final Pattern MERMAID = Pattern.compile(
			"<pre[^>]*><code[^>]*class=\"[^\"]*\\bmermaid\\b[^\"]*\"[^>]*>(.*?)</code></pre>",
			Pattern.DOTALL);

	private MermaidTransformer() {
	}

	static String transform(final String body) {
		final Matcher matcher = MERMAID.matcher(body);
		final StringBuffer result = new StringBuffer();
		while (matcher.find()) {
			matcher.appendReplacement(result,
				Matcher.quoteReplacement("<div class=\"mermaid\">\n" + matcher.group(1) + "\n</div>"));
		}
		matcher.appendTail(result);
		return result.toString();
	}

}

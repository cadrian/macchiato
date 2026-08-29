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
package net.cadrian.macchiatogui.nwc.parser;

import java.util.Map;
import java.util.TreeMap;

public class TestNwcTextParser {

	public static void main(final String... args) {
		final String path = args[0];
		try {
			final NwcTextParser parser = new NwcTextParser(path);
			final NwcText nwcText = parser.parse();
			final Map<String, Integer> counters = new TreeMap<>();
			System.out.println();
			System.out.println(nwcText.getHeader());
			for (int i = 0; i < nwcText.size(); i++) {
				final NwcTextElement element = nwcText.get(i);
				// System.out.println("Element " + i + ": " + element);
				counters.merge(element.getElementType(), 1, Integer::sum);
			}
			System.out.println();
			System.out.println("Element counters:");
			for (final Map.Entry<String, Integer> entry : counters.entrySet()) {
				System.out.println("  - " + entry.getKey() + ": " + entry.getValue());
			}
		} catch (final Exception e) {
			System.err.println("Error parsing NWC text: " + e.getMessage());
			e.printStackTrace();
		}
	}

}

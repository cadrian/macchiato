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
package net.cadrian.macchiatogui.nwc.model;

import java.util.HashMap;
import java.util.Map;

public enum DynamicVarianceStyle {

	CRESCENDO("Crescendo", "cresc.", true),
	DECRESCENDO("Decrescendo", "decresc", true),
	DIMINUENDO("Diminuendo", "dim.", true),
	RINFORZANDO("Rinforzando", "rfz", false),
	SFORZANDO("Sforzando", "sfz", false);

	private final String label;
	private final String shortLabel;
	private final boolean midiRamp;

	private static final Map<String, DynamicVarianceStyle> MAP = new HashMap<>();
	static {
		for (final DynamicVarianceStyle value : values()) {
			MAP.put(value.label.toLowerCase(), value);
			MAP.put(value.name().toLowerCase(), value);
		}
	}

	DynamicVarianceStyle(final String label, final String shortLabel, final boolean midiRamp) {
		this.label = label;
		this.shortLabel = shortLabel;
		this.midiRamp = midiRamp;
	}

	public static DynamicVarianceStyle of(final String value) {
		return value == null ? null : MAP.get(value.toLowerCase());
	}

	public String getLabel() {
		return label;
	}

	public String getShortLabel() {
		return shortLabel;
	}

	public boolean isMidiRamp() {
		return midiRamp;
	}

	@Override
	public String toString() {
		return label;
	}

}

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
import java.util.Locale;
import java.util.Map;

public enum TempoVarianceStyle {

	BREATH_MARK("Breath Mark", "breath", true, false), CAESURA("Caesura", "caesura", true, false),
	FERMATA("Fermata", "fermata", true, false), ACCELERANDO("Accelerando", "accel.", false, true),
	ALLARGANDO("Allargando", "allarg.", false, true), RALLENTANDO("Rallentando", "rall.", false, true),
	RITARDANDO("Ritardando", "rit.", false, true), RITENUTO("Ritenuto", "riten.", false, true),
	RUBATO("Rubato", "rubato", false, true);

	private final String label;
	private final String shortLabel;
	private final boolean pauseStyle;
	private final boolean midiRamp;
	private static final Map<String, TempoVarianceStyle> MAP = new HashMap<>();
	static {
		for (final TempoVarianceStyle value : values()) {
			MAP.put(normalize(value.label), value);
			MAP.put(normalize(value.name()), value);
			MAP.put(normalize(value.shortLabel), value);
		}
	}

	private static String normalize(final String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ENGLISH);
	}

	TempoVarianceStyle(final String label, final String shortLabel, final boolean pauseStyle, final boolean midiRamp) {
		this.label = label;
		this.shortLabel = shortLabel;
		this.pauseStyle = pauseStyle;
		this.midiRamp = midiRamp;
	}

	public static TempoVarianceStyle of(final String value) {
		return MAP.get(normalize(value));
	}

	public String getLabel() {
		return label;
	}

	public String getShortLabel() {
		return shortLabel;
	}

	public boolean isPauseStyle() {
		return pauseStyle;
	}

	public boolean isMidiRamp() {
		return midiRamp;
	}

	@Override
	public String toString() {
		return label;
	}

}

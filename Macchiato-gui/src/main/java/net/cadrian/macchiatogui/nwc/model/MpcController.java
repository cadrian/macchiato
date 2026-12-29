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

public enum MpcController {

	TEMPO("Tempo", "tempo", "tempo", -1, false),
	VOLUME("Volume", "vol", "volume", 7, false),
	STEREO_PAN("Stereo Pan", "pan", "stereo pan", 10, false),
	BREATH_CONTROL("Breath Control", "breath", "breath control", 2, false),
	PITCH_BEND("Pitch Bend", "bend", "pitch bend", -1, true),
	MODULATION_WHEEL("Modulation Wheel", "mod", "modulation wheel", 1, false),
	FOOT_CONTROLLER("Foot Controller", "foot", "foot controller", 4, false),
	PORTAMENTO_TIME("Portamento Time", "porta", "portamento time", 5, false),
	DATA_ENTRY_MSB("Data Entry MSB", "data", "data entry msb", 6, false),
	BALANCE("Balance", "bal", "balance", 8, false),
	EXPRESSION("Expression", "expr", "expression", 11, false),
	EFFECT_CONTROLLER_1("Effect Controller 1", "fx1", "effect controller 1", 12, false),
	EFFECT_CONTROLLER_2("Effect Controller 2", "fx2", "effect controller 2", 13, false),
	REVERB_DEPTH("Effects (Reverb) Depth", "reverb", "effects (reverb) depth", 91, false),
	TREMOLO_DEPTH("Tremolo Depth", "trem", "tremolo depth", 92, false),
	CHORUS_DEPTH("Chorus Depth", "chorus", "chorus depth", 93, false),
	CELESTE_DETUNE_DEPTH("Celeste Detune Depth", "celeste", "celeste detune depth", 94, false),
	PHASER_DEPTH("Phaser Depth", "phaser", "phaser depth", 95, false);

	private final String label;
	private final String shortCode;
	private final String nwcValue;
	private final int controller;
	private final boolean pitchBend;
	private static final Map<String, MpcController> MAP = new HashMap<>();
	static {
		for (final MpcController value : values()) {
			MAP.put(normalize(value.label), value);
			MAP.put(normalize(value.shortCode), value);
			MAP.put(normalize(value.nwcValue), value);
			MAP.put(normalize(value.name()), value);
		}
	}

	private static String normalize(final String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ENGLISH);
	}

	MpcController(final String label, final String shortCode, final String nwcValue, final int controller,
			final boolean pitchBend) {
		this.label = label;
		this.shortCode = shortCode;
		this.nwcValue = nwcValue;
		this.controller = controller;
		this.pitchBend = pitchBend;
	}

	public static MpcController of(final String value) {
		return MAP.get(normalize(value));
	}

	public String getLabel() {
		return label;
	}

	public String getShortCode() {
		return shortCode;
	}

	public String getNwcValue() {
		return nwcValue;
	}

	public int getController() {
		return controller;
	}

	public boolean isTempo() {
		return this == TEMPO;
	}

	public boolean isPitchBend() {
		return pitchBend;
	}

	public boolean isControlChange() {
		return !isTempo() && !isPitchBend();
	}

	@Override
	public String toString() {
		return label;
	}

}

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

public enum NoteheadShape {

	STANDARD("Standard", 'S'), X("X", 'X'), HARMONIC("Harmonic (Open Diamond)", 'H'),
	BLANK("Blank Space", 'B'), NON_PITCHED("Non-pitched", 'N'), DIAMOND("Diamond", 'D'),
	DO("Shape 1 do", '1'), RE("Shape 2 re", '2'), MI("Shape 3 mi", '3'), FA("Shape 4 fa", '4'),
	FA_ALT("Shape 4 fa (alt)", 'L'), SO("Shape 5 so", '5'), LA("Shape 6 la", '6'), TI("Shape 7 ti", '7');

	private static final Map<String, NoteheadShape> MAP = new HashMap<>();
	static {
		for (final NoteheadShape shape : values()) {
			MAP.put(shape.name().toLowerCase(), shape);
			MAP.put(shape.label.toLowerCase(), shape);
			MAP.put(shape.label.replace(" ", "").toLowerCase(), shape);
			if (shape.label.startsWith("Shape ")) {
				final int end = shape.label.indexOf(' ', "Shape ".length());
				if (end > 0) {
					final String number = shape.label.substring("Shape ".length(), end);
					MAP.putIfAbsent("shape " + number, shape);
					MAP.putIfAbsent("shape" + number, shape);
				}
			}
		}
		MAP.put("normal", STANDARD);
		MAP.put("cross", X);
		MAP.put("none", BLANK);
		MAP.put("space", BLANK);
		MAP.put("open diamond", HARMONIC);
		MAP.put("opendiamond", HARMONIC);
		MAP.put("nonpitched", NON_PITCHED);
		MAP.put("fa (alt)", FA_ALT);
	}

	private final String label;
	private final char mnemonic;

	NoteheadShape(final String label, final char mnemonic) {
		this.label = label;
		this.mnemonic = mnemonic;
	}

	public String getLabel() {
		return label;
	}

	public char getMnemonic() {
		return mnemonic;
	}

	public static NoteheadShape of(final String value) {
		if (value == null) {
			return null;
		}
		return MAP.get(value.trim().toLowerCase());
	}

	@Override
	public String toString() {
		return label;
	}

}

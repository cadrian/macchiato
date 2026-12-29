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
package net.cadrian.macchiatogui.midi.player;

import java.util.Objects;

final class AutomationTarget {

	enum Kind {
		NOTE_VELOCITY, CONTROL_CHANGE, TEMPO, PITCH_BEND
	}

	static final AutomationTarget NOTE_VELOCITY = new AutomationTarget(Kind.NOTE_VELOCITY, -1);
	static final AutomationTarget TEMPO = new AutomationTarget(Kind.TEMPO, -1);
	static final AutomationTarget PITCH_BEND = new AutomationTarget(Kind.PITCH_BEND, -1);

	private final Kind kind;
	private final int controller;

	private AutomationTarget(final Kind kind, final int controller) {
		this.kind = kind;
		this.controller = controller;
	}

	static AutomationTarget controlChange(final int controller) {
		if (controller < 0 || controller > 127) {
			throw new IllegalArgumentException("invalid controller: " + controller);
		}
		return new AutomationTarget(Kind.CONTROL_CHANGE, controller);
	}

	Kind getKind() {
		return kind;
	}

	int getController() {
		return controller;
	}

	@Override
	public int hashCode() {
		return Objects.hash(kind, controller);
	}

	@Override
	public boolean equals(final Object obj) {
		return obj instanceof final AutomationTarget other && kind == other.kind && controller == other.controller;
	}

	@Override
	public String toString() {
		return kind == Kind.CONTROL_CHANGE ? "CONTROL_CHANGE(" + controller + ")" : kind.name();
	}

}

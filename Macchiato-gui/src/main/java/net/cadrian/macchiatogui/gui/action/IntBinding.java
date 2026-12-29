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
package net.cadrian.macchiatogui.gui.action;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Typed binding between an action's integer state getter and update callback.
 */
public record IntBinding(IntSupplier current, IntConsumer onUpdate) {

	public boolean canUpdate() {
		return current != null && onUpdate != null;
	}

	public int get() {
		return current.getAsInt();
	}

	public void set(final int value) {
		onUpdate.accept(value);
	}

}

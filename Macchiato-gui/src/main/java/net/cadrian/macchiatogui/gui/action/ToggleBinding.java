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

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Typed binding between an action's selected state getter and its toggle
 * callback.
 */
public record ToggleBinding(BooleanSupplier selected, Consumer<Boolean> onToggle) {

	public boolean hasSupplier() {
		return selected != null;
	}

	public boolean isSelected() {
		return selected != null && selected.getAsBoolean();
	}

	public boolean canToggle() {
		return selected != null && onToggle != null;
	}

	public void setSelected(final boolean value) {
		if (onToggle != null) {
			onToggle.accept(value);
		}
	}

}

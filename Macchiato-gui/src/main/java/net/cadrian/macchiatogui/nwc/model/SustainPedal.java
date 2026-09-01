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

public class SustainPedal extends VisibleElement {

	public enum Status {
		Down, Released;

		private static Map<String, Status> MAP = new HashMap<>();
		static {
			for (final Status s : values()) {
				MAP.put(s.name(), s);
			}
		}

		public static Status of(final String value) {
			return MAP.get(value);
		}
	}

	private Status status = Status.Down;

	public SustainPedal() {
	}

	public Status getStatus() {
		return status;
	}

	public void setStatus(final Status status) {
		this.status = status;
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitSustainPedal(this);
	}

}

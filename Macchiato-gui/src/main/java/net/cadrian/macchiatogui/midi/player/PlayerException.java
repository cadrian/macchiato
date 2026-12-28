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

public class PlayerException extends Exception {

	private static final long serialVersionUID = 931832889837832182L;

	public PlayerException() {
		super();
	}

	public PlayerException(final String msg) {
		super(msg);
	}

	public PlayerException(final Throwable t) {
		super(t);
	}

	public PlayerException(final String msg, final Throwable t) {
		super(msg, t);
	}

}

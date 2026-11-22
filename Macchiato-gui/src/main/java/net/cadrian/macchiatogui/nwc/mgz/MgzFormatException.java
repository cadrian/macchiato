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
package net.cadrian.macchiatogui.nwc.mgz;

/**
 * The file is not a valid Macchiato-gui native score.
 */
public class MgzFormatException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public MgzFormatException(final String message) {
		super(message);
	}

	public MgzFormatException(final Throwable cause) {
		super(cause);
	}

	public MgzFormatException(final String message, final Throwable cause) {
		super(message, cause);
	}

}

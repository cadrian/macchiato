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
package net.cadrian.macchiato.gui.editor.layout;

public interface MusicalEvent {

	public static final long DURATION_WHOLE = 2880;
	public static final long DURATION_HALF = 1440;
	public static final long DURATION_QUARTER = 720;
	public static final long DURATION_EIGHTH = 360;
	public static final long DURATION_SIXTEENTH = 180;
	public static final long DURATION_THIRTY_SECOND = 90;
	public static final long DURATION_SIXTY_FOURTH = 45;

	long getStartTime();

	long getDuration();

	int getPosition();

	void setPosition(int position);

}

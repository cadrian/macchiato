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
package net.cadrian.macchiato.gui.editor;

/**
 * Basic interface used for correct layout
 */
public interface MusicalEvent {

	// give the values enough divisors to be useful in even rare n-uplets
	public static final long DURATION_SIXTY_FOURTH = 3 * 3 * 5 * 7;
	public static final long DURATION_THIRTY_SECOND = DURATION_SIXTY_FOURTH * 2;
	public static final long DURATION_SIXTEENTH = DURATION_THIRTY_SECOND * 2;
	public static final long DURATION_EIGHTH = DURATION_SIXTEENTH * 2;
	public static final long DURATION_QUARTER = DURATION_EIGHTH * 2;
	public static final long DURATION_HALF = DURATION_QUARTER * 2;
	public static final long DURATION_WHOLE = DURATION_HALF * 2;

	long getStartTime();

	long getDuration();

	int getPosition();

	double getPreferredWidth(double zoom);

	void setPosition(int position);

	double getAccidentalWidth(double zoom);

	int getAccidentalOffset();

	void setAccidentalOffset(int offset);

	void accept(MusicalEventVisitor visitor);

	StaffEditor getStaff();

}

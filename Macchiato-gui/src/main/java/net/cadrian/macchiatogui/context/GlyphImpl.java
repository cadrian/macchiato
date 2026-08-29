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
package net.cadrian.macchiatogui.context;

class GlyphImpl implements Glyph {

	private final char character;
	private final float width;
	private final String alternateForName;
	private BoundingBox northEast;
	private BoundingBox southWest;

	GlyphImpl(final char character, final float width) {
		this(character, width, null);
	}

	GlyphImpl(final char character, final float width, final String alternateForName) {
		this.character = character;
		this.width = width;
		this.alternateForName = alternateForName;
	}

	@Override
	public char getCharacter() {
		return character;
	}

	@Override
	public float getWidth() {
		return width;
	}

	@Override
	public String getAlternateForName() {
		return alternateForName;
	}

	@Override
	public String toString() {
		return "GlyphCharacter [character=U+" + Integer.toHexString(character).toUpperCase() + ", width=" + width
				+ ", alternateForName=" + alternateForName + "]";
	}

	@Override
	public BoundingBox getBoundingBoxNE() {
		return northEast;
	}

	void setBoundingBoxNE(final double x, final double y) {
		northEast = new BoundingBox(x, y);
	}

	@Override
	public BoundingBox getBoundingBoxSW() {
		return southWest;
	}

	void setBoundingBoxSW(final double x, final double y) {
		southWest = new BoundingBox(x, y);
	}

}

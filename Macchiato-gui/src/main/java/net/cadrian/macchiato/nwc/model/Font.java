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
package net.cadrian.macchiato.nwc.model;

public class Font {

	private final String name;
	private String typeface;
	private float size;
	private boolean bold;
	private boolean italic;
	private int charSet; // ???

	Font(final String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}

	public String getTypeface() {
		return typeface;
	}

	public void setTypeface(final String typeface) {
		this.typeface = typeface;
	}

	public float getSize() {
		return size;
	}

	public void setSize(final float size) {
		this.size = size;
	}

	public boolean isBold() {
		return bold;
	}

	public void setBold(final boolean bold) {
		this.bold = bold;
	}

	public boolean isItalic() {
		return italic;
	}

	public void setItalic(final boolean italic) {
		this.italic = italic;
	}

	public int getCharSet() {
		return charSet;
	}

	public void setCharSet(final int charset) {
		this.charSet = charset;
	}

}

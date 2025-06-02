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

public class KeySignature extends VisibleElement {

	private Accidental b = Accidental.NATURAL;
	private Accidental e = Accidental.NATURAL;
	private Accidental a = Accidental.NATURAL;
	private Accidental d = Accidental.NATURAL;
	private Accidental g = Accidental.NATURAL;
	private Accidental c = Accidental.NATURAL;
	private Accidental f = Accidental.NATURAL;
	private Tonic tonic = Tonic.C;

	public KeySignature() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitKeySignature(this);
	}

	public Accidental get(final char key) {
		switch (key) {
		case 'B', 'b':
			return b;
		case 'E', 'e':
			return e;
		case 'A', 'a':
			return a;
		case 'D', 'd':
			return d;
		case 'G', 'g':
			return g;
		case 'C', 'c':
			return c;
		case 'F', 'f':
			return f;
		default:
			throw new IllegalArgumentException("Invalid key: " + key);
		}
	}

	public Accidental getB() {
		return b;
	}

	public void setB(final Accidental b) {
		this.b = b;
	}

	public Accidental getE() {
		return e;
	}

	public void setE(final Accidental e) {
		this.e = e;
	}

	public Accidental getA() {
		return a;
	}

	public void setA(final Accidental a) {
		this.a = a;
	}

	public Accidental getD() {
		return d;
	}

	public void setD(final Accidental d) {
		this.d = d;
	}

	public Accidental getG() {
		return g;
	}

	public void setG(final Accidental g) {
		this.g = g;
	}

	public Accidental getC() {
		return c;
	}

	public void setC(final Accidental c) {
		this.c = c;
	}

	public Accidental getF() {
		return f;
	}

	public void setF(final Accidental f) {
		this.f = f;
	}

	public Tonic getTonic() {
		return tonic;
	}

	public void setTonic(final Tonic tonic) {
		this.tonic = tonic;
	}

	@Override
	public String toString() {
		return "KeySignature [b=" + b + ", e=" + e + ", a=" + a + ", d=" + d + ", g=" + g + ", c=" + c + ", f=" + f
				+ ", tonic=" + tonic + "]";
	}

}

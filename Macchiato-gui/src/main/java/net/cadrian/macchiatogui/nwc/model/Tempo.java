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

public class Tempo extends VisibleElement {

	public static final Duration DEFAULT_DURATION;
	static {
		DEFAULT_DURATION = new Duration();
		DEFAULT_DURATION.setDuration(NoteDuration.QUARTER);
	}

	private int tempo = 60;
	private Duration base = DEFAULT_DURATION;
	private String text;

	public Tempo() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitTempo(this);
	}

	public int getTempo() {
		return tempo;
	}

	public void setTempo(final int tempo) {
		this.tempo = tempo;
	}

	public Duration getBase() {
		return base;
	}

	public void setBase(final Duration base) {
		this.base = base;
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	@Override
	public String toString() {
		return "Tempo [tempo=" + tempo + ", base=" + base + ", text=" + text + ", toString()=" + super.toString() + "]";
	}

}

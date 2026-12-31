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

/**
 * A simple (not acyclic) visitor for score elements
 */
public interface VisitableElementVisitor {

	void visitClef(Clef clef);

	void visitKeySignature(KeySignature keySignature);

	void visitNote(Note note);

	void visitRest(Rest rest);

	void visitBar(Bar standardBar);

	void visitMultiRestBar(MultiRestBar multiRestStartBar);

	void visitBoundary(Boundary boundary);

	void visitMarker(Marker marker);

	void visitFlow(Flow flow);

	void visitRestChord(RestChord restChord);

	void visitTimeSignature(TimeSignature timeSignature);

	void visitChord(Chord chord);

	void visitTempo(Tempo tempo);

	void visitDynamic(Dynamic dynamic);

	void visitDynamicVariance(DynamicVariance dynamicVariance);

	void visitSustainPedal(SustainPedal sustainPedal);

	void visitEnding(Ending ending);

	void visitText(Text text);

	void visitTempoVariance(TempoVariance tempoVariance);

	void visitInstrumentChange(InstrumentChange instrumentChange);

	void visitMpc(Mpc mpc);

	void visitUserObject(UserObject userObject);

}

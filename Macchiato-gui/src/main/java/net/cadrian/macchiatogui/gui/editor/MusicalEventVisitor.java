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
package net.cadrian.macchiatogui.gui.editor;

import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.gui.editor.element.FlowElement;
import net.cadrian.macchiatogui.gui.editor.element.InstrumentChangeElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MarkerElement;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.RestChordElement;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.TextElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;

/**
 * A simple (not acyclic) visitor for graphical score elements
 */
public interface MusicalEventVisitor {

	void visitBarElement(BarElement barElement);

	void visitBoundaryElement(BoundaryElement boundaryElement);

	void visitMarkerElement(MarkerElement markerElement);

	void visitFlowElement(FlowElement flowElement);

	void visitRestChordElement(RestChordElement restChordElement);

	void visitClefElement(ClefElement clefElement);

	void visitKeySignatureElement(KeySignatureElement keySignatureElement);

	void visitMultiBarRestEndElement(MultiBarRestEndElement multiBarRestEndElement);

	void visitMultiBarRestStartElement(MultiBarRestStartElement multiBarRestElement);

	void visitPositionedMusicalElement(PositionedMusicalElement positionedMusicalElement);

	void visitTimeSignatureElement(TimeSignatureElement timeSignatureElement);

	void visitTempoElement(TempoElement tempoElement);

	void visitDynamicElement(DynamicElement dynamicElement);

	void visitDynamicVarianceElement(DynamicVarianceElement dynamicVarianceElement);

	void visitSustainPedalElement(SustainPedalElement sustainPedalElement);

	void visitEndingElement(EndingElement endingElement);

	void visitTextElement(TextElement textElement);

	void visitTempoVarianceElement(TempoVarianceElement tempoVarianceElement);

	void visitInstrumentChangeElement(InstrumentChangeElement instrumentChangeElement);

	void visitMpcElement(MpcElement mpcElement);

	void visitUserObjectElement(UserObjectElement userObjectElement);

}

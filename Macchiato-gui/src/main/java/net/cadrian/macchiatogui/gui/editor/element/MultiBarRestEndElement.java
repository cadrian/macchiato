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
package net.cadrian.macchiatogui.gui.editor.element;

import java.awt.Graphics2D;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class MultiBarRestEndElement extends AbstractTimedMusicalElement {

	private final MultiBarRestStartElement startElement;
	private final MusicFont musicFont;
	final String rightGlyphs;

	public MultiBarRestEndElement(final long startTime, final ApplicationContext context, final Visibility visibility,
			final MultiBarRestStartElement startElement) {
		super(startTime, null, visibility, false);
		this.startElement = startElement;
		musicFont = context.getMusicFont();
		rightGlyphs = Character.toString(musicFont.getGlyph("restHBarRight").getCharacter());
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitMultiBarRestEndElement(this);
	}

	@Override
	public VisibleElement getModelElement() {
		return startElement.getModelElement();
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		return viewerMode && !isVisible() ? 0 : EditorUtils.getWidth(rightGlyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public boolean isTimeless() {
		return true;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		// empty, handled by MultiBarRestStartElement
	}

	@Override
	public String toString() {
		return "MultiBarRestEndElement [musicFont=" + musicFont + ", rightGlyphs=" + rightGlyphs + ", toString()="
				+ super.toString() + "]";
	}

}

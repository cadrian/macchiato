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
package net.cadrian.macchiato.gui.editor.element;

import java.awt.Graphics2D;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.BarElement;
import net.cadrian.macchiato.nwc.model.Note;

public class BarNote implements BarElement {

	private final ApplicationContext context;
	private final Note note;

	public BarNote(final ApplicationContext context, final Note note) {
		this.context = context;
		this.note = note;
	}

	@Override
	public int getPreferredWidth() {
		return 50; // Example width, adjust as needed
	}

	@Override
	public void draw(final Graphics2D g2, final int x, final int y) {

		// This is an example, to be removed
		final MusicFont musicFont = context.getMusicFont(48f);
		g2.setFont(musicFont.getFont());
		final Glyph notehead = musicFont.getGlyph("noteheadBlackSmall");
		g2.drawString(String.valueOf(notehead.getCharacter()), x + 20, y + 65);
		final Glyph stem = musicFont.getGlyph("stem");
		g2.drawString(String.valueOf(stem.getCharacter()), x + 20 + notehead.getWidth() * 13.5f, y + 65);

	}

}

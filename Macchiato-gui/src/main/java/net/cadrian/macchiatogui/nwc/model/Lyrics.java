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

import java.util.ArrayList;
import java.util.List;

public class Lyrics {

	private LyricsPlacement placement = LyricsPlacement.BOTTOM;
	private LyricsAlignment alignment = LyricsAlignment.STANDARD;
	private int offset;
	private int lineCount;

	private final List<String> lyrics = new ArrayList<>();

	public Lyrics() {
		// public default
	}

	public LyricsPlacement getPlacement() {
		return placement;
	}

	public void setPlacement(final LyricsPlacement placement) {
		this.placement = placement;
	}

	public LyricsAlignment getAlignment() {
		return alignment;
	}

	public void setAlignment(final LyricsAlignment alignment) {
		this.alignment = alignment;
	}

	public int getOffset() {
		return offset;
	}

	public void setOffset(final int offset) {
		this.offset = offset;
	}

	public Lyrics copy() {
		final Lyrics result = new Lyrics();
		result.copyFrom(this);
		return result;
	}

	public void copyFrom(final Lyrics source) {
		placement = source.placement;
		alignment = source.alignment;
		offset = source.offset;
		lineCount = source.lineCount;
		lyrics.clear();
		lyrics.addAll(source.lyrics);
	}

	public int getLineCount() {
		return lineCount;
	}

	public void setLineCount(final int lineCount) {
		this.lineCount = Math.max(0, Math.min(8, lineCount));
	}

	public String getLyrics(final int i) {
		if (i >= 0 && i < lyrics.size()) {
			return lyrics.get(i);
		}
		return null;
	}

	public int getLyricsCount() {
		return Math.max(lineCount, lyrics.size());
	}

	public void setLyrics(final int i, final String text) {
		while (lyrics.size() <= i) {
			lyrics.add(null);
		}
		lyrics.set(i, text);
		if (i >= lineCount) {
			lineCount = Math.min(8, i + 1);
		}
	}

}

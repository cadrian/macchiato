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

public class SongInfo {

	private String title;
	private String author;
	private String lyricist;
	private String copyright1;
	private String copyright2;
	private String comments;

	public SongInfo() {
		// explicit for dialog/undo use
	}

	public SongInfo copy() {
		final SongInfo result = new SongInfo();
		result.copyFrom(this);
		return result;
	}

	public void copyFrom(final SongInfo source) {
		title = source.title;
		author = source.author;
		lyricist = source.lyricist;
		copyright1 = source.copyright1;
		copyright2 = source.copyright2;
		comments = source.comments;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}

	public String getAuthor() {
		return author;
	}

	public void setAuthor(final String author) {
		this.author = author;
	}

	public String getLyricist() {
		return lyricist;
	}

	public void setLyricist(final String lyricist) {
		this.lyricist = lyricist;
	}

	public String getCopyright1() {
		return copyright1;
	}

	public void setCopyright1(final String copyright1) {
		this.copyright1 = copyright1;
	}

	public String getCopyright2() {
		return copyright2;
	}

	public void setCopyright2(final String copyright2) {
		this.copyright2 = copyright2;
	}

	public String getComments() {
		return comments;
	}

	public void setComments(final String comments) {
		this.comments = comments;
	}

}

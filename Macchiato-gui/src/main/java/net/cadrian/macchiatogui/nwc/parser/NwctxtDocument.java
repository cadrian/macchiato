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
package net.cadrian.macchiatogui.nwc.parser;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiato.common.parser.ParserException;

/**
 * Mutable, lossless line-level nwctxt document used by the user-tool runtime.
 * Unknown element types, User tags, property order and nested property trees
 * are retained.
 */
public final class NwctxtDocument {

	private String header;
	private String footer;
	private final List<NwctxtLine> lines = new ArrayList<>();
	private NwctxtSelection selection = new NwctxtSelection();

	public NwctxtDocument() {
		this("NoteWorthyComposer(2.751)", "NoteWorthyComposer-End");
	}

	public NwctxtDocument(final String header, final String footer) {
		this.header = stripBannerPrefix(header);
		this.footer = stripBannerPrefix(footer);
	}

	public static NwctxtDocument parse(final String text) {
		final String source = stripBom(text);
		final List<String> rawLines = new ArrayList<>();
		for (final String line : source.split("\\r?\\n", -1)) {
			if (!line.isEmpty()) {
				rawLines.add(line);
			}
		}
		if (rawLines.size() < 2) {
			throw new ParserException("Invalid nwctxt document: missing header or footer");
		}
		final String headerLine = rawLines.get(0);
		final String footerLine = rawLines.get(rawLines.size() - 1);
		if (!headerLine.startsWith("!") || !footerLine.startsWith("!")) {
			throw new ParserException("Invalid nwctxt document: missing ! header or footer");
		}
		final NwctxtDocument result = new NwctxtDocument(headerLine.substring(1), footerLine.substring(1));
		for (int i = 1; i < rawLines.size() - 1; i++) {
			final String line = rawLines.get(i);
			if (!line.startsWith("|")) {
				throw new ParserException("Unexpected line in nwctxt document: " + line);
			}
			result.lines.add(NwctxtLine.parse(line));
		}
		return result;
	}

	public static NwctxtDocument parse(final Path path) throws IOException {
		return parse(Files.readString(path, StandardCharsets.UTF_8));
	}

	public static NwctxtDocument parse(final Reader reader) throws IOException {
		final StringBuilder sb = new StringBuilder();
		final char[] buffer = new char[4096];
		int n;
		while ((n = reader.read(buffer)) != -1) {
			sb.append(buffer, 0, n);
		}
		return parse(sb.toString());
	}

	public String getHeader() {
		return header;
	}

	public void setHeader(final String header) {
		this.header = stripBannerPrefix(header);
	}

	public String getFooter() {
		return footer;
	}

	public void setFooter(final String footer) {
		this.footer = stripBannerPrefix(footer);
	}

	public List<NwctxtLine> getLines() {
		return lines;
	}

	public NwctxtSelection getSelection() {
		return selection;
	}

	public void setSelection(final NwctxtSelection selection) {
		this.selection = selection == null ? new NwctxtSelection() : selection;
	}

	/**
	 * Extract the selected staff's metadata lines and selected notation item lines
	 * into a new document, preserving unknown lines and original header/footer.
	 * An empty selection means all items of the active staff.
	 */
	public NwctxtDocument extractSelection() {
		final List<StaffContent> staffs = collectStaffs();
		if (selection == null || selection.getActiveStaff() < 0 || selection.getActiveStaff() >= staffs.size()) {
			return copy();
		}
		final StaffContent staff = staffs.get(selection.getActiveStaff());
		final NwctxtDocument result = new NwctxtDocument(header, footer);
		result.lines.addAll(staff.metadata);
		final int itemCount = staff.items.size();
		final int from;
		final int to;
		if (selection.isEmpty()) {
			from = 0;
			to = itemCount - 1;
		} else {
			from = Math.max(0, Math.min(selection.getStart(), itemCount - 1));
			to = Math.max(0, Math.min(selection.getEnd(), itemCount - 1));
		}
		for (int i = from; i <= to && i < itemCount; i++) {
			if (i >= 0) {
				result.lines.add(staff.items.get(i));
			}
		}
		result.setSelection(new NwctxtSelection(selection.getActiveStaff(), from, to));
		return result;
	}

	public int getStaffItemCount(final int staffIndex) {
		final List<StaffContent> staffs = collectStaffs();
		if (staffIndex < 0 || staffIndex >= staffs.size()) {
			return 0;
		}
		return staffs.get(staffIndex).items.size();
	}

	public NwctxtDocument copy() {
		final NwctxtDocument result = new NwctxtDocument(header, footer);
		result.lines.addAll(lines);
		result.setSelection(new NwctxtSelection(selection.getActiveStaff(), selection.getStart(), selection.getEnd()));
		return result;
	}

	public String toNwctxt() {
		return NwctxtWriter.write(this);
	}

	private List<StaffContent> collectStaffs() {
		final List<StaffContent> result = new ArrayList<>();
		StaffContent current = null;
		for (final NwctxtLine line : lines) {
			if ("AddStaff".equals(line.getElementType())) {
				current = new StaffContent();
				result.add(current);
			}
			if (current != null) {
				if (isStaffMetadata(line.getElementType())) {
					current.metadata.add(line);
				} else {
					current.items.add(line);
				}
			}
		}
		return result;
	}

	private static boolean isStaffMetadata(final String type) {
		return switch (type) {
		case "AddStaff", "StaffProperties", "StaffInstrument", "Lyrics", "Lyric1", "Lyric2", "Lyric3", "Lyric4",
				"Lyric5", "Lyric6", "Lyric7", "Lyric8" -> true;
		default -> false;
		};
	}

	private static String stripBom(final String text) {
		return text != null && !text.isEmpty() && text.charAt(0) == '\uFEFF' ? text.substring(1) : text;
	}

	private static String stripBannerPrefix(final String value) {
		return value != null && value.startsWith("!") ? value.substring(1) : value;
	}

	private static final class StaffContent {
		final List<NwctxtLine> metadata = new ArrayList<>();
		final List<NwctxtLine> items = new ArrayList<>();
	}

}

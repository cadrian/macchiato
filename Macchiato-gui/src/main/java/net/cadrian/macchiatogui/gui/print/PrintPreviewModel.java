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
package net.cadrian.macchiatogui.gui.print;

import java.util.ArrayList;
import java.util.List;

import javax.swing.undo.UndoableEdit;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * State for the print preview: working page format, print scale, paginated
 * document, selected page, preview zoom, and cursor-tick initial page mapping.
 */
public final class PrintPreviewModel {

	private final Score score;
	private final ApplicationContext context;
	private PageSetup workingPageSetup;
	private PaperFormat paperFormat;
	private double printScale = 1.0;
	private PrintDocument document;
	private int selectedPageIndex = -1;
	private long cursorTick;
	private double zoom = 0.25;

	public PrintPreviewModel(final Score score, final ApplicationContext context, final long cursorTick) {
		this.score = score;
		this.context = context;
		this.cursorTick = Math.max(0, cursorTick);
		workingPageSetup = score.getProperties().getPageSetup().copy();
		paperFormat = workingPageSetup.getPaperFormat();
	}

	public PrintView buildView() {
		final PrintSettings settings = getSettings();
		return new PrintViewBuilder().build(context, score, settings.getStaffZoom());
	}

	public PrintSettings getSettings() {
		final List<Integer> visible = new ArrayList<>();
		for (int i = 0; i < score.getStaffCount(); i++) {
			final Staff staff = score.getStaff(i);
			if (staff.getProperties().isVisible()) {
				visible.add(i);
			}
		}
		return new PrintSettings(workingPageSetup, paperFormat, visible, printScale);
	}

	public PageSetup getWorkingPageSetup() {
		return workingPageSetup;
	}

	public PageFormatMode getPageFormatMode() {
		return workingPageSetup.getPageFormatMode();
	}

	public void setPageFormatMode(final PageFormatMode mode) {
		workingPageSetup.setPageFormatMode(mode);
	}

	public PaperFormat getPaperFormat() {
		return paperFormat;
	}

	public void setPaperFormat(final PaperFormat paperFormat) {
		this.paperFormat = paperFormat == null ? PaperFormat.defaultFormat() : paperFormat;
		workingPageSetup.setPaperFormat(this.paperFormat);
	}

	public double getPrintScale() {
		return printScale;
	}

	public void setPrintScale(final double printScale) {
		this.printScale = Double.isFinite(printScale) && printScale > 0 ? printScale : 1.0;
	}

	public void reloadFrom(final PageSetup source) {
		workingPageSetup = source.copy();
		paperFormat = workingPageSetup.getPaperFormat();
		document = null;
		selectedPageIndex = -1;
	}

	public PrintDocument getDocument() {
		return document;
	}

	public void applyDocument(final PrintDocument document) {
		this.document = document;
		if (document == null || document.getPageCount() == 0) {
			selectedPageIndex = -1;
			return;
		}
		final PrintPage page = document.findPageForTick(cursorTick);
		final int index = page == null ? 0 : document.getPages().indexOf(page);
		selectedPageIndex = Math.max(0, Math.min(index, document.getPageCount() - 1));
	}

	public void clearDocument() {
		document = null;
		selectedPageIndex = -1;
	}

	public PrintDocument buildSynchronously() {
		final PrintSettings settings = getSettings();
		final PrintView view = buildView();
		final PrintDocument result = PrintDocumentPaginator.paginate(view, settings, () -> false);
		applyDocument(result);
		return result;
	}

	public int getPageCount() {
		return document == null ? 0 : document.getPageCount();
	}

	public int getSelectedPageIndex() {
		return selectedPageIndex;
	}

	public void setSelectedPageIndex(final int index) {
		final int count = getPageCount();
		if (count == 0) {
			selectedPageIndex = -1;
		} else {
			selectedPageIndex = Math.max(0, Math.min(index, count - 1));
		}
	}

	public PrintPage getSelectedPage() {
		if (document == null || selectedPageIndex < 0 || selectedPageIndex >= document.getPageCount()) {
			return null;
		}
		return document.getPages().get(selectedPageIndex);
	}

	public long getCursorTick() {
		return cursorTick;
	}

	public void setCursorTick(final long cursorTick) {
		this.cursorTick = Math.max(0, cursorTick);
	}

	public double getZoom() {
		return zoom;
	}

	public void setZoom(final double zoom) {
		if (Double.isFinite(zoom) && zoom > 0) {
			this.zoom = Math.max(0.05, Math.min(4.0, zoom));
		}
	}

	public boolean hasPageFormatChange() {
		final PageSetup current = score.getProperties().getPageSetup();
		return current.getPageFormatMode() != workingPageSetup.getPageFormatMode()
				|| !current.getPaperFormat().equals(paperFormat);
	}

	public UndoableEdit applyToScore(final ScoreEditor editor) {
		if (editor == null || !hasPageFormatChange()) {
			return null;
		}
		return editor.editPrintPageFormat(workingPageSetup.getPageFormatMode(), paperFormat);
	}

}

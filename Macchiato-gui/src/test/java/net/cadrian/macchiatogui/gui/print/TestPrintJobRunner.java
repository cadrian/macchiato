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

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;

import org.junit.Test;

public class TestPrintJobRunner {

	@Test
	public void jobNameStripsSourceExtensionAndPath() {
		assertEquals("Symphoman-0", PrintJobRunner.jobNameFor("Symphoman-0.nwctxt"));
		assertEquals("Symphoman-0", PrintJobRunner.jobNameFor("Symphoman-0.mgz"));
		assertEquals("score", PrintJobRunner.jobNameFor("/tmp/dir/score.mgz"));
		assertEquals("Unsaved 1", PrintJobRunner.jobNameFor("Unsaved 1"));
		assertEquals("Macchiato", PrintJobRunner.jobNameFor(" "));
		assertEquals("Macchiato", PrintJobRunner.jobNameFor(null));
	}

	@Test
	public void normalizedPdfPathAppendsPdfOnlyWhenMissing() {
		assertEquals(Path.of("/tmp/score.pdf"), PdfExportRunner.normalizedPdfPath(Path.of("/tmp/score")));
		assertEquals(Path.of("/tmp/score.pdf"), PdfExportRunner.normalizedPdfPath(Path.of("/tmp/score.pdf")));
		assertEquals(Path.of("/tmp/my.score.pdf"), PdfExportRunner.normalizedPdfPath(Path.of("/tmp/my.score")));
	}

	@Test
	public void pdfFileNameMatchesSourceBase() {
		assertEquals("Symphoman-0.pdf", PrintJobRunner.pdfFileNameFor("Symphoman-0.nwctxt"));
		assertEquals("Symphoman-0.pdf", PrintJobRunner.pdfFileNameFor("Symphoman-0.mgz"));
		assertEquals("Symphoman-0.pdf", PrintJobRunner.pdfFileNameFor("Symphoman-0.pdf"));
		assertEquals("Macchiato.pdf", PrintJobRunner.pdfFileNameFor(null));
	}

}

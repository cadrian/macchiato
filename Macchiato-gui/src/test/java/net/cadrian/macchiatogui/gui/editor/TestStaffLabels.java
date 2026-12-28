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

import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestStaffLabels {

	@Test
	public void bracedStavesRenderBothLabelsOnTheirOwnStaff() throws Exception {
		final Path file = Files.createTempFile("macchiato-labels", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"Right Hand\"|Label:\"Right Hand\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5|WithNextStaff:Brace,ConnectBars\n"
					+ "|Clef|Type:Treble\n|AddStaff|Name:\"Left Hand\"|Label:\"Left Hand\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5\n"
					+ "|Clef|Type:Bass\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditorStavesHeader header = (ScoreEditorStavesHeader) editor[0].getStavesHeader();
			assertEquals("Right Hand", header.getLabelText(0));
			assertEquals("Left Hand", header.getLabelText(1));
			final StaffEditor first = editor[0].getStaves().get(0);
			final StaffEditor second = editor[0].getStaves().get(1);
			assertEquals(first.getY() + first.getHeight() / 2.0, first.getLabelY(), 0.001);
			assertEquals(second.getY() + second.getHeight() / 2.0, second.getLabelY(), 0.001);
		});
	}

	@Test
	public void singleLabelInBraceGroupIsCenteredOnBrace() throws Exception {
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = build(
				"|AddStaff|Name:\"Piano\"|Label:\"Piano\"\n"
						+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5|WithNextStaff:Brace\n"
						+ "|Clef|Type:Treble\n|AddStaff|Name:\"Lower\"\n"
						+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5\n"
						+ "|Clef|Type:Bass\n"));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor first = editor[0].getStaves().get(0);
			final StaffEditor second = editor[0].getStaves().get(1);
			final double center = (first.getStaffTopY() + second.getStaffBottomY()) / 2.0;
			assertEquals(center, first.getLabelY(), 0.001);
			assertEquals("Piano", ((ScoreEditorStavesHeader) editor[0].getStavesHeader()).getLabelText(0));
			assertEquals(null, ((ScoreEditorStavesHeader) editor[0].getStavesHeader()).getLabelText(1));
		});
	}

	@Test
	public void singleLabelInBracketGroupIsCenteredOnBracket() throws Exception {
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = build(
				"|AddStaff|Name:\"Orchestra\"|Label:\"Orchestra\"\n"
						+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5|WithNextStaff:Bracket\n"
						+ "|Clef|Type:Treble\n|AddStaff|Name:\"Middle\"\n"
						+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5|WithNextStaff:Bracket\n"
						+ "|Clef|Type:Treble\n|AddStaff|Name:\"Bottom\"\n"
						+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:18|Lines:5\n"
						+ "|Clef|Type:Bass\n"));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor first = editor[0].getStaves().get(0);
			final StaffEditor last = editor[0].getStaves().get(2);
			final double center = (first.getStaffTopY() + last.getStaffBottomY()) / 2.0;
			assertEquals(center, first.getLabelY(), 0.001);
			assertEquals("Orchestra", ((ScoreEditorStavesHeader) editor[0].getStavesHeader()).getLabelText(0));
		});
	}

	private static ScoreEditor build(final String body) {
		try {
			final Path file = Files.createTempFile("macchiato-labels", ".nwctxt");
			try {
				Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
						StandardCharsets.UTF_8);
				final Score score = new NwcModelBuilder(file.toString()).read();
				return new ScoreEditor("test", score, new ApplicationContext(), null, null, null);
			} finally {
				Files.deleteIfExists(file);
			}
		} catch (final Exception e) {
			throw new RuntimeException(e);
		}
	}

}

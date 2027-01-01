/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestCrossStaffBarAlignment {

	@Test
	public void regularBarsAlignEvenWhenLowerStaffAlsoHasClosingBarAtSameTick() throws Exception {
		final Path file = Files.createTempFile("macchiato-bar-align", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S1\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:Whole|Pos:0\n|Bar\n|Note|Dur:4th|Pos:0\n"
					+ "|AddStaff|Name:\"S2\"\n|Clef|Type:Bass\n"
					+ "|Note|Dur:Whole|Pos:0\n|Bar\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		final List<BarElement> first = bars(holder[0].getStaves().get(0));
		final List<BarElement> second = bars(holder[0].getStaves().get(1));
		Assert.assertEquals(2, first.size());
		Assert.assertEquals(2, second.size());
		Assert.assertEquals(first.get(0).getPosition(), second.get(0).getPosition(), 0.001);
	}

	private static List<BarElement> bars(final StaffEditor staff) {
		final List<BarElement> result = new ArrayList<>();
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final BarElement bar && !bar.isSyntheticStart()) {
				result.add(bar);
			}
		}
		return result;
	}
}

/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.mgz;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestFlowMgz {

	@Test
	public void flowRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final Flow flow = new Flow();
		flow.setStyle(FlowStyle.DS_AL_CODA);
		flow.setJustify(TextJustify.RIGHT);
		flow.setPosition(4.5f);
		flow.setVisibility(Visibility.NEVER);
		staff.addElement(flow);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-flow-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final Flow read = (Flow) new MgzScoreReader().read(path).score().getStaff(0).getElement(0);
			assertEquals(FlowStyle.DS_AL_CODA, read.getStyle());
			assertEquals(TextJustify.RIGHT, read.getJustify());
			assertEquals(4.5f, read.getPosition(), 0.001f);
			assertEquals(Visibility.NEVER, read.getVisibility());
		} finally {
			Files.deleteIfExists(path);
		}
	}

}

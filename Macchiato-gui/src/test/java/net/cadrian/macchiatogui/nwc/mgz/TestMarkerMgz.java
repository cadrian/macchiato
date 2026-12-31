/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.mgz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestMarkerMgz {

	@Test
	public void markerRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final Marker marker = new Marker();
		marker.setPosition(8f);
		marker.setVisibility(Visibility.NEVER);
		marker.setTargets(List.of(MarkerTarget.ARTICULATION, MarkerTarget.SLUR, MarkerTarget.TRIPLET));
		staff.addElement(marker);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-marker-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final Marker read = (Marker) new MgzScoreReader().read(path).score().getStaff(0).getElement(0);
			assertEquals(8f, read.getPosition(), 0.001f);
			assertEquals(Visibility.NEVER, read.getVisibility());
			assertEquals(3, read.getTargets().size());
			assertTrue(read.isTarget(MarkerTarget.ARTICULATION));
			assertTrue(read.isTarget(MarkerTarget.SLUR));
			assertTrue(read.isTarget(MarkerTarget.TRIPLET));
		} finally {
			Files.deleteIfExists(path);
		}
	}

}

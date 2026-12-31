/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestMarkerParsing {

	@Test
	public void parsesMarkerTargetsAndVisibility() throws Exception {
		final Path fixture = Path.of(TestMarkerParsing.class.getResource("/nwc/marker-targets.nwctxt").toURI());
		final Score score = new NwcModelBuilder(fixture.toString()).read();
		final List<VisibleElement> elements = score.getStaff(0).getElements();
		assertEquals(3, elements.size());
		final Marker marker = (Marker) elements.get(0);
		assertEquals(8f, marker.getPosition(), 0.001f);
		assertEquals(3, marker.getTargets().size());
		for (final MarkerTarget target : MarkerTarget.values()) {
			assertEquals(true, marker.isTarget(target));
		}
		final Marker hidden = (Marker) elements.get(1);
		assertEquals(-2.5f, hidden.getPosition(), 0.001f);
		assertEquals(Visibility.NEVER, hidden.getVisibility());
		assertEquals(3, hidden.getTargets().size());
		assertEquals(true, hidden.isTarget(MarkerTarget.ARTICULATION));
		assertEquals(true, hidden.isTarget(MarkerTarget.SLUR));
		assertEquals(true, hidden.isTarget(MarkerTarget.TRIPLET));
		final Marker slur = (Marker) elements.get(2);
		assertEquals(1, slur.getTargets().size());
		assertEquals(true, slur.isTarget(MarkerTarget.SLUR));
	}

}

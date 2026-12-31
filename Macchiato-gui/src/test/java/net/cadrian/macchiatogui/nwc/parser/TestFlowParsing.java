/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestFlowParsing {

	@Test
	public void parsesAllFlowStylesAndProperties() throws Exception {
		final Path fixture = Path.of(TestFlowParsing.class.getResource("/nwc/flow-styles.nwctxt").toURI());
		final Score score = new NwcModelBuilder(fixture.toString()).read();
		assertEquals(11, score.getStaff(0).getElementsCount());
		for (int i = 0; i < 10; i++) {
			final Flow flow = (Flow) score.getStaff(0).getElement(i);
			assertEquals(FlowStyle.values()[i], flow.getStyle());
			assertEquals(TextJustify.LEFT, flow.getJustify());
		}
		final Flow right = (Flow) score.getStaff(0).getElement(10);
		assertEquals(FlowStyle.TO_CODA, right.getStyle());
		assertEquals(12f, right.getPosition(), 0.001f);
		assertEquals(TextJustify.RIGHT, right.getJustify());
		assertEquals(Visibility.NEVER, right.getVisibility());
	}

}

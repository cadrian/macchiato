/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestUserObjectParsing {

	@Test
	public void parsesUserObjectsClassesAndUnknownPropertiesInOrder() throws Exception {
		final Path fixture = Path.of(TestUserObjectParsing.class.getResource("/nwc/user-objects.nwctxt").toURI());
		final Score score = new NwcModelBuilder(fixture.toString()).read();
		assertEquals(1, score.getStaffCount());
		assertEquals(5, score.getStaff(0).getElementsCount());

		final UserObject first = (UserObject) score.getStaff(0).getElement(1);
		assertEquals("xyAnalyzer.demo", first.getObjectType());
		assertEquals(UserObjectClass.STANDARD, first.getObjectClass());
		assertEquals(8.5f, first.getPosition(), 0.001f);
		assertEquals("1", first.getColor());
		assertEquals(List.of("Method", "Parm1"), new ArrayList<>(first.getProperties().keySet()));
		assertEquals("xyLyric", first.getProperty("Method"));
		assertEquals("2", first.getProperty("Parm1"));
		assertFalse(first.isWide());
		assertNull(first.getVisibility());

		final UserObject second = (UserObject) score.getStaff(0).getElement(2);
		assertEquals("Custom.Type", second.getObjectType());
		assertEquals(UserObjectClass.STAFF_SIG, second.getObjectClass());
		assertEquals(-2f, second.getPosition(), 0.001f);
		assertTrue(second.isWide());
		assertEquals(Visibility.NEVER, second.getVisibility());
		assertEquals("Highlight 2", second.getColor());
		assertEquals(List.of("UnknownProp", "Opts"), new ArrayList<>(second.getProperties().keySet()));
		assertEquals("\"keep me\"", second.getProperty("UnknownProp"));
		assertEquals("Stem=Up,Nested=1", second.getProperty("Opts"));

		final UserObject third = (UserObject) score.getStaff(0).getElement(3);
		assertEquals("ChordPlay.nw", third.getObjectType());
		assertEquals(UserObjectClass.STANDARD, third.getObjectClass());
		assertEquals(List.of("Name", "Span", "Opts"), new ArrayList<>(third.getProperties().keySet()));
		assertEquals("\"C7\"", third.getProperty("Name"));
		assertEquals("2", third.getProperty("Span"));
		assertEquals("Flag=Y", third.getProperty("Opts"));
	}

}

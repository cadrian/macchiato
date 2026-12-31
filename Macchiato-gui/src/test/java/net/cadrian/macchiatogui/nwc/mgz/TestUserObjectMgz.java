/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.mgz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFile;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestUserObjectMgz {

	@Test
	public void userObjectRoundTripPreservesUnknownOrderedProperties() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final UserObject user = new UserObject();
		user.setObjectType("Custom.Type");
		user.setObjectClass(UserObjectClass.SPAN);
		user.setPosition(3.5f);
		user.setWide(true);
		user.setVisibility(Visibility.NEVER);
		user.setColor("Highlight 2");
		user.setProperty("Name", "\"C7\"");
		user.setProperty("Opts", "Stem=Up,Unknown=1");
		user.setProperty("HiddenProp", "\"keep me\"");
		staff.addElement(user);
		score.addStaff(staff);

		final Path path = Files.createTempFile("macchiato-user-mgz", ".mgz");
		try {
			final MgzUiState uiState = new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of());
			final MgzFile file = MgzScoreCodec.toFile(score, uiState);
			assertEquals(1, file.formatVersion());
			assertTrue(file.score().staves().get(0).elements().get(0).getAsJsonObject().get("type").getAsString()
					.equals("userObject"));
			new MgzScoreWriter().write(score, uiState, path);
			final UserObject read = (UserObject) new MgzScoreReader().read(path).score().getStaff(0).getElement(0);
			assertEquals("Custom.Type", read.getObjectType());
			assertEquals(UserObjectClass.SPAN, read.getObjectClass());
			assertEquals(3.5f, read.getPosition(), 0.001f);
			assertTrue(read.isWide());
			assertEquals(Visibility.NEVER, read.getVisibility());
			assertEquals("Highlight 2", read.getColor());
			assertEquals(List.of("Name", "Opts", "HiddenProp"), new ArrayList<>(read.getProperties().keySet()));
			assertEquals("\"C7\"", read.getProperty("Name"));
			assertEquals("Stem=Up,Unknown=1", read.getProperty("Opts"));
			assertEquals("\"keep me\"", read.getProperty("HiddenProp"));
		} finally {
			Files.deleteIfExists(path);
		}
	}

}

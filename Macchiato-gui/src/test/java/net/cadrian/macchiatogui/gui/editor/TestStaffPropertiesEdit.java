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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StaffSettings;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestStaffPropertiesEdit {

	@Test
	public void parserReadsStaffChannelAndPianoDynamicVelocity() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(() -> {
			final Staff staff = editor.getScore().getStaff(0);
			Assert.assertEquals(3, staff.getProperties().getChannel());
			Assert.assertEquals(45, staff.getInstrument().getDynVel(Dynamics.PIANO));
			Assert.assertTrue(staff.getInstrument().isSendPatch());
			Assert.assertTrue(staff.getInstrument().isSendBankSelect());
		});
	}

	@Test
	public void editStaffPropertiesUpdatesModelViewAndUndoes() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(() -> {
			final Staff model = editor.getScore().getStaff(0);
			final StaffSettings updated = new StaffSettings(model);
			updated.setName("Renamed");
			updated.setLabel("Violin");
			updated.setLabelAbbr("Vln");
			updated.setGroup("Strings");
			final StaffProperties properties = updated.getProperties();
			properties.setEndingBar(EndingBar.DOUBLE);
			properties.setBoundaryTop(14);
			properties.setBoundaryBottom(16);
			properties.setLines(5);
			properties.setColor("Highlight 2");
			properties.getWithNextStaff().setBracket(true);
			properties.getWithNextStaff().setBrace(false);
			properties.getWithNextStaff().setConnectBars(true);
			properties.getWithNextStaff().setLayer(false);
			properties.setLayeredLowerVoiceDotPlacement(true);
			properties.setVolume(90);
			properties.setMuted(true);
			properties.setStereoPan(20);
			properties.setDevice(1);
			properties.setChannel(5);
			updated.getInstrument().setName("Violin");
			updated.getInstrument().setSendPatch(false);
			updated.getInstrument().setPatch(42);
			updated.getInstrument().setSendBankSelect(true);
			updated.getInstrument().setBankMSB(1);
			updated.getInstrument().setBankLSB(2);
			updated.getInstrument().setTransposition(-12);
			updated.getInstrument().setDynVel(Dynamics.PIANO, 55);
			updated.getInstrument().setPitchBendRangeEnabled(true);
			updated.getInstrument().setPitchBendRange(12);

			final UndoableEdit edit = editor.editStaffProperties(updated);
			Assert.assertNotNull(edit);
			Assert.assertEquals("Renamed", model.getName());
			Assert.assertEquals("Violin", model.getLabel());
			Assert.assertEquals("Vln", model.getLabelAbbr());
			Assert.assertEquals("Strings", model.getGroup());
			Assert.assertEquals(EndingBar.DOUBLE, model.getProperties().getEndingBar());
			Assert.assertEquals(BarStyle.DOUBLE, model.getClosingBar().getStyle());
			Assert.assertEquals(14, model.getProperties().getBoundaryTop());
			Assert.assertEquals(16, model.getProperties().getBoundaryBottom());
			Assert.assertEquals("Highlight 2", model.getProperties().getColor());
			Assert.assertTrue(model.getProperties().getWithNextStaff().isBracket());
			Assert.assertTrue(model.getProperties().getWithNextStaff().isConnectBars());
			Assert.assertFalse(model.getProperties().getWithNextStaff().isLayer());
			Assert.assertTrue(model.getProperties().isLayeredLowerVoiceDotPlacement());
			Assert.assertEquals(90, model.getProperties().getVolume());
			Assert.assertTrue(model.getProperties().isMuted());
			Assert.assertEquals(20, model.getProperties().getStereoPan());
			Assert.assertEquals(1, model.getProperties().getDevice());
			Assert.assertEquals(5, model.getProperties().getChannel());
			Assert.assertEquals("Violin", model.getInstrument().getName());
			Assert.assertFalse(model.getInstrument().isSendPatch());
			Assert.assertEquals(42, model.getInstrument().getPatch());
			Assert.assertTrue(model.getInstrument().isSendBankSelect());
			Assert.assertEquals(1, model.getInstrument().getBankMSB());
			Assert.assertEquals(2, model.getInstrument().getBankLSB());
			Assert.assertEquals(-12, model.getInstrument().getTransposition());
			Assert.assertEquals(55, model.getInstrument().getDynVel(Dynamics.PIANO));
			Assert.assertTrue(model.getInstrument().isPitchBendRangeEnabled());
			Assert.assertEquals(12, model.getInstrument().getPitchBendRange());

			final StaffEditor rebuilt = editor.getStaves().get(0);
			Assert.assertEquals("Renamed", rebuilt.getName());
			Assert.assertEquals("Violin", rebuilt.getLabel());
			Assert.assertEquals("Vln", rebuilt.getLabelAbbr());
			Assert.assertEquals("Strings", rebuilt.getGroup());

			edit.undo();
			Assert.assertEquals("S", model.getName());
			Assert.assertEquals(EndingBar.SECTION_CLOSE, model.getProperties().getEndingBar());
			Assert.assertEquals(BarStyle.SECTION_CLOSE, model.getClosingBar().getStyle());
			Assert.assertEquals(3, model.getProperties().getChannel());
			Assert.assertEquals(42, model.getProperties().getBoundaryTop());

			edit.redo();
			Assert.assertEquals("Renamed", model.getName());
			Assert.assertEquals(EndingBar.DOUBLE, model.getProperties().getEndingBar());
			Assert.assertEquals(5, model.getProperties().getChannel());
		});
	}

	private static ScoreEditor build() throws Exception {
		final Path file = Files.createTempFile("macchiato-staff-properties", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"|Label:\"Sop\"|LabelAbbr:\"S\"|Group:\"G\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:42|BoundaryBottom:10|Lines:5"
					+ "|WithNextStaff:Brace,ConnectBars|Color:Default|Muted:N|Volume:127|StereoPan:64|Device:0|Channel:3\n"
					+ "|StaffInstrument|Name:\"Piano\"|Patch:1|Bank:2,3|Trans:4|DynVel:10,30,45,60,75,92,108,127\n"
					+ "|Clef|Type:Treble\n" + "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}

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
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestDynamicMidiRendering {

	@Test
	public void varianceRampsFromPreviousToNextDynamic() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|DynamicVariance|Style:Crescendo\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Note|Dur:4th|Pos:0\n|Dynamic|Style:f\n");
		assertEquals(List.of(45, 61, 76), noteOnVelocities(score));
	}

	@Test
	public void varianceStyleDoesNotForceDirection() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|DynamicVariance|Style:Decrescendo\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Dynamic|Style:ff\n");
		final List<Integer> velocities = noteOnVelocities(score);
		assertEquals(2, velocities.size());
		assertEquals(45, velocities.get(0).intValue());
		assertTrue(velocities.get(1) > velocities.get(0));
	}

	@Test
	public void varianceWithoutNextDynamicHasNoEffect() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|DynamicVariance|Style:Crescendo\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		assertEquals(List.of(45, 45), noteOnVelocities(score));
	}

	@Test
	public void rinforzandoAndSforzandoAccentOnlyNextNote() throws Exception {
		final Score rinforzando = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|Note|Dur:4th|Pos:0\n|DynamicVariance|Style:Rinforzando\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		assertEquals(List.of(45, 56, 45), noteOnVelocities(rinforzando));

		final Score sforzando = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|Note|Dur:4th|Pos:0\n|DynamicVariance|Style:Sforzando\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		assertEquals(List.of(45, 68, 45), noteOnVelocities(sforzando));
	}

	@Test
	public void varianceWithoutPreviousDynamicUsesBaseVelocity() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|DynamicVariance|Style:Crescendo\n|Note|Dur:4th|Pos:0\n|Dynamic|Style:f\n");
		assertEquals(List.of(64), noteOnVelocities(score));
	}

	@Test
	public void volumeRampEmitsChannelVolumeChanges() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Dynamic|Style:p|Opts:Volume=40\n|DynamicVariance|Style:Crescendo\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "|Dynamic|Style:f|Opts:Volume=120\n");
		assertEquals(List.of("40@0", "67@5040", "93@10080", "120@15120"), controlChanges(score, 7));
	}

	@Test
	public void hairpinWithoutPrecedingVarianceOwnsRamp() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Crescendo\n|Note|Dur:4th|Pos:0|Opts:Crescendo\n"
				+ "|Dynamic|Style:f\n");
		assertEquals(List.of(45, 69), noteOnVelocities(score));
		final DynamicAutomationPlanner.Plan plan = DynamicAutomationPlanner.plan(score.getStaff(0));
		assertEquals(1, plan.timeline().getCurves(AutomationTarget.NOTE_VELOCITY).size());
	}

	@Test
	public void varianceOwnsRampWhenImmediatelyBeforeHairpin() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|DynamicVariance|Style:Crescendo\n|Note|Dur:4th|Pos:0|Opts:Crescendo\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Crescendo\n|Dynamic|Style:f\n");
		final DynamicAutomationPlanner.Plan plan = DynamicAutomationPlanner.plan(score.getStaff(0));
		assertEquals(1, plan.timeline().getCurves(AutomationTarget.NOTE_VELOCITY).size());
	}

	@Test
	public void interruptingDynamicLetsHairpinOwnRamp() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Dynamic|Style:p\n"
				+ "|DynamicVariance|Style:Crescendo\n|Note|Dur:4th|Pos:0\n|Dynamic|Style:mf\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Crescendo\n|Note|Dur:4th|Pos:0|Opts:Crescendo\n"
				+ "|Dynamic|Style:f\n");
		final DynamicAutomationPlanner.Plan plan = DynamicAutomationPlanner.plan(score.getStaff(0));
		assertEquals(2, plan.timeline().getCurves(AutomationTarget.NOTE_VELOCITY).size());
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-dyn-midi", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		return score;
	}

	private static MidiMessages collectMessages(final Score score) {
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		final Staff staff = score.getStaff(0);
		final DynamicAutomationPlanner.Plan plan = DynamicAutomationPlanner.plan(staff);
		visitor.setAutomation(plan.timeline(), plan.sampleTicks());
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			element.accept(visitor);
		}
		visitor.finishStaff();
		visitor.finalizeTies();
		return messages;
	}

	private static List<Integer> noteOnVelocities(final Score score) {
		final List<Integer> result = new ArrayList<>();
		final MidiMessages messages = collectMessages(score);
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof final PlayerMidiMessage midi) {
					final ShortMessage shortMessage = (ShortMessage) midi.getMessage();
					if (shortMessage.getCommand() == ShortMessage.NOTE_ON && shortMessage.getData2() > 0) {
						result.add(shortMessage.getData2());
					}
				}
			}
		}
		return result;
	}

	private static List<String> controlChanges(final Score score, final int controller) {
		final List<String> result = new ArrayList<>();
		final MidiMessages messages = collectMessages(score);
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof final PlayerMidiMessage midi) {
					final ShortMessage shortMessage = (ShortMessage) midi.getMessage();
					if (shortMessage.getCommand() == ShortMessage.CONTROL_CHANGE
							&& shortMessage.getData1() == controller) {
						result.add(shortMessage.getData2() + "@" + timestamp);
					}
				}
			}
		}
		return result;
	}

}

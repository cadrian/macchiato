/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestPluginPlayback {

	@Test
	public void pluginPlayCallbackEmitsMidiIntoScoreTimeline() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-play");
		try {
			Files.writeString(dir.resolve("Play.Test.nwcuser.lua"), """
					local userType = ...
					return {
					  spec = {},
					  play = function(t)
					    local user = nwcplay.user
					    if user:find('next', 'note') then
					      nwcplay.note(0, nwcplay.PPQ, nwcplay.getNoteNumber(user:notePitchPos(1)), 90)
					    end
					  end,
					}
					""", StandardCharsets.UTF_8);
			final Path file = Files.createTempFile("macchiato-plugin-play", ".nwctxt");
			final Score score;
			try {
				Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
						+ "|AddStaff|Name:\"S\"\n"
						+ "|Clef|Type:Treble\n"
						+ "|User|Play.Test|Pos:0\n"
						+ "|Note|Dur:4th|Pos:0\n"
						+ "|Bar\n"
						+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
				score = new NwcModelBuilder(file.toString()).read();
			} finally {
				Files.deleteIfExists(file);
			}
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final MidiMessages messages = new MidiMessages();
			final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages, context.getPluginRuntime());
			visitor.setChannel(0);
			visitor.setStaff(score.getStaff(0));
			visitor.visitStaff(StaffPlaybackTimeline.of(score.getStaff(0)));
			visitor.finalizeTies();
			final List<String> events = new ArrayList<>();
			for (final Long timestamp : messages.getTimestamps()) {
				for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
					if (message instanceof final PlayerMidiMessage midi
							&& midi.getMessage() instanceof final ShortMessage shortMessage) {
						events.add(shortMessage.getCommand() + ":" + shortMessage.getData1() + "@" + timestamp);
					}
				}
			}
			assertTrue("expected plugin note-on in " + events, events.contains("144:71@0"));
			assertTrue("expected plugin note-off in " + events,
					events.contains("128:71@" + NoteDuration.Tick.QUARTER));
		} finally {
			if (Files.exists(dir)) {
				try (var stream = Files.walk(dir)) {
					stream.sorted(Comparator.reverseOrder()).forEach(p -> {
						try {
							Files.deleteIfExists(p);
						} catch (final Exception e) {
							throw new RuntimeException(e);
						}
					});
				}
			}
		}
	}

}

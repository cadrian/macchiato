/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.FlowElement;
import net.cadrian.macchiatogui.gui.print.PrintView;
import net.cadrian.macchiatogui.gui.print.PrintViewBuilder;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestFlowElement {

	@Test
	public void flowElementIsBuiltAndPaintedInEditorAndPrint() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Flow|Style:DSalCoda|Pos:4|Justify:Right\n|Note|Dur:4th|Pos:0\n");
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final FlowElement flow = findFlow(staff);
			assertNotNull(flow);
			assertEquals(FlowStyle.DS_AL_CODA, ((Flow) flow.getModelElement()).getStyle());
			assertTrue(flow.getPreferredWidth(false, 4.0) > 0);
			assertTrue(paintInk(flow, false) > 0);
			assertTrue(paintInk(flow, true) > 0);
		});
	}

	@Test
	public void flowElementIsIncludedInPrintView() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Flow|Style:Coda|Pos:4\n|Note|Dur:4th|Pos:0\n");
		final PrintView view = new PrintViewBuilder().build(new ApplicationContext(), editor.getScore(), 30.0);
		FlowElement found = null;
		for (int i = 0; i < view.getStaves().get(0).getElementsCount(); i++) {
			if (view.getStaves().get(0).getElement(i) instanceof final FlowElement flow) {
				found = flow;
			}
		}
		assertNotNull(found);
		assertTrue(found.isVisible(true));
		assertEquals(FlowStyle.CODA, ((Flow) found.getModelElement()).getStyle());
	}

	private static int paintInk(final FlowElement flow, final boolean viewerMode) {
		final BufferedImage image = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, 300, 200);
			flow.draw(g2, 50, 50, viewerMode, 4.0, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
		int ink = 0;
		for (int y = 0; y < 200; y++) {
			for (int x = 0; x < 300; x++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					ink++;
				}
			}
		}
		return ink;
	}

	private static FlowElement findFlow(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final FlowElement flow) {
				return flow;
			}
		}
		return null;
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-flow-element", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		return holder[0];
	}

}

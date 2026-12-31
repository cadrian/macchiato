/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class TestNwctxtDocument {

	@Test
	public void parserRoundTripIsExactForRealPluginDemo() throws Exception {
		final Path fixture = Path.of(TestNwctxtDocument.class.getResource("/nwc/xyAnalyzer.demo.nwctxt").toURI());
		final String original = Files.readString(fixture, StandardCharsets.UTF_8);
		final NwcText parsed = NwcTextParser.parseString(original);
		assertEquals(original, NwctxtWriter.write(parsed));
		final NwctxtDocument document = NwctxtDocument.parse(original);
		assertEquals(original, document.toNwctxt());
		boolean foundUser = false;
		boolean foundSpacer = false;
		for (final NwctxtLine line : document.getLines()) {
			if ("User".equals(line.getElementType()) && "xyAnalyzer.demo".equals(line.getTag())) {
				foundUser = true;
				assertEquals(List.of("Pos", "Method", "Parm1", "Color"),
						new ArrayList<>(line.getFields().keySet()));
			}
			if ("Spacer".equals(line.getElementType())) {
				foundSpacer = true;
				assertNotNull(line.getValue("Width"));
			}
		}
		assertTrue(foundUser);
		assertTrue(foundSpacer);
	}

	@Test
	public void mutableNestedValuesPreserveUnknownLinesAndQuotedSeparators() {
		final String source = "!NoteWorthyComposer(2.751)\n"
				+ "|AddStaff|Name:\"S\"\n"
				+ "|User|Test.Type|Pos:0|Opts:Stem=Up,Nested=1|Unknown:\"a,b=c|d\"\n"
				+ "|FutureObject|Foo:Bar|Baz:\"x\\ny\"\n"
				+ "|Bar\n"
				+ "!NoteWorthyComposer-End\n";
		final NwctxtDocument document = NwctxtDocument.parse(source);
		assertEquals(source, document.toNwctxt());

		final NwctxtLine user = document.getLines().get(1);
		final NwctxtValue opts = user.getValue("Opts");
		assertEquals("Up", opts.getProperty("Stem").getScalarText());
		assertEquals("1", opts.getProperty("Nested").getScalarText());
		opts.setProperty("Stem", NwctxtValue.ofScalar("Down"));
		user.setValue("NewField", NwctxtValue.ofQuoted("hello world"));

		final NwctxtLine future = document.getLines().get(2);
		final NwctxtValue.Item fooItem = future.getValue("Foo").getItems().get(0);
		assertTrue(fooItem instanceof NwctxtValue.Scalar);
		assertEquals("Bar", ((NwctxtValue.Scalar) fooItem).text());
		assertEquals("x\ny", future.getValue("Baz").getScalarText());

		final String written = document.toNwctxt();
		assertTrue(written.contains("|Opts:Stem=Down,Nested=1|"));
		assertTrue(written.contains("|Unknown:\"a,b=c|d\"|"));
		assertTrue(written.contains("|NewField:\"hello world\""));
		assertTrue(written.contains("|FutureObject|Foo:Bar|Baz:\"x\\ny\""));

		final NwctxtDocument reparsed = NwctxtDocument.parse(written);
		assertEquals("Down", reparsed.getLines().get(1).getValue("Opts").getProperty("Stem").getScalarText());
		assertEquals("hello world", reparsed.getLines().get(1).getString("NewField"));
	}

	@Test
	public void extractSelectionKeepsStaffMetadataAndPreservesOrder() throws Exception {
		final Path fixture = Path.of(TestNwctxtDocument.class.getResource("/nwc/user-objects.nwctxt").toURI());
		final NwctxtDocument document = NwctxtDocument.parse(fixture);
		assertEquals(5, document.getStaffItemCount(0));
		document.setSelection(new NwctxtSelection(0, 1, 1));
		final NwctxtDocument clip = document.extractSelection();
		final List<String> types = new ArrayList<>();
		for (final NwctxtLine line : clip.getLines()) {
			types.add(line.getElementType());
		}
		assertEquals(List.of("AddStaff", "User"), types);
		final NwctxtLine selected = clip.getLines().get(1);
		assertEquals("xyAnalyzer.demo", selected.getTag());
		assertNotNull(selected.getValue("Pos"));
	}

}

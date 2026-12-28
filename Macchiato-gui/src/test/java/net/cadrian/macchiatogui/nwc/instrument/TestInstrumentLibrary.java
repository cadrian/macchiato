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
package net.cadrian.macchiatogui.nwc.instrument;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;

public class TestInstrumentLibrary {

	@Test
	public void parsesCommentsDefaultsAndBranchInheritance() throws Exception {
		final String text = "# comment\r\n"
				+ "\\=DynVel(10,20,30,40,50,60,70,80),Trans(0)\r\n"
				+ "\\Strings=Bank(1,2),Trans(12)\r\n"
				+ "\\Strings\\Solo=Trans(-2)\r\n"
				+ "Violin=40\r\n"
				+ "Flute=73,Bank(0,112),DynVel(1,2,3,4,5,6,7,8)\r\n"
				+ "\\Empty\r\n"
				+ "Piano=0\r\n";
		final List<InstrumentDefinition> definitions = NwcitreeParser.parse("test", new StringReader(text));
		assertEquals(3, definitions.size());

		final InstrumentDefinition violin = definitions.get(0);
		assertEquals("Violin", violin.name());
		assertEquals("Strings\\Solo", violin.branch());
		assertEquals(40, violin.patch());
		assertTrue(violin.hasBank());
		assertEquals(1, violin.bankMSB());
		assertEquals(2, violin.bankLSB());
		assertEquals(-2, violin.transposition());
		assertEquals(List.of(10, 20, 30, 40, 50, 60, 70, 80), violin.dynVel());

		final InstrumentDefinition flute = definitions.get(1);
		assertEquals("Flute", flute.name());
		assertEquals("Strings\\Solo", flute.branch());
		assertEquals(0, flute.bankMSB());
		assertEquals(112, flute.bankLSB());
		assertEquals(-2, flute.transposition());
		assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8), flute.dynVel());

		final InstrumentDefinition piano = definitions.get(2);
		assertEquals("Piano", piano.name());
		assertFalse(piano.hasBank());
		assertEquals(0, piano.transposition());

		final StaffInstrument instrument = new StaffInstrument();
		flute.applyTo(instrument);
		assertEquals("Flute", instrument.getName());
		assertTrue(instrument.isSendPatch());
		assertEquals(73, instrument.getPatch());
		assertTrue(instrument.isSendBankSelect());
		assertEquals(0, instrument.getBankMSB());
		assertEquals(112, instrument.getBankLSB());
		assertEquals(4, instrument.getDynVel(Dynamics.MEZZO_PIANO));
	}

	@Test
	public void bundledGeneralMidiLibraryHas128Instruments() {
		final InstrumentLibrary library = InstrumentLibrary.load(null);
		assertEquals(128, library.getDefinitions().size());
		final Set<String> branches = library.getDefinitions().stream().map(InstrumentDefinition::branch)
				.collect(Collectors.toSet());
		assertEquals(16, branches.size());
		assertEquals(0, library.getDefinitions().get(0).patch());
		assertEquals(127, library.getDefinitions().get(127).patch());
	}

	@Test
	public void activeUserTreeReplacesBundledDefinitionsAndInvalidFileFallsBack() throws Exception {
		final Path folder = Files.createTempDirectory("macchiato-instruments");
		try {
			final Path customFile = folder.resolve("custom.nwcitree");
			Files.writeString(customFile,
					"\\Piano\nAcoustic Grand Piano=5,Bank(3,4)\nCustom=99,Trans(-1)\n",
					StandardCharsets.ISO_8859_1);
			final InstrumentLibrary library = InstrumentLibrary.load(customFile);
			assertEquals(2, library.getDefinitions().size());
			final InstrumentDefinition acoustic = library.getDefinitions().stream()
					.filter(d -> d.name().equals("Acoustic Grand Piano")).findFirst().orElseThrow();
			assertEquals(5, acoustic.patch());
			assertTrue(acoustic.hasBank());
			assertEquals(3, acoustic.bankMSB());
			assertEquals(4, acoustic.bankLSB());
			final InstrumentDefinition custom = library.getDefinitions().stream().filter(d -> d.name().equals("Custom"))
					.findFirst().orElseThrow();
			assertEquals(99, custom.patch());
			assertEquals(-1, custom.transposition());

			final Path brokenFile = folder.resolve("broken.nwcitree");
			Files.writeString(brokenFile, "\\Piano\nBroken=not-a-number\n", StandardCharsets.ISO_8859_1);
			final InstrumentLibrary fallback = InstrumentLibrary.load(brokenFile);
			assertEquals(128, fallback.getDefinitions().size());
		} finally {
			try (var stream = Files.list(folder)) {
				stream.forEach(path -> path.toFile().delete());
			}
			Files.deleteIfExists(folder);
		}
	}

}

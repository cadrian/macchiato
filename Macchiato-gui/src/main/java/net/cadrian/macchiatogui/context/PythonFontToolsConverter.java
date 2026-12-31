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
package net.cadrian.macchiatogui.context;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Fallback converter using the locally installed fontTools Python module. The
 * generated font is stored only in the per-user cache.
 */
final class PythonFontToolsConverter implements FontConverter {

	private static final String VERSION = "1";

	private static final String SCRIPT = """
			import sys
			from fontTools.ttLib import TTFont, newTable
			from fontTools.pens.ttGlyphPen import TTGlyphPen
			from fontTools.pens.cu2quPen import Cu2QuPen
			src, dst = sys.argv[1], sys.argv[2]
			font = TTFont(src)
			order = font.getGlyphOrder()
			glyf = newTable('glyf')
			glyf.glyphs = {}
			glyf.glyphOrder = order
			font['glyf'] = glyf
			font['loca'] = newTable('loca')
			glyphSet = font.getGlyphSet()
			for name in order:
			    pen = TTGlyphPen(glyphSet)
			    glyphSet[name].draw(Cu2QuPen(pen, 1.0, reverse_direction=True))
			    glyf[name] = pen.glyph()
			for tag in ('CFF ', 'CFF2', 'VORG'):
			    if tag in font:
			        del font[tag]
			font.sfntVersion = '\\x00\\x01\\x00\\x00'
			font['maxp'].tableVersion = 0x00010000
			font['maxp'].numGlyphs = len(order)
			for key, value in dict(maxZones=1, maxTwilightPoints=0, maxStorage=0,
			        maxFunctionDefs=0, maxInstructionDefs=0, maxStackElements=0,
			        maxSizeOfInstructions=0, maxComponentElements=0,
			        maxComponentDepth=0, maxPoints=0, maxContours=0,
			        maxCompositePoints=0, maxCompositeContours=0).items():
			    if not hasattr(font['maxp'], key):
			        setattr(font['maxp'], key, value)
			font.save(dst)
			""";

	@Override
	public String version() {
		return VERSION;
	}

	@Override
	public void convert(final Path source, final Path target) throws IOException {
		final Process process;
		try {
			process = new ProcessBuilder("python3", "-c", SCRIPT, source.toString(), target.toString())
					.redirectErrorStream(true).start();
		} catch (final IOException e) {
			throw new IOException("fontTools converter unavailable", e);
		}
		final int code;
		try {
			code = process.waitFor();
		} catch (final InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("font conversion interrupted", e);
		}
		if (code != 0) {
			throw new IOException("font conversion failed with exit code " + code);
		}
	}

}

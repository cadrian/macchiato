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
package net.cadrian.macchiatogui.nwc.mgz;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFile;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Score;

public final class MgzScoreReader {

	private static final Gson GSON = new Gson();
	private static final int MAX_DECOMPRESSED_BYTES = 100 * 1024 * 1024;

	public Result read(final Path path) throws IOException {
		try (ZipFile zip = new ZipFile(path.toFile())) {
			final ZipEntry entry = zip.getEntry(MgzScoreWriter.ENTRY_NAME);
			if (entry == null) {
				throw new MgzFormatException("missing entry " + MgzScoreWriter.ENTRY_NAME + " in " + path);
			}

			final byte[] raw = readBounded(zip.getInputStream(entry), path);
			final JsonObject root = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8))
					.getAsJsonObject();
			final MgzFile file = GSON.fromJson(root, MgzFile.class);

			if (!MgzScoreCodec.FORMAT.equals(file.format())) {
				throw new MgzFormatException("not a macchiato score: " + path);
			}
			if (file.formatVersion() > MgzScoreCodec.FORMAT_VERSION) {
				throw new MgzFormatException("unsupported formatVersion " + file.formatVersion() + " in " + path);
			}

			final Score score = MgzScoreCodec.toScore(file);
			return new Result(score, file.uiState());
		}
	}

	private static byte[] readBounded(final InputStream in, final Path path) throws IOException {
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		final byte[] buffer = new byte[8192];
		int total = 0;
		int count;
		while ((count = in.read(buffer)) != -1) {
			total += count;
			if (total > MAX_DECOMPRESSED_BYTES) {
				throw new MgzFormatException("decompressed score is too large: " + path);
			}
			out.write(buffer, 0, count);
		}
		return out.toByteArray();
	}

	public record Result(Score score, MgzUiState uiState) {
	}

}

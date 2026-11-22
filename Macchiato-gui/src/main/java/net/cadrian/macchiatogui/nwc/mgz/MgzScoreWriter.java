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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.google.gson.Gson;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFile;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Score;

public final class MgzScoreWriter {

	private static final Gson GSON = new Gson();
	static final String ENTRY_NAME = "score.json";

	public void write(final Score score, final MgzUiState uiState, final Path path) throws IOException {
		final MgzFile dto = MgzScoreCodec.toFile(score, uiState);
		final byte[] json = GSON.toJson(dto).getBytes(StandardCharsets.UTF_8);

		final Path temp = path.resolveSibling(path.getFileName() + ".tmp");
		try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temp))) {
			final ZipEntry entry = new ZipEntry(ENTRY_NAME);
			entry.setTime(0);
			zip.putNextEntry(entry);
			zip.write(json);
			zip.closeEntry();
		}
		Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}

}

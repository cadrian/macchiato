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
package net.cadrian.macchiatogui.script;

import java.nio.file.Path;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaClosure;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Prototype;

/**
 * Compiled Lua script prototype shared by sessions (safe to instantiate per
 * session through {@link LuaClosure}).
 */
public final class LuaScript {

	private final String name;
	private final Path path;
	private final Prototype prototype;

	LuaScript(final String name, final Path path, final Prototype prototype) {
		this.name = name;
		this.path = path;
		this.prototype = prototype;
	}

	public String getName() {
		return name;
	}

	public Path getPath() {
		return path;
	}

	LuaValue newClosure(final Globals globals) {
		return new LuaClosure(prototype, globals);
	}

}

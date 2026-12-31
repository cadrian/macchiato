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

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.Prototype;
import org.luaj.vm2.compiler.LuaC;

import net.cadrian.macchiatogui.script.host.LuaHostBridge;
import net.cadrian.macchiatogui.script.host.ScriptHosts;

/**
 * Compiles and caches sandboxed Lua scripts and creates single-thread-owned
 * sessions.
 */
public final class LuaRuntime {

	private final LongSupplier timeoutMillis;
	private final Globals compilerGlobals = new Globals();
	private final Map<Path, CachedScript> cache = new ConcurrentHashMap<>();

	public LuaRuntime(final long timeoutMillis) {
		this(() -> timeoutMillis);
	}

	public LuaRuntime(final LongSupplier timeoutMillis) {
		this.timeoutMillis = timeoutMillis == null ? () -> 1000 : timeoutMillis;
		LuaC.install(compilerGlobals);
	}

	public LuaSession newSession(final ScriptHosts hosts) {
		return newSession(hosts, null);
	}

	public LuaSession newSession(final ScriptHosts hosts, final LuaHostBridge bridge) {
		return new LuaSession(this, hosts == null ? ScriptHosts.standard() : hosts, timeoutMillis.getAsLong(),
				bridge);
	}

	public LuaSession newToolSession(final ScriptHosts hosts, final LuaHostBridge bridge) {
		return new LuaSession(this, hosts == null ? ScriptHosts.standard() : hosts, timeoutMillis.getAsLong(),
				bridge, true);
	}

	public LuaScript compileFile(final Path path) throws IOException {
		final Path normalized = path.toAbsolutePath().normalize();
		final long modified = Files.getLastModifiedTime(normalized).toMillis();
		final long size = Files.size(normalized);
		final CachedScript cached = cache.get(normalized);
		if (cached != null && cached.modified == modified && cached.size == size) {
			return cached.script;
		}
		final String source = stripBom(Files.readString(normalized, StandardCharsets.UTF_8));
		final LuaScript script = compile(source, normalized.toString(), normalized);
		cache.put(normalized, new CachedScript(modified, size, script));
		return script;
	}

	public LuaScript compileString(final String source, final String name) {
		return compile(stripBom(source), name, null);
	}

	private LuaScript compile(final String source, final String name, final Path path) {
		try {
			final Prototype prototype;
			synchronized (compilerGlobals) {
				prototype = compilerGlobals.compilePrototype(new StringReader(source), name);
			}
			return new LuaScript(name, path, prototype);
		} catch (final IOException e) {
			throw new LuaScriptException("Could not read Lua script " + name + ": " + e.getMessage(), e);
		} catch (final LuaError e) {
			throw new LuaScriptException("Could not compile Lua script " + name + ": " + e.getMessage(), e);
		}
	}

	private static String stripBom(final String source) {
		return source != null && !source.isEmpty() && source.charAt(0) == '\uFEFF' ? source.substring(1) : source;
	}

	private record CachedScript(long modified, long size, LuaScript script) {
	}

}

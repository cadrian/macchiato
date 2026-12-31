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

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.script.host.LuaHostBridge;
import net.cadrian.macchiatogui.script.host.ScriptHosts;

/**
 * Single-thread-owned Lua state. A session is bound to its creating thread and
 * rejects calls from other threads; callers own session lifetime and
 * serialization.
 */
public final class LuaSession {

	private final LuaRuntime runtime;
	private final ScriptHosts hosts;
	private final LuaTimeoutGuard guard;
	private final Globals globals;
	private final Thread ownerThread;

	LuaSession(final LuaRuntime runtime, final ScriptHosts hosts, final long timeoutMillis) {
		this(runtime, hosts, timeoutMillis, null);
	}

	LuaSession(final LuaRuntime runtime, final ScriptHosts hosts, final long timeoutMillis,
			final LuaHostBridge bridge) {
		this(runtime, hosts, timeoutMillis, bridge, false);
	}

	LuaSession(final LuaRuntime runtime, final ScriptHosts hosts, final long timeoutMillis,
			final LuaHostBridge bridge, final boolean toolMode) {
		this.runtime = runtime;
		this.hosts = hosts;
		ownerThread = Thread.currentThread();
		guard = new LuaTimeoutGuard(timeoutMillis);
		final Logger logger = LoggerFactory.getLogger(LuaSession.class);
		globals = toolMode ? LuaEnvironment.createTool(hosts, guard, logger, bridge)
				: LuaEnvironment.create(hosts, guard, logger, bridge);
	}

	public LuaValue execute(final LuaScript script, final LuaValue... args) {
		return executeVarargs(script, args).arg1();
	}

	public Varargs executeVarargs(final LuaScript script, final LuaValue... args) {
		checkThread();
		guard.start();
		try {
			final LuaValue closure = script.newClosure(globals);
			return closure.invoke(LuaValue.varargsOf(args));
		} catch (final LuaTimeoutException e) {
			throw e;
		} catch (final LuaError e) {
			throw new LuaScriptException(e.getMessage(), e);
		} finally {
			guard.finish();
		}
	}

	public LuaValue eval(final String source, final String name, final LuaValue... args) {
		return evalVarargs(source, name, args).arg1();
	}

	/**
	 * Invoke a previously loaded Lua function under the same single-thread and
	 * timeout guard as script execution.
	 */
	public Varargs invoke(final LuaValue function, final LuaValue... args) {
		checkThread();
		guard.start();
		try {
			return function.invoke(LuaValue.varargsOf(args));
		} catch (final LuaTimeoutException e) {
			throw e;
		} catch (final LuaError e) {
			throw new LuaScriptException(e.getMessage(), e);
		} finally {
			guard.finish();
		}
	}

	public Varargs evalVarargs(final String source, final String name, final LuaValue... args) {
		checkThread();
		final LuaScript script = runtime.compileString(source, name == null ? "eval" : name);
		return executeVarargs(script, args);
	}

	public ScriptHosts getHosts() {
		return hosts;
	}

	public LuaValue getGlobal(final String name) {
		checkThread();
		return globals.get(name);
	}

	public void setGlobal(final String name, final LuaValue value) {
		checkThread();
		globals.set(name, value);
	}

	public void suspendTimeout() {
		checkThread();
		guard.suspend();
	}

	public void resumeTimeout() {
		checkThread();
		guard.resume();
	}

	private void checkThread() {
		if (Thread.currentThread() != ownerThread) {
			throw new IllegalStateException(
					"LuaSession is single-threaded and owned by thread " + ownerThread.getName());
		}
	}

}

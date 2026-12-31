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

import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.DebugLib;

/**
 * LuaJ instruction hook that aborts an invocation once its wall-clock deadline
 * expires. Modal host calls can suspend the deadline while waiting for user
 * input.
 */
final class LuaTimeoutGuard extends DebugLib {

	private static final int CHECK_INTERVAL = 128;

	private final long timeoutNanos;
	private long deadline = Long.MAX_VALUE;
	private long pausedAt;
	private boolean paused;
	private int instructions;

	LuaTimeoutGuard(final long timeoutMillis) {
		timeoutNanos = timeoutMillis <= 0 ? 0 : timeoutMillis * 1_000_000L;
	}

	void start() {
		paused = false;
		instructions = 0;
		deadline = timeoutNanos <= 0 ? Long.MAX_VALUE : System.nanoTime() + timeoutNanos;
	}

	void finish() {
		deadline = Long.MAX_VALUE;
		paused = false;
	}

	void suspend() {
		if (!paused && deadline != Long.MAX_VALUE) {
			paused = true;
			pausedAt = System.nanoTime();
		}
	}

	void resume() {
		if (paused) {
			deadline += System.nanoTime() - pausedAt;
			paused = false;
		}
	}

	@Override
	public void onInstruction(final int pc, final Varargs v, final int top) {
		if (++instructions < CHECK_INTERVAL) {
			return;
		}
		instructions = 0;
		if (!paused && deadline != Long.MAX_VALUE && System.nanoTime() > deadline) {
			throw new LuaTimeoutException("Lua script timed out after " + (timeoutNanos / 1_000_000L) + " ms");
		}
	}

}

/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.Test;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

import net.cadrian.macchiatogui.script.host.PlaybackHost;
import net.cadrian.macchiatogui.script.host.ScriptHosts;
import net.cadrian.macchiatogui.script.host.ToolboxHost;

public class TestLuaRuntime {

	@Test
	public void sandboxExposesLua52CoreAndNwcInitApi() {
		final LuaSession session = new LuaRuntime(1000).newSession(ScriptHosts.standard());
		final Varargs result = session.evalVarargs("""
				local ok = io == nil and os == nil and debug == nil and package == nil
					and require == nil and dofile == nil and loadfile == nil
				local libs = string.rep('a', 2) .. tostring(bit32.band(7, 3))
					.. table.concat({'x', 'y'}, '-') .. tostring(math.floor(2.9))
				local sb = StringBuilder.new('a')
				sb:add('b', 'c')
				sb:prepend('0', '-')
				local joined = tostring(sb)
				sb:reset()
				sb:add('z')
				return ok, libs, joined, StringBuilder.Writer(sb), nwc.VERSIONDATE
				""", "sandbox");
		assertTrue(result.arg(1).toboolean());
		assertEquals("aa3x-y2", result.arg(2).tojstring());
		assertEquals("0-abc", result.arg(3).tojstring());
		assertEquals("z", result.arg(4).tojstring());
		assertTrue(result.arg(5).tojstring().compareTo("20161207") >= 0);
	}

	@Test
	public void loadsBomCrLfPluginWithVarargsAndInitContext() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-lua-test");
		try {
			final Path scriptFile = dir.resolve("Test.nwcuser.lua");
			final String source = "-- Version 1.2\r\n"
					+ "local objType = ...\r\n"
					+ "assert(objType == 'Custom.Test')\r\n"
					+ "assert((nwc.VERSIONDATE or '00000000') >= '20161207')\r\n"
					+ "local a = nwc.ntnidx.new()\r\n"
					+ "local b = nwc.drawpos.new()\r\n"
					+ "local c = nwcdraw.user.new()\r\n"
					+ "local p = nwcplay.user.new()\r\n"
					+ "assert(nwc.hasTypeface('definitely-not-a-font') == false)\r\n"
					+ "assert(nwc.txt.TextExpressionFonts[1] == 'StaffSymbols')\r\n"
					+ "assert(nwc.txt.NoteScale[1] == 'A')\r\n"
					+ "assert(nwc.txt.DrawPenStyle[1] == 'solid')\r\n"
					+ "assert(nwc.toolbox.genSigName(objType) == 'Custom')\r\n"
					+ "assert(nwc.isset({foo=1}, 'foo'))\r\n"
					+ "assert(nwc.rawget({bar=2}, 'bar') == 2)\r\n"
					+ "local ctx1, ctx2 = nwc.getRunContext()\r\n"
					+ "assert(ctx1 == 'init' and ctx2 == nil)\r\n"
					+ "return { spec = {{ id='X', type='int', default=1 }}, type = objType, sb = tostring(StringBuilder.new('ok')) }\r\n";
			Files.writeString(scriptFile, "\uFEFF" + source, StandardCharsets.UTF_8);
			final LuaRuntime runtime = new LuaRuntime(1000);
			final LuaScript script = runtime.compileFile(scriptFile);
			assertEquals(script, runtime.compileFile(scriptFile));
			final LuaSession session = runtime.newSession(ScriptHosts.standard());
			final LuaValue result = session.execute(script, LuaValue.valueOf("Custom.Test"));
			assertTrue(result.istable());
			assertEquals("Custom.Test", result.get("type").tojstring());
			assertEquals("ok", result.get("sb").tojstring());
			assertEquals(1, result.get("spec").get(1).get("default").toint());
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void infiniteScriptAbortsAtConfiguredTimeout() {
		final LuaSession session = new LuaRuntime(100).newSession(ScriptHosts.standard());
		final long start = System.nanoTime();
		try {
			session.eval("while true do end", "loop");
			fail("expected timeout");
		} catch (final LuaTimeoutException e) {
			assertTrue(e.getMessage().contains("timed out"));
		}
		final long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
		assertTrue("timeout took " + elapsedMs + " ms", elapsedMs < 2000);
	}

	@Test
	public void scriptErrorsAreContainedAndReported() {
		final LuaSession session = new LuaRuntime(1000).newSession(ScriptHosts.standard());
		try {
			session.eval("return +", "syntax");
			fail("expected syntax error");
		} catch (final LuaScriptException e) {
			assertFalse(e.getMessage().isBlank());
		}
		try {
			session.eval("error('boom')", "runtime");
			fail("expected runtime error");
		} catch (final LuaScriptException e) {
			assertTrue(e.getMessage().contains("boom"));
		}
	}

	@Test
	public void sessionRejectsAccessFromAnotherThread() throws Exception {
		final LuaSession session = new LuaRuntime(1000).newSession(ScriptHosts.standard());
		final ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			final Future<Boolean> future = executor.submit(() -> {
				try {
					session.eval("return 1", "other");
					return false;
				} catch (final IllegalStateException e) {
					return true;
				}
			});
			assertTrue(future.get());
		} catch (final ExecutionException e) {
			fail(e.getMessage());
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	public void customHostsDriveToolboxAndPlaybackConstants() {
		final ScriptHosts standard = ScriptHosts.standard();
		final ScriptHosts hosts = new ScriptHosts(standard.drawing(), standard.navigation(), new ToolboxHost() {
			@Override
			public String genSigName(final String objectType) {
				return "sig:" + objectType;
			}

			@Override
			public double drawStaffSigLabel(final String label) {
				return 12;
			}
		}, new PlaybackHost() {
			@Override
			public double getPpq() {
				return 960;
			}

			@Override
			public double getMaxSppOffset() {
				return 1234;
			}
		}, standard.ui(), standard.clip());
		final LuaSession session = new LuaRuntime(1000).newSession(hosts);
		final Varargs result = session.evalVarargs(
				"return nwc.toolbox.genSigName('X'), nwcplay.PPQ, nwcplay.MAXSPPOFFSET, nwc.toolbox.drawStaffSigLabel('L')",
				"hosts");
		assertEquals("sig:X", result.arg(1).tojstring());
		assertEquals(960, result.arg(2).toint());
		assertEquals(1234, result.arg(3).toint());
		assertEquals(12, result.arg(4).toint());
	}

	private static void deleteRecursively(final Path path) throws Exception {
		if (!Files.exists(path)) {
			return;
		}
		try (var stream = Files.walk(path)) {
			stream.sorted(Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (final Exception e) {
					throw new RuntimeException(e);
				}
			});
		}
	}

}

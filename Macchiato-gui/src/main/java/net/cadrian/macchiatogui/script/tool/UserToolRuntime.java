/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.script.LuaRuntime;
import net.cadrian.macchiatogui.script.LuaScript;
import net.cadrian.macchiatogui.script.LuaScriptException;
import net.cadrian.macchiatogui.script.LuaSession;
import net.cadrian.macchiatogui.script.LuaTimeoutException;
import net.cadrian.macchiatogui.script.host.ScriptHosts;
import net.cadrian.macchiatogui.script.plugin.PluginCatalog;

/**
 * Runs NWC-compatible Lua user tools (embedded plugin actions and standalone
 * {@code *.nwcut.lua} files) over a lossless nwctxt document.
 */
public final class UserToolRuntime {

	private static final Logger LOGGER = LoggerFactory.getLogger(UserToolRuntime.class);

	private final LuaRuntime luaRuntime;
	private final PluginCatalog catalog;

	public UserToolRuntime(final LuaRuntime luaRuntime) {
		this(luaRuntime, null);
	}

	public UserToolRuntime(final LuaRuntime luaRuntime, final PluginCatalog catalog) {
		this.luaRuntime = luaRuntime;
		this.catalog = catalog;
	}

	// -- discovery --------------------------------------------------------

	public List<UserToolDescriptor> discover(final PluginCatalog catalog, final ApplicationContext context) {
		catalog.refresh();
		final Map<String, UserToolDescriptor> result = new LinkedHashMap<>();
		for (final Path folder : catalog.getFolders()) {
			discoverFolder(folder, result);
		}
		final List<UserToolDescriptor> list = new ArrayList<>(result.values());
		list.sort(Comparator.comparing(UserToolDescriptor::toString));
		return list;
	}

	private void discoverFolder(final Path folder, final Map<String, UserToolDescriptor> result) {
		try (Stream<Path> stream = Files.list(folder)) {
			final List<Path> files = stream.filter(Files::isRegularFile).sorted().toList();
			for (final Path path : files) {
				final String name = path.getFileName().toString();
				if (name.endsWith(".nwcuser.lua")) {
					discoverEmbedded(path, result);
				} else if (name.endsWith(".nwcut.lua") || name.endsWith(".nwcut")) {
					final String action = name.endsWith(".nwcut.lua")
							? name.substring(0, name.length() - ".nwcut.lua".length())
							: name.substring(0, name.length() - ".nwcut".length());
					final String mode = detectStandaloneMode(path);
					final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.STANDALONE,
							path.toAbsolutePath().normalize(), action, action, mode, action);
					result.putIfAbsent(descriptor.getToolKey(), descriptor);
				} else if (isConsoleTool(name)) {
					final String action = stripConsoleSuffix(name);
					final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.CONSOLE,
							path.toAbsolutePath().normalize(), action, action, "Clip", action);
					result.putIfAbsent(descriptor.getToolKey(), descriptor);
				}
			}
		} catch (final IOException e) {
			LOGGER.warn("Could not scan user tool folder {}", folder, e);
		}
	}

	private static boolean isConsoleTool(final String name) {
		final String lower = name.toLowerCase(Locale.ENGLISH);
		return lower.endsWith(".nwcut.sh") || lower.endsWith(".nwcut.bat") || lower.endsWith(".nwcut.cmd")
				|| lower.endsWith(".nwcut.exe");
	}

	private static String stripConsoleSuffix(final String name) {
		final String lower = name.toLowerCase(Locale.ENGLISH);
		for (final String suffix : new String[] { ".nwcut.sh", ".nwcut.bat", ".nwcut.cmd", ".nwcut.exe" }) {
			if (lower.endsWith(suffix)) {
				return name.substring(0, name.length() - suffix.length());
			}
		}
		return name;
	}

	private static String detectStandaloneMode(final Path path) {
		try {
			final String source = Files.readString(path, StandardCharsets.UTF_8);
			final String lower = source.toLowerCase(Locale.ENGLISH);
			if (lower.contains("-- mode: file") || lower.contains("--mode:file") || lower.contains("@mode file")) {
				return "File";
			}
		} catch (final IOException e) {
			// ignore
		}
		return "Clip";
	}

	private void discoverEmbedded(final Path path, final Map<String, UserToolDescriptor> result) {
		final String fileName = path.getFileName().toString();
		final String type = fileName.substring(0, fileName.length() - ".nwcuser.lua".length());
		try {
			final LuaScript script = luaRuntime.compileFile(path);
			final LuaSession session = luaRuntime.newSession(ScriptHosts.standard());
			final LuaValue value = session.execute(script, LuaValue.valueOf(type));
			if (!value.istable()) {
				return;
			}
			final LuaValue actions = value.get("nwcut");
			if (!actions.istable()) {
				return;
			}
			final LuaTable table = actions.checktable();
			for (final LuaValue key : table.keys()) {
				if (!key.isstring()) {
					continue;
				}
				final String action = key.tojstring();
				final String mode = table.get(key).optjstring("Clip");
				final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.EMBEDDED,
						path.toAbsolutePath().normalize(), type, action, mode, type + " — " + action);
				result.putIfAbsent(descriptor.getToolKey(), descriptor);
			}
		} catch (final IOException | RuntimeException e) {
			LOGGER.debug("Could not discover user tools in {}: {}", path, e.getMessage());
		}
	}

	// -- execution --------------------------------------------------------

	public UserToolResult run(final UserToolDescriptor descriptor, final String inputText,
			final UserToolPromptHandler promptHandler) {
		return run(descriptor, inputText, descriptor != null && descriptor.isFileMode(), promptHandler);
	}

	public UserToolResult run(final UserToolDescriptor descriptor, final String inputText, final boolean fileMode,
			final UserToolPromptHandler promptHandler) {
		if (descriptor == null) {
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(), "No user tool selected",
					inputText, null);
		}
		if (descriptor.getKind() == UserToolDescriptor.Kind.CONSOLE) {
			return finalizeResult(new ConsoleToolAdapter().run(descriptor, inputText, fileMode, promptHandler),
					descriptor, inputText);
		}
		final NwctxtDocument inputDoc;
		try {
			inputDoc = NwctxtDocument.parse(inputText);
		} catch (final RuntimeException e) {
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(),
					"Invalid input nwctxt: " + e.getMessage(), inputText, descriptor);
		}
		final UserToolBridge bridge = new UserToolBridge();
		bridge.configure(inputDoc, inputText, fileMode, fileName(descriptor), promptHandler);
		final LuaSession session = luaRuntime.newToolSession(ScriptHosts.standard(), bridge);
		final LuaTable arg = new LuaTable();
		arg.set(1, descriptor.getPluginType() == null ? descriptor.getAction() : descriptor.getPluginType());
		arg.set(2, descriptor.getAction());
		session.setGlobal("arg", arg);
		try {
			final LuaScript script = luaRuntime.compileFile(descriptor.getScriptPath());
			final LuaValue result = session.execute(script,
					LuaValue.valueOf(descriptor.getPluginType() == null ? descriptor.getAction()
							: descriptor.getPluginType()));
			if (result != null && result.istable() && result.get("nwcut").istable()) {
				// Embedded scripts that did not enter the tool branch.
			}
		} catch (final LuaTimeoutException e) {
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(),
					"User tool timed out: " + e.getMessage(), inputText, descriptor);
		} catch (final IOException | RuntimeException e) {
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(),
					"User tool failed: " + e.getMessage(), inputText, descriptor);
		}
		if (bridge.isCancelled()) {
			return new UserToolResult(UserToolResult.Status.CANCELLED, "", "", bridge.getWarnings(), "Cancelled",
					inputText, descriptor);
		}
		int status = bridge.getExitStatus();
		final LuaValue nwcut = session.getGlobal("nwcut");
		if (nwcut.istable()) {
			final LuaValue scriptStatus = nwcut.get("status");
			if (scriptStatus.isnumber()) {
				status = scriptStatus.toint();
			}
		}
		bridge.setExitStatus(status);
		final String output = bridge.getOutput();
		if (status == UserToolBridge.rc_ERROR) {
			final String error = bridge.getWarnings().isEmpty() ? "User tool returned an error"
					: String.join("; ", bridge.getWarnings());
			return new UserToolResult(UserToolResult.Status.ERROR, "", output, bridge.getWarnings(), error, inputText,
					descriptor);
		}
		if (status == UserToolBridge.rc_REPORT) {
			return new UserToolResult(UserToolResult.Status.REPORT, "", output, bridge.getWarnings(), null,
					inputText, descriptor);
		}
		return finalizeResult(new UserToolResult(UserToolResult.Status.SUCCESS, output, "", bridge.getWarnings(), null,
				inputText, descriptor), descriptor, inputText);
	}

	public UserToolResult runFile(final UserToolDescriptor descriptor, final String inputText, final boolean fileMode,
			final UserToolPromptHandler promptHandler) {
		return run(descriptor, inputText, fileMode, promptHandler);
	}

	public UserToolResult runStandalone(final Path scriptFile, final String inputText, final boolean fileMode,
			final UserToolPromptHandler promptHandler) {
		final String name = scriptFile.getFileName().toString();
		final String action = name.endsWith(".nwcut.lua")
				? name.substring(0, name.length() - ".nwcut.lua".length())
				: name;
		final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.STANDALONE,
				scriptFile.toAbsolutePath().normalize(), action, action, fileMode ? "File" : "Clip", action);
		return run(descriptor, inputText, fileMode, promptHandler);
	}

	private UserToolResult finalizeResult(final UserToolResult result, final UserToolDescriptor descriptor,
			final String inputText) {
		if (result == null || result.getStatus() != UserToolResult.Status.SUCCESS) {
			return result;
		}
		final String output = result.getOutput();
		if (output.isBlank()) {
			return result;
		}
		final UnknownFieldGuard.Violation violation = UnknownFieldGuard.check(inputText, output);
		if (violation == null) {
			return result;
		}
		final String toolName = descriptor.getKind() == UserToolDescriptor.Kind.EMBEDDED ? descriptor.getPluginType()
				: descriptor.getDisplayName();
		final String message = "Plugin " + toolName + " output rejected: " + violation.message();
		final List<String> failureWarnings = new ArrayList<>(result.getWarnings());
		failureWarnings.add(message);
		disableTool(descriptor);
		return new UserToolResult(UserToolResult.Status.ERROR, "", "", failureWarnings, message, inputText,
				descriptor);
	}

	private void disableTool(final UserToolDescriptor descriptor) {
		if (catalog == null || descriptor == null) {
			return;
		}
		final String key = descriptor.getKind() == UserToolDescriptor.Kind.EMBEDDED ? descriptor.getPluginType()
				: descriptor.getToolKey();
		catalog.setEnabled(key, false);
		try {
			catalog.getOptions().save();
		} catch (final IOException e) {
			LOGGER.warn("Could not save disabled tool state for {}", key, e);
		}
	}

	private static String fileName(final UserToolDescriptor descriptor) {
		return descriptor.getScriptPath() == null ? "" : descriptor.getScriptPath().toString();
	}

}

/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs an external NWC console user tool: stdin clip/file text, stdout
 * replacement/report, stderr warnings, exit codes 0/1/99, and optional
 * {@code <PROMPT:label=datatype>} interaction.
 */
public final class ConsoleToolAdapter {

	public record PromptDirective(String label, String datatype) {
	}

	private static final Pattern PROMPT = Pattern.compile("^<PROMPT:([^=]+)=([^>]+)>\\s*$");

	public UserToolResult run(final UserToolDescriptor descriptor, final String inputText, final boolean fileMode,
			final UserToolPromptHandler promptHandler) {
		if (descriptor == null || descriptor.getScriptPath() == null) {
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(), "No console tool", inputText,
					descriptor);
		}
		final Path command = descriptor.getScriptPath();
		final ProcessBuilder builder = new ProcessBuilder(command.toString());
		builder.redirectErrorStream(false);
		final UserToolPromptHandler prompts = promptHandler == null ? UserToolPromptHandler.DEFAULT : promptHandler;
		try {
			final Process process = builder.start();
			final StringBuilder stdout = new StringBuilder();
			final List<String> warnings = new ArrayList<>();
			final BufferedWriter in = new BufferedWriter(
					new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
			in.write(inputText == null ? "" : inputText);
			if (inputText != null && !inputText.isEmpty() && !inputText.endsWith("\n")) {
				in.write('\n');
			}
			in.flush();
			// A batch console tool normally expects EOF; prompt directives are also
			// accepted if the process requests them while stdin is still usable.
			final Thread errReader = new Thread(() -> {
				try (BufferedReader err = new BufferedReader(
						new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
					String line;
					while ((line = err.readLine()) != null) {
						synchronized (warnings) {
							warnings.add(line);
						}
					}
				} catch (final IOException e) {
					// process ended
				}
			});
			errReader.setDaemon(true);
			errReader.start();
			boolean cancelled = false;
			final boolean[] promptSeen = { false };
			final boolean[] stdinClosed = { false };
			final Thread stdinCloser = new Thread(() -> {
				try {
					Thread.sleep(200);
					if (!promptSeen[0]) {
						synchronized (stdinClosed) {
							if (!stdinClosed[0]) {
								stdinClosed[0] = true;
								in.close();
							}
						}
					}
				} catch (final Exception e) {
					// ignore
				}
			});
			stdinCloser.setDaemon(true);
			stdinCloser.start();
			try (BufferedReader out = new BufferedReader(
					new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = out.readLine()) != null) {
					final Matcher m = PROMPT.matcher(line);
					if (m.matches()) {
						promptSeen[0] = true;
						final String label = m.group(1);
						final String datatype = m.group(2);
						final org.luaj.vm2.LuaValue answer = prompts.prompt(label, datatype,
								org.luaj.vm2.LuaValue.NIL, org.luaj.vm2.LuaValue.NIL);
						if (answer == null || answer.isnil()) {
							cancelled = true;
							process.destroy();
							break;
						}
						try {
							synchronized (stdinClosed) {
								if (!stdinClosed[0]) {
									in.write(answer.tojstring());
									in.write('\n');
									in.flush();
								}
							}
						} catch (final IOException e) {
							// process may have exited
						}
					} else {
						stdout.append(line).append('\n');
					}
				}
			}
			stdinCloser.interrupt();
			synchronized (stdinClosed) {
				if (!stdinClosed[0]) {
					stdinClosed[0] = true;
					try {
						in.close();
					} catch (final IOException e) {
						// ignore
					}
				}
			}
			if (!process.waitFor(30, TimeUnit.SECONDS)) {
				process.destroyForcibly();
				return new UserToolResult(UserToolResult.Status.ERROR, "", "", warnings, "Console tool timed out",
						inputText, descriptor);
			}
			errReader.join(1000);
			if (cancelled) {
				return new UserToolResult(UserToolResult.Status.CANCELLED, "", "", warnings, "Cancelled", inputText,
						descriptor);
			}
			final int code = process.exitValue();
			synchronized (warnings) {
				if (code == 0) {
					return new UserToolResult(UserToolResult.Status.SUCCESS, stdout.toString(), "", warnings, null,
							inputText, descriptor);
				} else if (code == 99) {
					return new UserToolResult(UserToolResult.Status.REPORT, "", stdout.toString(), warnings, null,
							inputText, descriptor);
				}
				final String error = warnings.isEmpty() ? "Console tool exited with code " + code
						: String.join("; ", warnings);
				return new UserToolResult(UserToolResult.Status.ERROR, "", stdout.toString(), warnings, error,
						inputText, descriptor);
			}
		} catch (final IOException e) {
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(),
					"Could not start console tool: " + e.getMessage(), inputText, descriptor);
		} catch (final InterruptedException e) {
			Thread.currentThread().interrupt();
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(), "Console tool interrupted",
					inputText, descriptor);
		}
	}

	public static PromptDirective parsePrompt(final String line) {
		if (line == null) {
			return null;
		}
		final Matcher m = PROMPT.matcher(line);
		return m.matches() ? new PromptDirective(m.group(1), m.group(2)) : null;
	}
}

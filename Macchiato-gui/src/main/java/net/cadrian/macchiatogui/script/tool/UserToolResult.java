/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import java.util.List;

/**
 * Result of running a user tool against a clip/file nwctxt input.
 */
public final class UserToolResult {

	public enum Status {
		SUCCESS, REPORT, ERROR, CANCELLED
	}

	private final Status status;
	private final String output;
	private final String report;
	private final List<String> warnings;
	private final String error;
	private final String inputText;
	private final UserToolDescriptor descriptor;

	public UserToolResult(final Status status, final String output, final String report,
			final List<String> warnings, final String error, final String inputText,
			final UserToolDescriptor descriptor) {
		this.status = status;
		this.output = output == null ? "" : output;
		this.report = report == null ? "" : report;
		this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
		this.error = error;
		this.inputText = inputText == null ? "" : inputText;
		this.descriptor = descriptor;
	}

	public Status getStatus() {
		return status;
	}

	public String getOutput() {
		return output;
	}

	public String getReport() {
		return report;
	}

	public List<String> getWarnings() {
		return warnings;
	}

	public String getError() {
		return error;
	}

	public String getInputText() {
		return inputText;
	}

	public UserToolDescriptor getDescriptor() {
		return descriptor;
	}

	public boolean hasReplacementOutput() {
		return status == Status.SUCCESS && !output.isBlank();
	}

	public boolean hasReport() {
		return status == Status.REPORT || !report.isBlank();
	}

	@Override
	public String toString() {
		return "UserToolResult [status=" + status + ", warnings=" + warnings + ", error=" + error
				+ ", outputLength=" + output.length() + "]";
	}
}

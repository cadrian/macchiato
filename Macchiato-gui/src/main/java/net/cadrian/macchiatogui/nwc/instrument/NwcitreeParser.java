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
package net.cadrian.macchiatogui.nwc.instrument;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.cadrian.macchiato.common.parser.ParserBuffer;
import net.cadrian.macchiato.common.parser.ParserException;
import net.cadrian.macchiato.common.parser.Position;

/**
 * Recursive-descent parser for NWC .nwcitree instrument tree files.
 */
public final class NwcitreeParser {

	private static final int DYNAMICS_COUNT = 8;

	private final ParserBuffer buffer;
	private final String sourceName;
	private final Map<String, BranchProperties> branches = new HashMap<>();
	private final List<InstrumentDefinition> definitions = new ArrayList<>();
	private BranchProperties rootProperties = BranchProperties.defaults();
	private String currentBranch = "";

	private NwcitreeParser(final String path, final Reader reader) throws IOException {
		buffer = new ParserBuffer(path, reader);
		sourceName = path == null ? "<instrument tree>" : path;
	}

	public static List<InstrumentDefinition> parse(final Path path) throws IOException {
		try (InputStream in = Files.newInputStream(path)) {
			return parse(path.toString(), new InputStreamReader(in, StandardCharsets.ISO_8859_1));
		}
	}

	public static List<InstrumentDefinition> parse(final String name, final Reader reader) throws IOException {
		final NwcitreeParser parser = new NwcitreeParser(name, reader);
		parser.parseTree();
		return List.copyOf(parser.definitions);
	}

	public static List<InstrumentDefinition> parseResource(final String resourcePath) throws IOException {
		try (InputStream in = NwcitreeParser.class.getResourceAsStream(resourcePath)) {
			if (in == null) {
				throw new IOException("Missing instrument tree resource: " + resourcePath);
			}
			return parse(resourcePath, new InputStreamReader(in, StandardCharsets.ISO_8859_1));
		}
	}

	private void parseTree() {
		while (!buffer.off()) {
			skipLineStart();
			if (buffer.off()) {
				break;
			}
			if (buffer.current() == '\\') {
				parseBranch();
			} else {
				parseInstrument();
			}
			expectEndOfLine();
		}
	}

	private void skipLineStart() {
		while (!buffer.off()) {
			final char c = buffer.current();
			if (c == ' ' || c == '\t') {
				buffer.next();
			} else if (c == '\r' || c == '\n') {
				buffer.next();
			} else if (c == '#') {
				skipToEndOfLine();
				if (!buffer.off()) {
					buffer.next();
				}
			} else {
				return;
			}
		}
	}

	private void parseBranch() {
		buffer.next(); // leading '\'
		final StringBuilder pathBuilder = new StringBuilder();
		while (!buffer.off() && buffer.current() != '=' && !isEndOfLine(buffer.current())) {
			pathBuilder.append(buffer.current());
			buffer.next();
		}
		final String branchPath = pathBuilder.toString().trim();
		BranchProperties properties = branchPath.isEmpty() ? rootProperties.copy()
				: inheritedBranchProperties(branchPath).copy();
		if (!buffer.off() && buffer.current() == '=') {
			buffer.next();
			properties = parsePropertyAssignments(properties, true);
		}
		if (branchPath.isEmpty()) {
			rootProperties = properties;
			branches.put("", properties);
		} else {
			branches.put(branchPath, properties);
		}
		currentBranch = branchPath;
	}

	private BranchProperties inheritedBranchProperties(final String branchPath) {
		final int separator = branchPath.lastIndexOf('\\');
		if (separator > 0) {
			final String parent = branchPath.substring(0, separator);
			final BranchProperties parentProperties = branches.get(parent);
			if (parentProperties != null) {
				return parentProperties;
			}
		}
		return rootProperties;
	}

	private void parseInstrument() {
		final StringBuilder nameBuilder = new StringBuilder();
		while (!buffer.off() && buffer.current() != '=' && !isEndOfLine(buffer.current())) {
			nameBuilder.append(buffer.current());
			buffer.next();
		}
		final String name = nameBuilder.toString().trim();
		if (name.isEmpty()) {
			throw error("Expected instrument name");
		}
		if (buffer.off() || buffer.current() != '=') {
			throw error("Expected '=' after instrument name");
		}
		buffer.next();
		skipHorizontalSpaces();
		final int patch = readBoundedInteger(0, 127, "patch");
		BranchProperties properties = branchProperties().copy();
		if (!buffer.off() && buffer.current() == ',') {
			buffer.next();
			properties = parsePropertyAssignments(properties, false);
		}
		definitions.add(new InstrumentDefinition(name, currentBranch, patch, properties.hasBank(), properties.bankMSB,
				properties.bankLSB, properties.transposition, properties.dynVel));
	}

	private BranchProperties branchProperties() {
		return branches.getOrDefault(currentBranch, rootProperties);
	}

	private BranchProperties parsePropertyAssignments(final BranchProperties initial, final boolean allowEmpty) {
		BranchProperties result = initial;
		boolean first = true;
		while (true) {
			skipHorizontalSpaces();
			if (buffer.off() || isEndOfLine(buffer.current())) {
				if (first && !allowEmpty) {
					throw error("Expected instrument property");
				}
				break;
			}
			first = false;
			final String property = parseIdentifier();
			skipHorizontalSpaces();
			if (buffer.off() || buffer.current() != '(') {
				throw error("Expected '(' after instrument property " + property);
			}
			buffer.next();
			result = parsePropertyValue(result, property);
			skipHorizontalSpaces();
			if (buffer.off() || buffer.current() != ')') {
				throw error("Expected ')' after instrument property " + property);
			}
			buffer.next();
			skipHorizontalSpaces();
			if (!buffer.off() && buffer.current() == ',') {
				buffer.next();
				continue;
			}
			break;
		}
		return result;
	}

	private BranchProperties parsePropertyValue(final BranchProperties properties, final String property) {
		BranchProperties result = properties;
		switch (property.toLowerCase()) {
		case "bank": {
			final int msb = readBoundedInteger(0, 127, "bank MSB");
			expectComma("bank MSB");
			final int lsb = readBoundedInteger(0, 127, "bank LSB");
			result = properties.withBank(msb, lsb);
			break;
		}
		case "dynvel": {
			final List<Integer> values = new ArrayList<>();
			for (int i = 0; i < DYNAMICS_COUNT; i++) {
				if (i > 0) {
					expectComma("dynamic velocity");
				}
				values.add(readBoundedInteger(0, 127, "dynamic velocity"));
			}
			result = properties.withDynVel(values);
			break;
		}
		case "trans": {
			final int transposition = readInteger("transposition");
			result = properties.withTransposition(transposition);
			break;
		}
		default:
			throw error("Unknown instrument property: " + property);
		}
		return result;
	}

	private void expectComma(final String context) {
		skipHorizontalSpaces();
		if (buffer.off() || buffer.current() != ',') {
			throw error("Expected ',' after " + context);
		}
		buffer.next();
		skipHorizontalSpaces();
	}

	private String parseIdentifier() {
		final StringBuilder result = new StringBuilder();
		while (!buffer.off() && isIdentifierCharacter(buffer.current())) {
			result.append(buffer.current());
			buffer.next();
		}
		if (result.isEmpty()) {
			throw error("Expected property identifier");
		}
		return result.toString();
	}

	private int readBoundedInteger(final int min, final int max, final String description) {
		final int value = readInteger(description);
		if (value < min || value > max) {
			throw error(description + " out of range: " + value);
		}
		return value;
	}

	private int readInteger(final String description) {
		skipHorizontalSpaces();
		if (buffer.off()) {
			throw error("Expected " + description);
		}
		final char c = buffer.current();
		if (c != '-' && !Character.isDigit(c)) {
			throw error("Expected " + description);
		}
		final BigInteger value = buffer.readBigInteger();
		try {
			return value.intValueExact();
		} catch (final ArithmeticException e) {
			throw error(description + " out of integer range", e);
		}
	}

	private void expectEndOfLine() {
		skipHorizontalSpaces();
		if (buffer.off()) {
			return;
		}
		if (!isEndOfLine(buffer.current())) {
			throw error("Unexpected character at end of line");
		}
	}

	private void skipHorizontalSpaces() {
		while (!buffer.off() && (buffer.current() == ' ' || buffer.current() == '\t')) {
			buffer.next();
		}
	}

	private void skipToEndOfLine() {
		while (!buffer.off() && !isEndOfLine(buffer.current())) {
			buffer.next();
		}
	}

	private static boolean isEndOfLine(final char c) {
		return c == '\r' || c == '\n';
	}

	private static boolean isIdentifierCharacter(final char c) {
		return c != '(' && c != ')' && c != ',' && c != '=' && c != '\\' && !isEndOfLine(c);
	}

	private ParserException error(final String message) {
		return new ParserException(errorMessage(message, buffer.position()));
	}

	private ParserException error(final String message, final Throwable cause) {
		return new ParserException(errorMessage(message, buffer.position()), cause);
	}

	private String errorMessage(final String message, final Position position) {
		return sourceName + ": " + message + " at offset " + position.offset;
	}

	private static final class BranchProperties {
		private final boolean hasBank;
		private final int bankMSB;
		private final int bankLSB;
		private final int transposition;
		private final List<Integer> dynVel;

		private BranchProperties(final boolean hasBank, final int bankMSB, final int bankLSB, final int transposition,
				final List<Integer> dynVel) {
			this.hasBank = hasBank;
			this.bankMSB = bankMSB;
			this.bankLSB = bankLSB;
			this.transposition = transposition;
			this.dynVel = dynVel;
		}

		static BranchProperties defaults() {
			return new BranchProperties(false, 0, 0, 0, List.of(10, 30, 45, 60, 75, 92, 108, 127));
		}

		boolean hasBank() {
			return hasBank;
		}

		BranchProperties copy() {
			return new BranchProperties(hasBank, bankMSB, bankLSB, transposition, dynVel);
		}

		BranchProperties withBank(final int msb, final int lsb) {
			return new BranchProperties(true, msb, lsb, transposition, dynVel);
		}

		BranchProperties withTransposition(final int value) {
			return new BranchProperties(hasBank, bankMSB, bankLSB, value, dynVel);
		}

		BranchProperties withDynVel(final List<Integer> values) {
			return new BranchProperties(hasBank, bankMSB, bankLSB, transposition, List.copyOf(values));
		}
	}

}

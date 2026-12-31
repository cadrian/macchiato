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
package net.cadrian.macchiatogui.nwc.parser;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.common.parser.ParserBuffer;
import net.cadrian.macchiato.common.parser.ParserException;
import net.cadrian.macchiato.common.parser.Position;

public class NwcTextParser {

	private static final Logger LOGGER = LoggerFactory.getLogger(NwcTextParser.class);

	private final ParserBuffer buffer;

	public NwcTextParser(final String path) throws IOException {
		buffer = ParserBuffer.getParserBuffer(path);
	}

	public NwcTextParser(final Reader reader) throws IOException {
		buffer = ParserBuffer.getParserBuffer(stripBom(reader));
	}

	public static NwcText parseString(final String text) throws IOException {
		return new NwcTextParser(new StringReader(text)).parse();
	}

	private static Reader stripBom(final Reader reader) throws IOException {
		final PushbackReader result = new PushbackReader(reader, 1);
		final int first = result.read();
		if (first != -1 && first != '\uFEFF') {
			result.unread(first);
		}
		return result;
	}

	public NwcText parse() {
		final String header = parseBanner("header");

		final List<NwcTextElement> elements = new ArrayList<>();
		while (!buffer.off() && buffer.current() == '|') {
			elements.add(parseElement());
		}

		final String footer = parseBanner("footer");
		if (!buffer.off()) {
			throw new ParserException(error("Unexpected data after footer", buffer.position()));
		}

		final NwcText nwcText = new NwcText(header, footer);
		for (final NwcTextElement element : elements) {
			nwcText.addElement(element);
		}
		return nwcText;
	}

	private String parseBanner(final String tag) {
		LOGGER.debug("<-- {}: {}", tag, buffer.position());
		final String result;

		if (buffer.off()) {
			throw new ParserException(error("No " + tag + " found", buffer.position()));
		}
		if (buffer.current() != '!') {
			throw new ParserException(error("Invalid " + tag, buffer.position()));
		}

		buffer.next();
		final StringBuilder sb = new StringBuilder();
		while (!isEndOfLine()) {
			sb.append(buffer.current());
			buffer.next();
		}
		buffer.next();
		result = sb.toString();

		LOGGER.debug("--> {}", result);
		return result;
	}

	private boolean isEndOfLine() {
		final Position p = buffer.position();
		if (buffer.off()) {
			return true;
		}
		if (buffer.current() == '\r') {
			buffer.next();
			if (buffer.off()) {
				throw new ParserException(error("Unexpected end of file after CR", p));
			}
		}
		if (buffer.current() == '\n') {
			return true;
		}
		buffer.rewind(p);
		return false;
	}

	private NwcTextElement parseElement() {
		LOGGER.debug("<-- {}", buffer.position());
		final NwcTextElement result;

		final Position startPosition = buffer.position();

		if (buffer.off()) {
			throw new ParserException(error("Unexpected end of file while parsing element", buffer.position()));
		}
		if (buffer.current() != '|') {
			throw new ParserException(error("Invalid element start", buffer.position()));
		}
		buffer.next();
		if (buffer.off()) {
			throw new ParserException(error("Unexpected end of file after element start", buffer.position()));
		}
		final String elementType = readIdentifier();
		if (elementType == null || elementType.isBlank()) {
			throw new ParserException(error("Invalid element type", buffer.position()));
		}

		LOGGER.debug("Element type: {}", elementType);
		if (elementType.equals("User")) {
			if (buffer.off() || buffer.current() != '|') {
				throw new ParserException(error("Invalid User element", buffer.position()));
			}
			buffer.next();
			final StringBuilder sb = new StringBuilder();
			while (!isEndOfLine() && buffer.current() != '|') {
				sb.append(buffer.current());
				buffer.next();
			}
			final String tag = sb.toString();
			LOGGER.debug("User tag: {}", tag);
			result = new NwcTextElement(elementType, tag, startPosition);
		} else {
			result = new NwcTextElement(elementType, startPosition);
		}

		while (!buffer.off() && !isEndOfLine()) {
			if (buffer.current() != '|') {
				throw new ParserException(error("Invalid character in element", buffer.position()));
			}
			buffer.next();
			if (isEndOfLine()) {
				break;
			}
			final String identifier = readIdentifier();
			if (identifier == null) {
				throw new ParserException(error("Expected identifier in element", buffer.position()));
			}
			if (buffer.off() || buffer.current() != ':') {
				throw new ParserException(error("Expected ':' after identifier in element", buffer.position()));
			}
			buffer.next();
			if (buffer.off()) {
				throw new ParserException(
						error("Unexpected end of file after identifier in element", buffer.position()));
			}
			final NwcTextValue value = switch (identifier) {
			case "Pos", "Pos2" -> parseSpecial(NwcTextValue.Type.POSITION, false);
			case "Dur", "Dur2", "Base" -> parseSpecial(NwcTextValue.Type.DURATION, false);
			case "Signature" -> parseSpecial(NwcTextValue.Type.SIGNATURE, false);
			case "Endings" -> parseSpecial(NwcTextValue.Type.SPECIAL, false);
			default -> parseValue(NwcTextValue.Type.SPECIAL, false);
			};
			if (buffer.off()) {
				throw new ParserException(
						error("Unexpected end of file after identifier in element", buffer.position()));
			}
			try {
				result.addValue(identifier, value);
			} catch (final IllegalArgumentException e) {
				throw new ParserException(error(e.getMessage(), buffer.position()), e);
			}
		}
		buffer.next(); // Skip the end of line character

		LOGGER.debug("--> {}", result);
		return result;
	}

	private NwcTextValue parseValue(final NwcTextValue.Type type, final boolean inSpecial) {
		LOGGER.debug("<-- {}", buffer.position());
		final NwcTextValue result;

		if (buffer.off()) {
			throw new ParserException(error("Unexpected end of file while parsing value", buffer.position()));
		}
		result = switch (buffer.current()) {
		case '"' -> parseString();
		case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> parseNumbers();
		default -> parseSpecial(type, inSpecial);
		};

		LOGGER.debug("--> {}", result);
		return result;
	}

	private NwcTextValue parseString() {
		final NwcTextValue result;

		final Position startPosition = buffer.position();

		final String string = buffer.readString();
		result = new NwcTextValue(NwcTextValue.Type.STRING, string, startPosition);

		LOGGER.debug("--> {}", result);
		return result;
	}

	private NwcTextValue parseSpecial(final NwcTextValue.Type type, final boolean inSpecial) {
		LOGGER.debug("<-- {}", buffer.position());
		final NwcTextValue result;

		final Position startPosition = buffer.position();

		final List<NwcTextSpecial<?>> values = new ArrayList<>();
		values.add(parseSpecialValue(type));
		while (!buffer.off() && !inSpecial && buffer.current() == ',') {
			buffer.next();
			values.add(parseSpecialValue(type));
		}
		result = new NwcTextValue(type, values, startPosition);
		LOGGER.debug("--> {}", result);
		return result;
	}

	private NwcTextSpecial<?> parseSpecialValue(final NwcTextValue.Type type) {
		LOGGER.debug("<-- {}", buffer.position());
		final NwcTextSpecial<?> result;

		final Position startPosition = buffer.position();

		final String value = readSpecial();
		if (value == null) {
			throw new ParserException(error("Invalid value", buffer.position()));
		}
		if (buffer.off()) {
			throw new ParserException(error("Unexpected end of file after value", buffer.position()));
		}
		if (buffer.current() == '=') {
			buffer.next();
			if (buffer.off()) {
				throw new ParserException(error("Unexpected end of file after '='", buffer.position()));
			}
			final NwcTextValue val = parseValue(type, true);
			if (val == null) {
				throw new ParserException(error("Invalid value after '='", buffer.position()));
			}
			result = new NwcTextProperty(value, val, startPosition);
		} else {
			result = new NwcTextString(value, startPosition);
		}

		LOGGER.debug("--> {}", result);
		return result;
	}

	private NwcTextValue parseNumbers() {
		LOGGER.debug("<-- {}", buffer.position());
		final NwcTextValue result;

		final Position startPosition = buffer.position();

		final List<BigDecimal> numbers = new ArrayList<>();
		BigDecimal number = buffer.readBigDecimal();
		if (number == null) {
			throw new ParserException(error("Invalid number format", buffer.position()));
		}
		numbers.add(number);
		boolean done = false;
		while (!buffer.off() && buffer.current() == ',' && !done) {
			final Position p = buffer.position();
			buffer.next();
			if (buffer.off()) {
				throw new ParserException(error("Invalid number format", p));
			}
			switch (buffer.current()) {
			case '-':
			case '0':
			case '1':
			case '2':
			case '3':
			case '4':
			case '5':
			case '6':
			case '7':
			case '8':
			case '9':
				number = buffer.readBigDecimal();
				if (number == null) {
					throw new ParserException(error("Invalid number format", buffer.position()));
				}
				numbers.add(number);
				break;
			default:
				buffer.rewind(p);
				done = true;
				break;
			}
		}
		result = new NwcTextValue(NwcTextValue.Type.NUMBER, numbers, startPosition);

		LOGGER.debug("--> {}", result);
		return result;
	}

	private String readSpecial() {
		LOGGER.debug("<-- {}", buffer.position());
		final String result;

		final StringBuilder sb = new StringBuilder();
		while (!isEndOfLine() && buffer.current() != ',' && buffer.current() != '=' && buffer.current() != '|') {
			sb.append(buffer.current());
			buffer.next();
		}
		result = sb.toString();

		LOGGER.debug("--> {}", result);
		return result;
	}

	private String readIdentifier() {
		LOGGER.debug("<-- {}", buffer.position());
		final char first = buffer.current();
		if (!Character.isJavaIdentifierStart(first)) {
			LOGGER.debug("--> null");
			return null;
		}
		buffer.next();
		final StringBuilder result = new StringBuilder().append(first);
		boolean more = true;
		do {
			if (buffer.off()) {
				more = false;
			} else {
				final char c = buffer.current();
				if (Character.isJavaIdentifierPart(c)) {
					result.append(c);
					buffer.next();
				} else {
					more = false;
				}
			}
		} while (more);
		LOGGER.debug("--> {}", result);
		return result.toString();
	}

	public String error(final String message, final Position... positions) {
		try {
			return buffer.error(message, positions);
		} catch (final IOException e) {
			LOGGER.error("error could not be displayed", e);
			return message;
		}
	}

}

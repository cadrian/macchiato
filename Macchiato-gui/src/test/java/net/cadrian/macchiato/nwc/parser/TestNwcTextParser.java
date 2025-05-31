package net.cadrian.macchiato.nwc.parser;

public class TestNwcTextParser {

	public static void main(final String... args) {
		final String path = args[0];
		try {
			final NwcTextParser parser = new NwcTextParser(path);
			final NwcText nwcText = parser.parse();
			System.out.println("Parsed NWC Text: " + nwcText);
		} catch (final Exception e) {
			System.err.println("Error parsing NWC text: " + e.getMessage());
			e.printStackTrace();
		}
	}

}

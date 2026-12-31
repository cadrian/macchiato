/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TestKeySignature {

	@Test
	public void copyPreservesAllAccidentals() {
		final KeySignature source = new KeySignature();
		source.setC(Accidental.SHARP);
		source.setF(Accidental.SHARP);
		source.setTonic(Tonic.B);
		final KeySignature copy = new KeySignature(source);
		assertEquals(Accidental.SHARP, copy.getC());
		assertEquals(Accidental.SHARP, copy.getF());
		assertEquals(Tonic.B, copy.getTonic());
	}

}

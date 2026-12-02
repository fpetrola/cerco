package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DigestTest {

  @Test
  void theSha256OfTheTextInHex() {
    assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Digest.of("abc").hex());
  }

  @Test
  void itsFirstEightBytesAsOneNumber() {
    assertEquals(0xba7816bf8f01cfeaL, Digest.of("abc").head());
  }
}

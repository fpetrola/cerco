package com.fpetrola.cerco.model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** The SHA-256 of some bytes: what the approval signs, what the witness remembers of each file. */
public record Digest(byte[] bytes) {

  public static Digest of(String text) {
    return new Digest(text.getBytes(StandardCharsets.UTF_8));
  }

  public String hex() {
    return HexFormat.of().formatHex(sha256());
  }

  /** The first eight bytes of the digest as one number: a short name for what was digested, as the rules key it. */
  public long head() {
    return ByteBuffer.wrap(sha256()).getLong();
  }

  private byte[] sha256() {
    try {
      return MessageDigest.getInstance("SHA-256").digest(bytes);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is part of every JVM", e);
    }
  }
}

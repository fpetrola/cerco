package com.fpetrola.cerco.io;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Everything a pipe has to say, read to its end. */
public record StdinText(InputStream in) {

  public String text() {
    return new Attempt("could not read the hook input").get(() -> new String(in.readAllBytes(),
        StandardCharsets.UTF_8));
  }
}

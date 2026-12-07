package com.fpetrola.cerco.rules;

/** Text as a finding shows it: on one line, and cut with an ellipsis past seventy characters. */
record Clipped(String text) {
  private static final int LIMIT = 70;

  String shown() {
    String flat = text.replaceAll("\\s+", " ");
    return flat.length() <= LIMIT ? flat : flat.substring(0, LIMIT - 3) + "...";
  }
}

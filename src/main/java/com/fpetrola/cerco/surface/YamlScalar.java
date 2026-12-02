package com.fpetrola.cerco.surface;

/** A text as the seal writes it in YAML: between double quotes, with backslashes and quotes escaped. */
record YamlScalar(String text) {

  String quoted() {
    return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  /** The text a quoted scalar says; the text itself when it is not quoted. */
  String unquoted() {
    return text.startsWith("\"") && text.endsWith("\"") && text.length() > 1
        ? text.substring(1, text.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\") : text;
  }
}

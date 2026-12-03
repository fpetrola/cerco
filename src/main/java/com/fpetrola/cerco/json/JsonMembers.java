package com.fpetrola.cerco.json;

/**
 * A JSON object as it is written, member by member in the order they were added, so what a hook prints on stdout
 * reads the same every time. Each {@code with} gives a new object and leaves this one as it was. Members only come
 * in through {@code with}, quoted here, so the text is always valid JSON.
 */
public final class JsonMembers {
  /** The members written so far, comma-separated, without the braces. */
  private final String written;

  /** The empty object. */
  public JsonMembers() {
    this("");
  }

  private JsonMembers(String written) {
    this.written = written;
  }

  public JsonMembers with(String name, String value) {
    return added(name, new JsonQuote(value).quoted());
  }

  public JsonMembers with(String name, JsonMembers object) {
    return added(name, object.text());
  }

  public String text() {
    return "{" + written + "}";
  }

  private JsonMembers added(String name, String json) {
    String member = new JsonQuote(name).quoted() + ":" + json;
    return new JsonMembers(written.isEmpty() ? member : written + "," + member);
  }
}

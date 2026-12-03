package com.fpetrola.cerco.json;

import java.util.ArrayList;
import java.util.List;

/**
 * A JSON object as it is written, member by member in the order they were added, so what a hook prints on stdout
 * reads the same every time. Each {@code with} gives a new object and leaves this one as it was. Members only come
 * in through {@code with}, quoted here, so the text is always valid JSON.
 */
public final class JsonObjectText {
  private final List<String> written;

  /** The empty object. */
  public JsonObjectText() {
    this(List.of());
  }

  private JsonObjectText(List<String> written) {
    this.written = List.copyOf(written);
  }

  public JsonObjectText with(String name, String value) {
    return added(name, new JsonQuote(value).quoted());
  }

  public JsonObjectText with(String name, JsonObjectText object) {
    return added(name, object.text());
  }

  public String text() {
    return "{" + String.join(",", written) + "}";
  }

  private JsonObjectText added(String name, String json) {
    List<String> more = new ArrayList<>(written);
    more.add(new JsonQuote(name).quoted() + ":" + json);
    return new JsonObjectText(more);
  }
}

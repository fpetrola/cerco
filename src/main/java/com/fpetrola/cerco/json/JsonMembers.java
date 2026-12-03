package com.fpetrola.cerco.json;

import java.util.ArrayList;
import java.util.List;

/**
 * A JSON object as it is written, member by member in the order they were added, so what a hook prints on stdout
 * reads the same every time. Each {@code with} gives a new object and leaves this one as it was.
 */
public record JsonMembers(List<String> written) {

  public JsonMembers() {
    this(List.of());
  }

  public JsonMembers {
    written = List.copyOf(written);
  }

  public JsonMembers with(String name, String value) {
    return added(name, new JsonQuote(value).quoted());
  }

  public JsonMembers with(String name, JsonMembers object) {
    return added(name, object.text());
  }

  public String text() {
    return "{" + String.join(",", written) + "}";
  }

  private JsonMembers added(String name, String json) {
    List<String> more = new ArrayList<>(written);
    more.add(new JsonQuote(name).quoted() + ":" + json);
    return new JsonMembers(more);
  }
}

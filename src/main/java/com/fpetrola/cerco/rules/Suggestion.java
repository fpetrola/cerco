package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Offer;
import com.fpetrola.cerco.project.Operation;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A type of the project a message shows as the one that fits: its name short of its package, then its parts when it
 * is a record or offers nothing, or else what it offers, without bodies and clipped.
 */
record Suggestion(Declared type) {

  String text() {
    List<Offer> offered = type.offers();
    String shown = type.isRecord() || offered.isEmpty() ? parts() : offers(offered);
    return "`" + new Clipped(shown).shown() + "`";
  }

  /** The full name without the package: `Ledger.Entry`. */
  private String shortName() {
    String home = type.home();
    return home.isEmpty() ? type.qualified() : type.qualified().substring(home.length() + 1);
  }

  private String parts() {
    return shortName() + "(" + type.fields().entrySet().stream().map(Suggestion::typed)
        .collect(Collectors.joining(", ")) + ")";
  }

  private String offers(List<Offer> offered) {
    return shortName() + " { " + offered.stream().map(Offer::operation).map(Suggestion::signature)
        .collect(Collectors.joining(" ")) + " }";
  }

  private static String typed(Map.Entry<String, String> field) {
    return field.getValue() + " " + field.getKey();
  }

  private static String signature(Operation operation) {
    return operation.returns() + " " + operation.name() + "(" + IntStream.range(0, operation.parameters().size())
        .mapToObj(at -> operation.parameters().get(at) + named(operation, at)).collect(Collectors.joining(", "))
        + ");";
  }

  /** The name of a parameter after its type, when the index knows it. */
  private static String named(Operation operation, int at) {
    return at < operation.parameterNames().size() ? " " + operation.parameterNames().get(at) : "";
  }
}

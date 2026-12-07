package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.ConceptWord;
import com.fpetrola.cerco.project.Declared;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A name a message offers for the model that is missing, always said as a suggestion: the agent is to judge it, not
 * copy it. Each rule of the model names in its own way (plan of the second grammar step, D11); the ways are here so
 * that no rule builds a name by hand.
 */
record SuggestedName(String name, String marked) {
  private static final String SUGGESTED = "a suggested name";
  private static final String WEAK = "a weak suggestion";
  private static final Set<String> STATES = Set.of("Status", "State", "Mode", "Kind", "Type", "Phase");
  private static final Pattern PREPOSITION = Pattern.compile("(?<=[a-z0-9])(Of|For|In|On)$");
  private static final Pattern FIRST_WORD = Pattern.compile("^[a-z0-9]+");

  /** A field some method assigns, asked across methods: a state object for its class (`Order.status`: OrderState). */
  static SuggestedName state(String type, String field) {
    return new SuggestedName(type + role(field) + "State", SUGGESTED);
  }

  /** A field fixed at construction, asked across methods: a strategy for its class. */
  static SuggestedName strategy(String type, String field) {
    return new SuggestedName(type + role(field) + "Strategy", SUGGESTED);
  }

  /** A primitive that travels by name: the name as a type, short of the suffix that says which part (`ruleId`). */
  static SuggestedName concept(String name) {
    return new SuggestedName(new ConceptWord(name).typeName(), SUGGESTED);
  }

  /** A part of a type the project declares, named by the type and the part: `Rule` and `id` give `RuleId`. */
  static SuggestedName part(Declared whole, String part) {
    return new SuggestedName(whole.name() + capitalized(part), SUGGESTED);
  }

  /** Parameters that travel together: the word they all start with, or the project type among them, + Context. */
  static Optional<SuggestedName> group(List<String> names, Optional<String> projectType) {
    Optional<String> common = names.stream().findFirst().flatMap(first -> FIRST_WORD.matcher(first).results()
        .findFirst()).map(found -> found.group())
        .filter(word -> names.stream().allMatch(name -> name.startsWith(word) && !name.equals(word)));
    return common.map(SuggestedName::capitalized).or(() -> projectType)
        .map(word -> new SuggestedName(word + "Context", WEAK));
  }

  /** An operation a family lacks, named after the member that asks most: `areaOf` asks for `area()`. */
  static SuggestedName operation(String member) {
    return new SuggestedName(PREPOSITION.matcher(member).replaceFirst("") + "()", SUGGESTED);
  }

  /** As a message says it: the name, and that it is only a suggestion. */
  String said() {
    return "`" + name + "` (" + marked + ")";
  }

  /** The field's word in singular, or nothing when it only says the class has a state (`status`, `mode`). */
  private static String role(String field) {
    String word = capitalized(singular(field));
    return STATES.contains(word) ? "" : word;
  }

  private static String singular(String word) {
    if (word.endsWith("ies")) {
      return word.substring(0, word.length() - 3) + "y";
    }
    return word.endsWith("s") && !word.endsWith("ss") && !word.endsWith("us") ? word.substring(0, word.length() - 1)
        : word;
  }

  private static String capitalized(String name) {
    return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}

package com.fpetrola.cerco.project;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A name read as the concept it stands for: `ruleId` is the `rule` concept with a suffix that says which part of it
 * (Id, Name, Key, Code, Type, Path, Size). The one place that reading is written, for the index and for the rules.
 */
public record ConceptWord(String word) {
  private static final List<String> SUFFIXES = List.of("Id", "Name", "Key", "Code", "Type", "Path", "Size");
  private static final Pattern SUFFIX = Pattern.compile("(?<=[a-z0-9])(" + String.join("|", SUFFIXES) + ")$");

  /** The word short of its suffix: `ruleId` is `rule`; `id` alone stays `id`. */
  public String stem() {
    return SUFFIX.matcher(word).replaceFirst("");
  }

  /** Whether the word names a part of its concept by a suffix: `ruleId` does, `rule` does not. */
  public boolean suffixed() {
    return !stem().equals(word);
  }

  /** The type the concept would be: `ruleId` and `rule` are `Rule`. */
  public String typeName() {
    return capitalized(stem());
  }

  /** The type names it could mean, the whole word first: `RuleId`, then `Rule`. */
  public List<String> typeNames() {
    return List.of(capitalized(word), typeName()).stream().distinct().toList();
  }

  /** Whether the word is itself one of the suffixes, a part a concept can have: `id`, `name`, `path`... */
  public boolean part() {
    return SUFFIXES.contains(capitalized(word));
  }

  private static String capitalized(String name) {
    return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}

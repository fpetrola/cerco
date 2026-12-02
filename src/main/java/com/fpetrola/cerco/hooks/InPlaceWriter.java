package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.Set;

/** A stream editor told to edit in place ({@code sed -i}, {@code perl -pi}, {@code --in-place}). */
record InPlaceWriter() implements Writer {
  private static final Set<String> EDITORS = Set.of("sed", "perl");

  @Override
  public boolean writes(String head, List<String> words) {
    return EDITORS.contains(head)
        && words.stream().anyMatch(word -> word.matches("-[a-zA-Z]*i[a-zA-Z]*(=.*)?|--in-place(=.*)?"));
  }
}

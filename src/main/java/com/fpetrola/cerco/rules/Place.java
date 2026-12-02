package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Where;

/** Where a rule saw something: the file, the line, and the member it sits in, as the baseline names it. */
public interface Place {
  /** What a finding about something public adds: who uses it from outside is seen only through a test. */
  String FOR_OUTSIDERS = "; if a consumer outside this project uses it, write a test that uses it the same way";

  Where where();

  default String file() {
    return where().file();
  }

  default int line() {
    return where().line();
  }

  default String member() {
    return where().member();
  }

  /** A finding of a rule at this place, keyed by its member and what the rule remembers about it here. */
  default Finding finding(String rule, String detail, String... spot) {
    return where().finding(rule, detail, spot);
  }
}

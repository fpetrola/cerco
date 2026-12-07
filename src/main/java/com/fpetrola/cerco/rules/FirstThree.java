package com.fpetrola.cerco.rules;

import java.util.List;

/** The first three of a list as a message says them, and how many more there are. */
record FirstThree(List<String> all) {
  private static final int SHOWN = 3;

  String said() {
    String shown = String.join(", ", all.subList(0, Math.min(SHOWN, all.size())));
    return all.size() > SHOWN ? shown + " and " + (all.size() - SHOWN) + " more" : shown;
  }
}

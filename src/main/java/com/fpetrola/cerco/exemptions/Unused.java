package com.fpetrola.cerco.exemptions;

import java.util.List;

/**
 * What a run makes of a signed exemption that covered nothing: over the whole project it is stale, since an
 * exemption protecting nothing is only hiding the next violation; over a part, the run did not see what it covers.
 */
public enum Unused {
  STALE {
    @Override
    void judge(Exemption exemption, String line, List<String> notes, List<String> problems) {
      problems.add("exemption " + exemption.describe() + " covers nothing any more; remove it");
    }
  },
  UNSEEN {
    @Override
    void judge(Exemption exemption, String line, List<String> notes, List<String> problems) {
      notes.add(line);
    }
  };

  /** Says it, among the notes or the problems; {@code line} is the note an exemption in force gets. */
  abstract void judge(Exemption exemption, String line, List<String> notes, List<String> problems);
}

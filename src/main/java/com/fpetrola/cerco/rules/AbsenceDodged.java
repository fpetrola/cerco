package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.MissingModel;

/**
 * What the three candidates about a dodged absence share: the model they suspect and what is no fix for any of them.
 * Each is the absence decided far from where it is born, by a question, a null or a value that means "none".
 */
final class AbsenceDodged {
  private static final String NOT_A_FIX = "another of the three: an Optional asked and taken, an Optional turned back "
      + "into null, a value that means none; or a boolean found carried next to the value";

  /** The diagnosis of one of the three: the absence is a variant that others decide on. */
  Diagnosis diagnosis() {
    return new Diagnosis(NOT_A_FIX, new Hypothesis(MissingModel.VARIATION_AS_DATA,
        "whether there is an answer is decided by whoever receives it",
        "decide where the absence is born: map / orElseGet / ifPresentOrElse on the Optional, or an object for the "
            + "case of no answer"));
  }
}

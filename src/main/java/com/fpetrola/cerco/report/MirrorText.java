package com.fpetrola.cerco.report;

import com.fpetrola.cerco.engine.Survey.Surveyed;
import com.fpetrola.cerco.measure.Profile;
import com.fpetrola.cerco.measure.Profile.Measured;
import com.fpetrola.cerco.measure.Share;
import java.util.List;
import java.util.Locale;

/**
 * The mirror of a survey: per module, the measures of the Smalltalk corpus (s2) with s2's own row beside them. It
 * gates nothing; it shows where a project stands against a body of code that kept to objects. Written with
 * {@link Locale#ROOT}, so a report reads the same on every machine.
 */
final class MirrorText {
  private static final String SIZE_ROW = "%-40s %8s %16s %16s %16s %16s %12s %16s %16s %6s%n";
  private static final String S2 = "smalltalk (s2)";

  String render(List<Surveyed> modules) {
    StringBuilder out = new StringBuilder("\nmirror, per module, against the Smalltalk corpus (s2): instance methods "
        + "with a body, and p50/p90/p95/p99/max of each measure (constructors p95/p99/max); depth is the longest "
        + "chain of extends within the project\n\n");
    out.append(String.format(Locale.ROOT, SIZE_ROW, "module", "methods", "statements", "decisions", "parameters",
        "nesting", "constructor", "type-methods", "type-fields", "depth"));
    for (Surveyed module : modules) {
      Profile profile = module.profile();
      out.append(String.format(Locale.ROOT, SIZE_ROW, clipped(module.module()), profile.methods(),
          said(profile, Measured.STATEMENTS), said(profile, Measured.DECISIONS), said(profile, Measured.PARAMETERS),
          said(profile, Measured.NESTING), profile.spread(Measured.CONSTRUCTOR_PARAMETERS).tail(),
          said(profile, Measured.TYPE_METHODS), said(profile, Measured.TYPE_FIELDS), profile.depth()));
    }
    out.append(String.format(Locale.ROOT, SIZE_ROW, S2, "-", "-/-/8/15/-", "-/-/2/5/-", "-/-/-/3/-", "-", "-",
        "5/25/39/84/-", "-/-/5/8/-", "6"));
    return out.append(shares(modules)).toString();
  }

  /** The parts of each module, as percentages, then redefinitions per type decision and statics passing by name. */
  private String shares(List<Surveyed> modules) {
    StringBuilder out = new StringBuilder("\nmirror, shares per module (%), redefinitions per decision on a type, and "
        + "static methods that pass no-static-method only by the prefix of their name\n\n");
    out.append(String.format(Locale.ROOT, "%-40s", "module"));
    List.of(Share.values()).forEach(share -> out.append(share.headed(" %11s")));
    out.append(String.format(Locale.ROOT, " %13s %12s%n", "redef/typedec", "prefix-only"));
    for (Surveyed module : modules) {
      Profile profile = module.profile();
      out.append(String.format(Locale.ROOT, "%-40s", clipped(module.module())));
      List.of(Share.values()).forEach(share -> out.append(String.format(Locale.ROOT, " %11.1f",
          profile.share(share))));
      out.append(String.format(Locale.ROOT, " %13s %12d%n", profile.redefinitionsPerTypeDecision()
          .map(ratio -> String.format(Locale.ROOT, "%.1f", ratio)).orElse("-"), profile.prefixOnly()));
    }
    out.append(String.format(Locale.ROOT, "%-40s", S2));
    List.of(Share.values()).forEach(share -> out.append(String.format(Locale.ROOT, " %11s", share.smalltalk())));
    return out.append(String.format(Locale.ROOT, " %13s %12s%n", "52", "-")).toString();
  }

  private String said(Profile profile, Measured measured) {
    return profile.spread(measured).said();
  }

  /** A module's name as the other sections of the survey clip it. */
  private String clipped(String module) {
    return module.length() <= 40 ? module : "…" + module.substring(module.length() - 39);
  }
}

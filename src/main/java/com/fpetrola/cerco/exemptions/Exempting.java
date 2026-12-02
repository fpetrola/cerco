package com.fpetrola.cerco.exemptions;

import com.fpetrola.cerco.model.Finding;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Applies exemptions to fresh findings. An exemption past its limit is a problem; one that covers nothing is what
 * the run's {@link Unused} makes of it.
 */
public final class Exempting {
  private final List<Exemption> exemptions;
  private final Context context;

  public Exempting(List<Exemption> exemptions, Context context) {
    this.exemptions = exemptions;
    this.context = context;
  }

  public Applied apply(List<Finding> fresh, Unused unused) {
    Map<Exemption, Integer> matched = new LinkedHashMap<>();
    exemptions.forEach(exemption -> matched.put(exemption, 0));
    List<Finding> remaining = new ArrayList<>();
    List<Finding> exempted = new ArrayList<>();
    for (Finding finding : fresh) {
      Optional<Exemption> cover = exemptions.stream().filter(exemption -> exemption.matches(finding)).findFirst();
      cover.ifPresentOrElse(exemption -> {
        matched.merge(exemption, 1, Integer::sum);
        exempted.add(finding);
      }, () -> remaining.add(finding));
    }
    List<String> notes = new ArrayList<>();
    List<String> problems = new ArrayList<>();
    matched.forEach((exemption, count) -> judge(exemption, count, unused, notes, problems));
    return new Applied(remaining, exempted, notes, problems);
  }

  private void judge(Exemption exemption, int count, Unused unused, List<String> notes, List<String> problems) {
    Verdict verdict = exemption.limit().judge(context.withMatched(count));
    String line = exemption.describe() + ": covers " + count + ", " + verdict.note();
    if (verdict.expired()) {
      problems.add("exemption " + line + "; remove it or let a human renew it");
      return;
    }
    if (count == 0) {
      unused.judge(exemption, line, notes, problems);
      return;
    }
    notes.add(line);
  }
}

package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.form.AtLeast;
import com.fpetrola.cerco.form.NoneWithReason;
import com.fpetrola.cerco.form.PlacesExist;
import com.fpetrola.cerco.model.MissingModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Whether an autopsy form says enough to be filed. It cannot judge the analysis, only make sure there is one: a cause
 * in words of its own, places around the fix that were looked at and exist, the other places that share the cause,
 * the principle, and a rule proposed or a reason why none fits.
 */
public final class FormCheck {
  static final int CAUSE_LENGTH = 150;
  static final int PRINCIPLE_LENGTH = 40;
  private final ReferenceIndex references;
  private final Catalog catalog;
  private final Evidence evidence;

  /** With the rules the running cerco gates with, and the baseline that says what each one had marked. */
  public FormCheck(ReferenceIndex references, Catalog catalog, Set<String> rules, BaselineStore frozen) {
    this.references = references;
    this.catalog = catalog;
    this.evidence = new Evidence(references, catalog, rules, frozen);
  }

  public List<String> missing(Form form, Solved solved) {
    String cause = form.section(Form.CAUSE);
    List<String> missing = new ArrayList<>(new AtLeast(CAUSE_LENGTH).problems(cause,
        Form.CAUSE + ": what was missing from the model that let this shape appear"));
    if (!cause.isBlank() && catalog.causes().contains(catalog.normalized(cause))) {
      missing.add(Form.CAUSE + ": word for word the cause of an autopsy already filed; if it is the same cause, "
          + "say so with `same-as:` under " + Form.CANDIDATE + " and still describe this case");
    }
    missing.addAll(model(form.model()));
    missing.addAll(context(form.section(Form.CONTEXT), solved.files()));
    missing.addAll(new PlacesExist(evidence::places, 1).or(NoneWithReason.anyCase(PRINCIPLE_LENGTH))
        .problems(form.section(Form.ELSEWHERE), Form.ELSEWHERE + ": other places (path:line) where the same missing "
            + "model shows, or `none` with how you looked"));
    missing.addAll(new AtLeast(PRINCIPLE_LENGTH).problems(form.section(Form.PRINCIPLE),
        Form.PRINCIPLE + ": the design principle at stake"));
    missing.addAll(form.candidate().check(solved, form.section(Form.CANDIDATE), evidence));
    return missing;
  }

  private List<String> model(String named) {
    List<String> ids = Stream.of(MissingModel.values()).map(MissingModel::id).toList();
    return ids.contains(named) ? List.of() : List.of(Form.CAUSE + ": a line `" + Form.MODEL + " <id>` naming which "
        + "model was missing, one of " + String.join(", ", ids)
        + (named.isEmpty() ? "" : " (`" + named + "` is none of them)"));
  }

  private List<String> context(String text, Set<String> fixed) {
    Set<ReferenceIndex.Place> places = references.in(text);
    boolean around = places.stream().anyMatch(place -> !fixed.contains(place.file()));
    return places.size() >= 2 && around ? List.of() : List.of(Form.CONTEXT + ": at least two places (path:line, "
        + "relative to the project root, that exist) you read to understand why the code had this shape, at least "
        + "one of them outside the file(s) that were fixed");
  }
}

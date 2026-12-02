package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Bookkeeping;
import com.fpetrola.cerco.model.Ceilinged;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.MeasuredHarvest;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import java.util.List;

/**
 * A rule that measures sizes: each measured thing has a ceiling, the default one unless the baseline froze it higher,
 * and a frozen ceiling only ever comes down. Its run measures every file, and its harvest is the measures.
 */
public interface BudgetRule extends Rule {

  int ceiling();

  /** The sizes this rule measures in one file, every one of them. */
  List<Measure> measured(ParsedFile file);

  @Override
  default Inspection inspection(Project project) {
    return CollectingRun.of(this::measured, measures -> new MeasuredHarvest(id(), ceiling(), measures));
  }

  /** Its baseline keeps a ceiling per thing it froze over the default one. */
  @Override
  default Bookkeeping bookkeeping() {
    return new Ceilinged(ceiling());
  }
}

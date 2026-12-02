package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import java.util.List;

/**
 * A rule tried on some files as if they were the whole project: the project learns them all first, then one run of
 * the rule sees each, hears the tests, and answers with its findings as they stand with no baseline.
 */
public final class WholeProjectTrial {

  public List<Finding> of(Rule rule, List<ParsedFile> files) {
    return of(rule, files, List.of());
  }

  public List<Finding> of(Rule rule, List<ParsedFile> files, List<ParsedFile> tests) {
    Project project = new Project();
    files.forEach(project::learn);
    project.markWhole();
    Inspection inspection = rule.inspection(project);
    files.forEach(inspection::visit);
    tests.forEach(inspection::hear);
    return inspection.harvest().findings();
  }
}

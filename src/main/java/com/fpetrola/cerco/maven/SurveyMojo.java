package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Survey;
import com.fpetrola.cerco.engine.Survey.Surveyed;
import com.fpetrola.cerco.report.SurveyReport;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.util.List;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/**
 * Measures rules module by module without touching the baseline: the candidates by default, the rules named with
 * -Dcerco.rules=a,b, or every rule with -Dcerco.rules=all. It is how a rule earns its place: it has to find real cases, and tell modules apart.
 */
@Mojo(name = "survey", aggregator = true, threadSafe = true)
public final class SurveyMojo extends ReportGoal {

  /** Ids of the rules to survey, adopted or candidate; the candidates when empty. */
  @Parameter(property = "cerco.rules")
  private List<String> rules;

  /** How many findings per rule and module the survey shows, to be judged by hand. */
  @Parameter(property = "cerco.sample", defaultValue = "10")
  private int sample;

  @Override
  protected String text() throws MojoFailureException {
    RuleCatalog catalogue = new RuleCatalog(context().settings());
    List<Rule> chosen = catalogue.toSurvey(rules == null ? List.of() : rules);
    if (chosen.isEmpty()) {
      throw new MojoFailureException("cerco: no rule to survey; known are " + catalogue.known());
    }
    ScopeChoice scopes = context().scopes();
    List<Surveyed> modules = new Survey(chosen).take(scopes.byModule(), scopes.tests()).stream()
        .filter(module -> module.lines() > 0).toList();
    return new SurveyReport(chosen.stream().map(Rule::id).toList(), sample).render(modules);
  }
}

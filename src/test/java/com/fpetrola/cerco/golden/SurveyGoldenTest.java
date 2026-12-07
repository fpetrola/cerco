package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.measure.Profile;
import com.fpetrola.cerco.measure.Share;
import java.util.Locale;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.engine.Survey;
import com.fpetrola.cerco.engine.Survey.Surveyed;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.rules.SealedSurface;
import com.fpetrola.cerco.rules.UnpromisedMember;
import com.fpetrola.cerco.surface.Reach;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.SealUpkeep;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What a survey finds over the frozen cerco of the corpus, split in two modules (rules, and the rest), with every rule
 * strict, the budget rules and the sealed surface among them: pinned before the survey reused the engine's pass (F4).
 */
class SurveyGoldenTest {
  private static final String RULES = "src/main/java/com/fpetrola/cerco/rules/";

  @Test
  void everyRuleOverTheCorpus(@TempDir Path root) throws IOException {
    Path corpus = GoldenCorpus.HOME.resolve("cerco");
    try (Stream<Path> files = Files.walk(corpus)) {
      for (Path file : files.filter(Files::isRegularFile).toList()) {
        String name = corpus.relativize(file).toString();
        Path copy = root.resolve(name.substring(0, name.length() - ".txt".length()));
        Files.createDirectories(copy.getParent());
        Files.copy(file, copy);
      }
    }
    Path seal = root.resolve(".cerco/sealed/surface");
    Files.createDirectories(seal);
    try (Stream<Path> files = Files.list(new GoldenCorpus().seal())) {
      for (Path file : files.toList()) {
        Files.copy(file, seal.resolve(file.getFileName()));
      }
    }
    SourceTree tree = new SourceTree(root, Settings.DEFAULTS.generatedGlobs());
    List<SourceFile> main = tree.under(List.of(root.resolve("src/main/java")));
    Map<String, List<SourceFile>> modules = new LinkedHashMap<>();
    modules.put("rules", main.stream().filter(file -> file.name().startsWith(RULES)).toList());
    modules.put("", main.stream().filter(file -> !file.name().startsWith(RULES)).toList());
    Seal sealed = new Seal(seal);
    List<Rule> rules = Stream.concat(new RuleCatalog(RuleFindingsGoldenTest.STRICT).toSurvey(List.of("all")).stream(),
        Stream.of(new SealedSurface(sealed, new SealUpkeep(sealed), Reach.PUBLIC), new UnpromisedMember(sealed, Reach.PUBLIC))).toList();
    List<Surveyed> surveyed = new Survey(rules).take(modules, tree.under(List.of(root.resolve("src/test/java"))));
    new Golden().assertMatches("reports/survey-corpus.txt", render(rules, surveyed));
  }

  private String render(List<Rule> rules, List<Surveyed> surveyed) {
    StringBuilder out = new StringBuilder();
    for (Surveyed module : surveyed) {
      out.append("module '").append(module.module()).append("' lines ").append(module.lines())
          .append(" unread ").append(module.unread());
      for (MissingModel model : MissingModel.values()) {
        out.append(' ').append(model.id()).append('=').append(module.readAs(model));
      }
      out.append('\n').append(mirror(module.profile()));
      for (Rule rule : rules) {
        module.of(rule.id()).stream().sorted().forEach(finding -> out.append(line(rule, finding)).append('\n'));
      }
    }
    return out.toString();
  }

  /** The module's mirror, one measure a line. */
  private String mirror(Profile profile) {
    StringBuilder out = new StringBuilder("mirror methods ").append(profile.methods()).append(" depth ")
        .append(profile.depth()).append(" prefix-only ").append(profile.prefixOnly()).append(" redef/typedec ")
        .append(profile.redefinitionsPerTypeDecision().map(ratio -> String.format(Locale.ROOT, "%.2f", ratio))
            .orElse("-")).append('\n');
    for (Profile.Measured measured : Profile.Measured.values()) {
      out.append("mirror ").append(measured).append(' ').append(profile.spread(measured).said()).append('\n');
    }
    for (Share share : Share.values()) {
      out.append("mirror ").append(share).append(' ')
          .append(String.format(Locale.ROOT, "%.2f", profile.share(share))).append('\n');
    }
    return out.toString();
  }

  private String line(Rule rule, Finding finding) {
    return String.join("\t", rule.id(), finding.rule(), finding.file(), String.valueOf(finding.line()),
        finding.key().text(), finding.detail().replace("\n", "\\n"),
        finding.reading().map(Reading::line).orElse("-").replace("\n", "\\n"));
  }
}

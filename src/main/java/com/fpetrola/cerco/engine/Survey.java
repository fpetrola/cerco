package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.measure.Profile;
import com.fpetrola.cerco.measure.ProfileMap;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.surface.Surface;
import com.fpetrola.cerco.surface.ModulePath;
import com.fpetrola.cerco.surface.SurfaceMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rules run over the reactor with no baseline and no verdict, only to see what they find, split by module: how a
 * candidate rule is measured before it gates anything. One pass over every file, so a project-wide rule sees the
 * whole project as it does in an audit. Budget rules are judged against their default ceilings. The same pass
 * measures what each module offers to others, its surface, and its mirror against the Smalltalk corpus.
 */
public final class Survey {
  private final Feed feed = new Feed(new Parser(), new Generated());
  private final List<Rule> rules;

  public Survey(List<Rule> rules) {
    this.rules = List.copyOf(rules);
  }

  /** Each module by name with its files, in the order to report them; the tests are only heard for who uses what. */
  public List<Surveyed> take(Map<String, List<SourceFile>> modules, List<SourceFile> tests) {
    Map<String, String> moduleOf = new HashMap<>();
    List<SourceFile> all = new ArrayList<>();
    modules.forEach((module, files) -> files.forEach(file -> {
      moduleOf.put(file.name(), module);
      all.add(file);
    }));
    Pass pass = new Pass(rules);
    Map<String, Integer> lines = new HashMap<>();
    SurfaceMap surfaces = new SurfaceMap();
    ProfileMap profiles = new ProfileMap(Settings.DEFAULTS.factoryPrefixes());
    feed.each(all, file -> {
      pass.visit(file);
      surfaces.visit(new ModulePath(moduleOf.get(file.name())), file);
      profiles.visit(new ModulePath(moduleOf.get(file.name())), file);
      lines.merge(moduleOf.get(file.name()), file.lines(), Integer::sum);
    });
    pass.sawEveryFile();
    feed.each(tests, test -> {
      surfaces.hear(test);
      pass.hear(test);
    });
    Map<String, Map<String, List<Finding>>> found = new HashMap<>();
    rules.forEach(rule -> pass.tell(rule, finding ->
        found.computeIfAbsent(moduleOf.getOrDefault(finding.file(), ""), k -> new HashMap<>())
            .computeIfAbsent(rule.id(), k -> new ArrayList<>()).add(finding)));
    return modules.keySet().stream().map(module -> new Surveyed(module, lines.getOrDefault(module, 0),
        found.getOrDefault(module, Map.of()), surfaces.of(new ModulePath(module)),
        profiles.of(new ModulePath(module), pass.project()))).toList();
  }

  /** What the rules found in one module, how long the module is, what it offers to others, and its mirror. */
  public record Surveyed(String module, int lines, Map<String, List<Finding>> findings, Surface surface,
      Profile profile) {

    public List<Finding> of(String ruleId) {
      return findings.getOrDefault(ruleId, List.of());
    }

    /** How many of the module's findings, of every rule, read as that missing model. */
    public long readAs(MissingModel model) {
      return findings.values().stream().flatMap(List::stream)
          .filter(finding -> finding.reading().filter(reading -> reading.model() == model).isPresent()).count();
    }

    /** How many of the module's findings their rule could not read. */
    public long unread() {
      return findings.values().stream().flatMap(List::stream).filter(finding -> finding.reading().isEmpty()).count();
    }

    public double perThousandLines(String ruleId) {
      return lines == 0 ? 0 : of(ruleId).size() * 1000.0 / lines;
    }
  }
}

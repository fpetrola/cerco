package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.rules.FileLength;
import com.fpetrola.cerco.rules.Inspection;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCard;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** One pass of every rule over the project: each rule runs once, and answers with its harvest at the end. */
class PassTest {
  private final Path root = Path.of("/project");
  private final Parser parser = new Parser();

  private ParsedFile parse(String name, String code) {
    return parser.parse(new SourceFile(root, root.resolve(name)), code);
  }

  @Test
  void everyRuleSeesEveryFileAndAnswersWithItsHarvest() {
    Rule noSwitch = new RuleCatalog(Settings.DEFAULTS).all().stream().filter(rule -> rule.id().equals("no-switch"))
        .findFirst().orElseThrow();
    Rule fileLength = new FileLength(1);
    Pass pass = new Pass(List.of(noSwitch, fileLength));
    pass.visit(parse("src/main/java/p/A.java",
        "package p;\nclass A {\n int f(int k) { switch (k) { default: return 1; } }\n}\n"));
    pass.visit(parse("src/main/java/p/B.java", "class B {}"));
    pass.sawEveryFile();
    assertEquals(List.of("src/main/java/p/A.java"), told(pass, noSwitch).stream().map(Finding::file).toList());
    assertEquals(List.of("4 lines (ceiling 1)"), told(pass, fileLength).stream().map(Finding::detail).toList());
  }

  /** A rule's harvest is made once: a rule that writes when it makes it (the sealed surface) writes once. */
  @Test
  void eachRuleIsHarvestedOnce() {
    Counting counting = new Counting();
    Pass pass = new Pass(List.of(counting));
    pass.visit(parse("src/main/java/p/B.java", "class B {}"));
    told(pass, counting);
    pass.freeze(counting, new BaselineStore(root).signed());
    told(pass, counting);
    assertEquals(1, counting.made);
  }

  private List<Finding> told(Pass pass, Rule rule) {
    List<Finding> told = new ArrayList<>();
    pass.tell(rule, told::add);
    return told;
  }

  /** A rule that counts how many times its harvest is made. */
  private static final class Counting implements Rule {
    private int made;

    @Override
    public RuleCard card() {
      return new RuleCard("counting", "", "", "");
    }

    @Override
    public Inspection inspection(Project project) {
      return new Inspection() {
        @Override
        public void visit(ParsedFile file) {
        }

        @Override
        public Harvest harvest() {
          made++;
          return new FoundHarvest(List.of());
        }
      };
    }
  }
}

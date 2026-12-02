package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.Directory;
import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The autopsies done, one markdown file each in the project's autopsies/ directory, and the forms still being
 * written in autopsies/pending. Kept in git: it is the record of why the code had the shape it had, and the list of
 * rules the project keeps asking for.
 */
public final class Catalog {
  private static final String MD = ".md";
  private final Path dir;

  public Catalog(Path dir) {
    this.dir = dir;
  }

  public Path pending(String id) {
    return dir.resolve("pending").resolve(id + MD);
  }

  public boolean holds(String id) {
    return Files.exists(dir.resolve(id + MD));
  }

  /** Every finished autopsy by id. */
  public Map<String, Form> done() {
    Map<String, Form> forms = new TreeMap<>();
    new Directory(dir, "the autopsies in " + dir).filesEndingIn(MD)
        .forEach(file -> forms.put(idOf(file), Form.parse(read(file))));
    return forms;
  }

  /** Per rule, how many filed autopsies named each missing model: what the rule's smell has hidden here so far. */
  public Map<String, Map<String, Long>> modelsByRule() {
    return done().values().stream().filter(form -> !form.model().isEmpty()).collect(Collectors.groupingBy(
        Form::ruleId, TreeMap::new, Collectors.groupingBy(Form::model, TreeMap::new, Collectors.counting())));
  }

  public List<String> causes() {
    return done().values().stream().map(form -> normalized(form.section(Form.CAUSE))).toList();
  }

  public String normalized(String text) {
    return text.toLowerCase().replaceAll("\\s+", " ").strip();
  }

  /** Moves a finished form out of pending into the catalog, where it stays. */
  public void file(String id) {
    new Attempt("could not file the autopsy " + id)
        .run(() -> Files.move(pending(id), dir.resolve(id + MD), StandardCopyOption.REPLACE_EXISTING));
  }

  public String read(Path file) {
    return autopsy(file).text();
  }

  public void write(Path file, String text) {
    autopsy(file).write(text);
  }

  private TextFile autopsy(Path file) {
    return new TextFile(file, "the autopsy " + file);
  }

  private String idOf(Path file) {
    String name = file.getFileName().toString();
    return name.substring(0, name.length() - MD.length());
  }
}

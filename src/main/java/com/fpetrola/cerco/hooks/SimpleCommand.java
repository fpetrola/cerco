package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.Set;

/** One simple command of a shell line: its words, with redirection targets set apart. */
public record SimpleCommand(List<String> words, List<String> redirectTargets) {
  private static final Set<String> WRITERS = Set.of("rm", "mv", "cp", "tee", "truncate", "install", "rsync", "ln",
      "chmod", "chown", "touch", "dd", "shred", "unlink", "rmdir", "mkdir", "patch");
  private static final Set<String> INTERPRETERS = Set.of("python", "python3", "ruby", "node", "perl", "php", "sh",
      "bash", "zsh", "eval", "jq", "yq", "sqlite3");
  private static final Writer FED = new XargsWriter(WRITERS);
  private static final List<Writer> WAYS = List.of(new NamedWriter(WRITERS), new InPlaceWriter(),
      new NamedWriter(INTERPRETERS), new GitWriter(), new FindWriter(), FED);
  private static final Set<String> PREFIXES = Set.of("sudo", "command", "exec", "nohup", "time");

  /** The command's name, past any {@code VAR=value} assignments and prefixes like {@code sudo}. */
  public String head() {
    return words.stream()
        .filter(word -> !word.matches("[A-Za-z_][A-Za-z0-9_]*=.*") && !PREFIXES.contains(word))
        .findFirst().orElse("");
  }

  public boolean mentions(String path) {
    return words.stream().anyMatch(word -> word.contains(path))
        || redirectTargets.stream().anyMatch(word -> word.contains(path));
  }

  /** Names the directory itself, not something inside it. */
  public boolean names(String dir) {
    return words.stream().map(word -> word.replaceAll("/+$", ""))
        .anyMatch(word -> word.equals(dir) || word.endsWith("/" + dir));
  }

  public boolean changesDirectoryInto(String path) {
    return head().equals("cd") && mentions(path);
  }

  /** Writes something, somewhere: a writing command, an in-place editor, an interpreter, or a redirection. */
  public boolean writes() {
    return isWriter() || !redirectTargets.isEmpty();
  }

  /** Writes to that path in particular, as far as the words show. */
  public boolean writesTo(String path) {
    return redirectTargets.stream().anyMatch(word -> word.contains(path)) || (mentions(path) && isWriter());
  }

  /** An {@code xargs} that runs a writing command over whatever the pipe feeds it. */
  public boolean writesWhatItIsFed() {
    return FED.writes(head(), words);
  }

  private boolean isWriter() {
    String head = head();
    return WAYS.stream().anyMatch(way -> way.writes(head, words));
  }
}

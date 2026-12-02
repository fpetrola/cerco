package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.json.JsonParser;
import java.nio.file.Path;
import java.util.List;

/**
 * The files a quick run looks at: the one a hook's edit names, else the Java files git sees changed (after a shell
 * command, or for a person at a terminal). The hook's input is read here with cerco's own JSON reader.
 */
final class ChangeLookup {
  private final GitTree git;

  ChangeLookup(GitTree git) {
    this.git = git;
  }

  List<Path> byGit() {
    return git.changedJava();
  }

  List<Path> fromHook(String json) {
    String file = json.isBlank() ? "" : JsonParser.parse(json).string("tool_input", "file_path").orElse("");
    return file.isEmpty() ? git.changedJava() : List.of(Path.of(file));
  }
}

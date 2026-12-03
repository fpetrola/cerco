package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Maven's failure output with the launcher's boilerplate removed, so what the agent reads is the gate's report, and
 * the failure's own message without Maven's prefix (the only text there is when the plugin itself broke).
 */
public record MavenOutput(String raw) {
  private static final List<String> BOILERPLATE = List.of(
      "To see the full stack trace", "Re-run Maven using", "For more information about the errors",
      "cwiki.apache.org", "[ERROR] -> ", "[ERROR] \n",
      "sun.misc.Unsafe", "A terminally deprecated method", "Please consider reporting this",
      "After correcting the problems, you can resume the build", "mvn <args> -rf :");
  private static final Pattern ERROR_PREFIX = Pattern.compile("^\\[ERROR\\] ?");
  /** Maven's last word on a failed goal; its message is the mojo's (under a hook, the gate's summary line). */
  private static final Pattern FAILED_GOAL =
      Pattern.compile("^Failed to execute goal .*? on project [^:]+: (.*?)( -> \\[Help 1\\])?$");

  public String forAgent() {
    StringBuilder out = new StringBuilder();
    for (String line : raw.split("\n")) {
      if (BOILERPLATE.stream().noneMatch(line::contains)) {
        out.append(FAILED_GOAL.matcher(unprefixed(line)).replaceFirst("$1")).append('\n');
      }
    }
    return out.toString().strip() + "\n";
  }

  /** The failure in one line: the message of Maven's failed goal or, when Maven never got that far, the last line. */
  public String verdict() {
    String verdict = "";
    for (String line : raw.split("\n")) {
      Matcher failed = FAILED_GOAL.matcher(unprefixed(line));
      if (failed.matches()) {
        verdict = failed.group(1);
      }
    }
    return verdict.isEmpty() ? lastLine() : verdict;
  }

  private String lastLine() {
    List<String> lines = forAgent().lines().filter(line -> !line.isBlank()).toList();
    return lines.isEmpty() ? "" : lines.get(lines.size() - 1).strip();
  }

  private static String unprefixed(String line) {
    return ERROR_PREFIX.matcher(line).replaceFirst("");
  }
}

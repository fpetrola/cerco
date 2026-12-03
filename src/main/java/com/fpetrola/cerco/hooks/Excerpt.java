package com.fpetrola.cerco.hooks;

/**
 * As much of a report as a hook can hand the agent whole. Claude Code takes up to 10,000 characters in
 * {@code additionalContext}; past that it saves the text to a file and passes a 2,000-character preview, which is
 * worse than cutting here. A report that does not fit is cut at the last line end that leaves room for a footer
 * saying how much was shown and ending in the summary, which names the file with the rest. The report's headline
 * comes first, so what goes is its tail. A cut never splits a character, and the whole never passes the limit, even
 * when the summary alone would.
 */
public record Excerpt(String report, String summary, int limit) {
  /** Under Claude Code's 10,000, with room to spare. */
  public static final int LIMIT = 9_500;

  public String text() {
    if (report.length() <= limit) {
      return report;
    }
    int room = Math.max(0, limit - footer(report.length()).length());
    int lineEnd = report.lastIndexOf('\n', room - 1);
    String shown = lineEnd > 0 ? report.substring(0, lineEnd + 1) : prefix(report, room - 1);
    String cut = lineEnd > 0 ? shown : shown + "\n";
    return prefix(cut + footer(shown.length()), limit);
  }

  private String footer(int shown) {
    return "[cerco cut the report here: " + shown + " of " + report.length() + " characters shown] " + summary;
  }

  /** At most this many characters from the start, one less if the last would split a surrogate pair. */
  private static String prefix(String text, int length) {
    int end = Math.max(0, Math.min(length, text.length()));
    if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
      end--;
    }
    return text.substring(0, end);
  }
}

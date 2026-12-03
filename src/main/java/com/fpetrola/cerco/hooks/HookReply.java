package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.json.JsonObjectText;

/**
 * What a red gate hook prints on stdout, exiting 0, so Claude Code reads it as JSON: a line for the person
 * ({@code systemMessage}, which never reaches the model) and the report for the agent
 * ({@code hookSpecificOutput.additionalContext}, which the person does not see in the transcript). One named
 * constructor per answer, as the experiment of the hook plan's F0 chose them with Claude Code 2.1.334.
 */
public record HookReply(JsonObjectText body) {

  /** A red after a tool call: the person reads the summary, the agent the report, and nothing blocks. */
  public static HookReply afterTool(String summary, String context) {
    return new HookReply(new JsonObjectText().with("systemMessage", summary)
        .with("hookSpecificOutput", specific("PostToolUse", context)));
  }

  /** A red at the end of a turn: the turn goes on with a short reason, and the report as context for the agent. */
  public static HookReply blockingStop(String reason, String context) {
    return new HookReply(new JsonObjectText().with("decision", "block").with("reason", reason)
        .with("hookSpecificOutput", specific("Stop", context)));
  }

  /** A line only the person reads: the turn ends as it would have. */
  public static HookReply notice(String message) {
    return new HookReply(new JsonObjectText().with("systemMessage", message));
  }

  public String json() {
    return body.text();
  }

  private static JsonObjectText specific(String event, String context) {
    return new JsonObjectText().with("hookEventName", event).with("additionalContext", context);
  }
}

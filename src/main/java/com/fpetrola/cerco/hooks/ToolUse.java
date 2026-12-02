package com.fpetrola.cerco.hooks;

/**
 * The tool call a PostToolUse hook reports, as the quick gate sees it: each kind of call knows whether it may have
 * changed the Java sources, so that the gate runs after those and stays out of the way after the rest.
 */
public sealed interface ToolUse permits BashUse, FileUse, Blank {

  boolean mayChangeJava();
}

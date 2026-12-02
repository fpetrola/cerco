/**
 * A minimal JSON reader and quoter for what Claude Code's hooks pass on stdin and expect on stdout. It runs from the
 * bare plugin jar, so it is its own and uses only the JDK. Jackson is for what runs inside Maven with the plugin's
 * dependencies ({@code report.JsonReport}, {@code project.Recall}, {@code maven.ClaudeSettings},
 * {@code maven.HookSpec}); nothing in {@code hooks}, {@code json} or {@code io} imports {@code com.fasterxml}, and
 * {@code ArchitectureTest} checks it.
 */
package com.fpetrola.cerco.json;

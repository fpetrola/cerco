/**
 * Files and processes, the one place where an {@link java.io.IOException} is caught and said the way its caller
 * names what failed ({@link com.fpetrola.cerco.io.Attempt}). Only the JDK: the hooks run from the bare plugin jar,
 * without Jackson, SnakeYAML or JavaParser, and reach this package.
 *
 * <p>The JSON boundary: {@code com.fpetrola.cerco.json} reads and writes what Claude Code's hooks pass on stdin and
 * stdout, from that bare jar; Jackson is for what runs inside Maven with the plugin's dependencies
 * ({@code report.JsonReport}, {@code project.Recall}, {@code maven.ClaudeSettings}, {@code maven.HookSpec}). Nothing
 * in {@code hooks}, {@code json} or {@code io} imports {@code com.fasterxml}; {@code ArchitectureTest} checks it.
 */
package com.fpetrola.cerco.io;

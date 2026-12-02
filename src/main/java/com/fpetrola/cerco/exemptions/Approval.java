package com.fpetrola.cerco.exemptions;

import com.fpetrola.cerco.io.KeyValueFile;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A human's signature over the exemptions and over any configuration that differs from the defaults: the digests
 * of both, who approved, when. Without a matching signature neither loosening applies.
 */
public record Approval(Optional<String> exemptionsDigest, Optional<String> configDigest, String by, String on) {

  public static Approval read(Path file) {
    Map<String, String> values = new KeyValueFile(file, "the approval file " + file).read();
    return new Approval(Optional.ofNullable(values.get("exemptions")), Optional.ofNullable(values.get("config")),
        values.getOrDefault("by", ""), values.getOrDefault("on", ""));
  }

  /** A signature over the exemptions as they stand and, when the configuration is not the default, over it. */
  public static Approval of(Optional<String> exemptionsDigest, Optional<String> configDigest, String by,
      LocalDate on) {
    return new Approval(exemptionsDigest, configDigest, by, on.toString());
  }

  /** What stands in the way of applying the current exemptions and configuration. */
  public List<String> problems(Optional<String> currentExemptions, String currentConfig, boolean configIsDefault) {
    List<String> problems = new ArrayList<>();
    if (currentExemptions.isPresent() && !currentExemptions.equals(exemptionsDigest)) {
      problems.add("exemptions.yaml is not approved as it stands: a human runs `mvn cerco:approve` in a terminal "
          + "to sign it; until then no exemption applies");
    }
    if (!configIsDefault && !Optional.of(currentConfig).equals(configDigest)) {
      problems.add("the plugin configuration in the pom differs from the defaults and is not approved: a human runs "
          + "`mvn cerco:approve` in a terminal to sign it; until then the configuration is a finding");
    }
    return problems;
  }

  public void write(Path file) {
    Map<String, String> values = new TreeMap<>();
    exemptionsDigest.ifPresent(digest -> values.put("exemptions", digest));
    configDigest.ifPresent(digest -> values.put("config", digest));
    values.put("by", by);
    values.put("on", on);
    new KeyValueFile(file, "the approval file " + file).write("cerco approval: a human signed the exemptions and the "
        + "configuration as they stand", values);
  }
}

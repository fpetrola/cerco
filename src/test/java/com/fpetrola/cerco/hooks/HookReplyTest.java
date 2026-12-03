package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.json.JsonParser;
import com.fpetrola.cerco.json.JsonValue;
import org.junit.jupiter.api.Test;

class HookReplyTest {
  private static final String AWKWARD = "cerco RED in \"quick\": C:\\tmp — full report in target/cerco/quick.txt";

  @Test
  void afterAToolThePersonReadsTheSummaryAndTheAgentTheReport() {
    assertEquals("{\"systemMessage\":\"cerco RED in quick\",\"hookSpecificOutput\":{\"hookEventName\":"
            + "\"PostToolUse\",\"additionalContext\":\"report\\nline 2\\n\"}}",
        HookReply.afterTool("cerco RED in quick", "report\nline 2\n").json());
  }

  @Test
  void aStopIsBlockedWithAShortReasonAndTheReportAsContext() {
    assertEquals("{\"decision\":\"block\",\"reason\":\"cerco RED in reactor\",\"hookSpecificOutput\":"
            + "{\"hookEventName\":\"Stop\",\"additionalContext\":\"report\\n\"}}",
        HookReply.blockingStop("cerco RED in reactor", "report\n").json());
  }

  @Test
  void aNoticeIsOnlyForThePerson() {
    assertEquals("{\"systemMessage\":\"cerco is still red\"}", HookReply.notice("cerco is still red").json());
  }

  @Test
  void quotesBackslashesAndNonAsciiRoundTrip() {
    JsonValue after = JsonParser.parse(HookReply.afterTool(AWKWARD, AWKWARD + "\n").json());
    assertEquals(AWKWARD, after.string("systemMessage").orElseThrow());
    assertEquals(AWKWARD + "\n", after.string("hookSpecificOutput", "additionalContext").orElseThrow());
    JsonValue stop = JsonParser.parse(HookReply.blockingStop(AWKWARD, "r").json());
    assertEquals(AWKWARD, stop.string("reason").orElseThrow());
    assertEquals("Stop", stop.string("hookSpecificOutput", "hookEventName").orElseThrow());
    assertEquals(AWKWARD, JsonParser.parse(HookReply.notice(AWKWARD).json()).string("systemMessage").orElseThrow());
  }
}

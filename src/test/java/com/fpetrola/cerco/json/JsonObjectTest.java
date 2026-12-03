package com.fpetrola.cerco.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JsonObjectTest {

  @Test
  void anEmptyObjectIsTwoBraces() {
    assertEquals("{}", new JsonObject().text());
  }

  @Test
  void membersAreWrittenInTheOrderTheyWereAddedWithStringsQuotedAndObjectsNested() {
    JsonObject inner = new JsonObject().with("b", "two\nlines");
    assertEquals("{\"a\":\"1\",\"inner\":{\"b\":\"two\\nlines\"},\"c\":\"\\\"\"}",
        new JsonObject().with("a", "1").with("inner", inner).with("c", "\"").text());
  }

  @Test
  void addingAMemberLeavesTheOriginalAsItWas() {
    JsonObject empty = new JsonObject();
    empty.with("a", "1");
    assertEquals("{}", empty.text());
  }
}

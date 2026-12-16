package org.hackertube.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.hackertube.app.analytics.AppAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppAnalyticsTest {
  @Test
  fun buildEventPayloadIncludesExpectedFieldsAndOmitsBlankKey() {
    val rawNoKey = AppAnalytics.buildEventPayload(
      eventName = "app_install",
      installId = "uuid-123",
      apiKey = "",
      appVersionName = "1.2.0",
      appVersionCode = 3,
      sdkInt = 35,
    )
    val parsedNoKey = Json.parseToJsonElement(rawNoKey).jsonObject
    assertFalse(parsedNoKey.containsKey("api_key"))
    assertEquals("app_install", parsedNoKey["event"]?.jsonPrimitive?.content)
    assertEquals("uuid-123", parsedNoKey["distinct_id"]?.jsonPrimitive?.content)
    val props = parsedNoKey["properties"]?.jsonObject!!
    assertEquals("1.2.0", props["app_version"]?.jsonPrimitive?.content)
    assertEquals(3, props["version_code"]?.jsonPrimitive?.int)
    assertEquals(35, props["android_sdk"]?.jsonPrimitive?.int)

    val rawWithKey = AppAnalytics.buildEventPayload(
      eventName = "app_open",
      installId = "uuid-123",
      apiKey = "phc_test_key",
      appVersionName = "1.2.0",
      appVersionCode = 3,
      sdkInt = 35,
    )
    val parsedWithKey = Json.parseToJsonElement(rawWithKey).jsonObject
    assertEquals("phc_test_key", parsedWithKey["api_key"]?.jsonPrimitive?.content)
  }
}

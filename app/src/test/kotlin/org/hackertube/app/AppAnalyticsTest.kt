package org.hackertube.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.hackertube.app.analytics.AppAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
      osVersion = "15",
      deviceManufacturer = "Samsung",
      deviceModel = "SM-S931B",
    )
    val parsedNoKey = Json.parseToJsonElement(rawNoKey).jsonObject
    assertFalse(parsedNoKey.containsKey("api_key"))
    assertEquals("app_install", parsedNoKey["event"]?.jsonPrimitive?.content)
    assertEquals("uuid-123", parsedNoKey["distinct_id"]?.jsonPrimitive?.content)
    val props = parsedNoKey["properties"]?.jsonObject!!
    assertTrue(props["\$process_person_profile"]?.jsonPrimitive?.boolean == true)
    assertEquals("Android", props["\$os"]?.jsonPrimitive?.content)
    assertEquals("15", props["\$os_version"]?.jsonPrimitive?.content)
    assertEquals("SM-S931B", props["\$device_model"]?.jsonPrimitive?.content)
    assertEquals("1.2.0", props["app_version"]?.jsonPrimitive?.content)
    assertEquals(3, props["version_code"]?.jsonPrimitive?.int)
    assertEquals(35, props["android_sdk"]?.jsonPrimitive?.int)
    assertEquals("1.2.0", props["\$set"]?.jsonObject?.get("app_version")?.jsonPrimitive?.content)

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

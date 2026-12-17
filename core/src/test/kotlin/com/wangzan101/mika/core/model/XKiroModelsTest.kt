package com.wangzan101.mika.core.model

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class XKiroModelsTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    @Test fun builtInListHasFiveFreeAndSevenPaid() {
        assertEquals(12, XKiroModels.models.size)
        assertEquals(5, XKiroModels.models.count { it.free })
        assertEquals(7, XKiroModels.models.count { !it.free })
        assertEquals(12, XKiroModels.models.map { it.id }.toSet().size)
        // Mọi mô hình gợi ý cho vai trò đều nằm trong bộ chọn sẵn; mô hình xem ảnh đều xem được ảnh
        (XKiroModels.main + XKiroModels.light + XKiroModels.vision).forEach { assertTrue(it, XKiroModels.byId(it) != null) }
        XKiroModels.vision.forEach { assertTrue(it, XKiroModels.byId(it)!!.vision) }
    }

    @Test fun recognisesBaseUrlVariants() {
        assertTrue(XKiroModels.isXKiro("https://xkiro.com/v1"))
        assertTrue(XKiroModels.isXKiro(" https://xkiro.com/v1/ "))
        assertFalse(XKiroModels.isXKiro("https://api.deepseek.com"))
        assertFalse(XKiroModels.isXKiro("https://xkiro.com.evil.example/v1"))
        assertFalse(XKiroModels.isXKiro(null))
    }

    @Test fun modelFactsUsesBuiltInListAndFills() {
        val listed = ModelFacts.listed(XKiroModels.BASE_URL)!!
        assertEquals(XKiroModels.models.map { it.id }, listed.map { it.id })
        assertTrue(listed.all { it.toolCalls == true && it.chat == true })
        val filled = ModelFacts.fill(XKiroModels.BASE_URL, ListedModel("anthropic/claude-opus-5.5"))
        assertEquals("Claude Opus 5.5", filled.displayName)
        assertEquals(true, filled.vision)
        assertEquals(1_000_000, filled.contextTokens)
        assertEquals(128_000, ModelFacts.outputTokens(XKiroModels.BASE_URL, "anthropic/claude-opus-5.5"))
        // Mô hình ngoài bộ chọn sẵn giữ nguyên
        assertEquals(ListedModel("cohere/command-a"), ModelFacts.fill(XKiroModels.BASE_URL, ListedModel("cohere/command-a")))
        assertNull(ModelFacts.outputTokens("https://example.com/v1", "anthropic/claude-opus-5.5"))
    }

    @Test fun pickFollowsPreferenceOrder() {
        assertEquals("z-ai/glm-5.3-flash-free", XKiroModels.pick(XKiroModels.main, listOf("google/gemini-4-neon", "z-ai/glm-5.3-flash-free")))
        assertNull(XKiroModels.pick(XKiroModels.main, listOf("cohere/command-a")))
    }

    @Test fun catalogReadsXKiroListFormat() = runTest {
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody("""{"object":"list","data":[
            {"id":"qwen/qwen3.8-max:free","object":"model","type":"model","display_name":"Qwen 3.8 Max","modality":"chat","access_tier":"free",
             "capabilities":{"vision":true,"tools":true,"reasoning":true},"context_length":1000000,"max_output_tokens":65536,
             "reasoning_efforts":{"levels":["off","on"],"default":"on"},"access":{"available":true}},
            {"id":"openai/gpt-6.3-astra","object":"model","type":"model","display_name":"GPT-6.3 Astra",
             "capabilities":{"vision":true,"tools":true,"reasoning":true},"context_length":1050000,
             "access":{"available":false,"reason":"plan_tier_too_low"}},
            {"id":"cohere/aya-expanse-32b","display_name":"Aya","capabilities":{"vision":false,"tools":false,"reasoning":false},"context_length":128000}
        ]}"""))
        val list = (ModelCatalog(OkHttpClient()).openAiCompat(server.url("/v1").toString(), "sk") as ModelListResult.Ok).models
        assertEquals(listOf("qwen/qwen3.8-max:free", "cohere/aya-expanse-32b"), list.map { it.id })
        val q = list[0]
        assertEquals(true, q.toolCalls)
        assertEquals(true, q.vision)
        assertEquals(true, q.reasoning)
        assertEquals(1_000_000, q.contextTokens)
        assertEquals(listOf("off", "on"), q.reasoningEfforts)
        assertEquals(false, list[1].toolCalls)
        assertEquals(false, list[1].reasoning)
    }
}

package com.wangzan101.mika.settings

import com.wangzan101.mika.core.model.ListedModel
import com.wangzan101.mika.core.model.ModelRole
import com.wangzan101.mika.core.model.XKiroModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XKiroPresetTest {
    private val preset = ProviderPresets.all.first { it.label == "xKiro" }

    @Test fun presetIsBuiltInOpenAiCompatWithoutKey() {
        assertEquals(ProviderConfig.Kind.OpenAiCompat, preset.kind)
        assertEquals("https://xkiro.com/v1", preset.baseUrl)
        assertEquals(preset, ProviderPresets.forBaseUrl("https://xkiro.com/v1/"))
        assertEquals("xkiro", Vendors.of(Provider("p", "xKiro", ProviderConfig.Kind.OpenAiCompat, "https://xkiro.com/v1"))?.id)
        assertEquals(XKiroModels.KEY_URL, ProviderKeySites.forBaseUrl("https://xkiro.com/v1"))
        assertNotNull(preset.recommended)
    }

    @Test fun defaultMainFollowsRecommendationNotListOrder() {
        val options = ModelOptions.merge(XKiroModels.listed().reversed(), preset.capabilities)
        assertEquals("qwen/qwen3.8-max:free", ModelOptions.defaultMain(options, preset.familyTokens, preset.recommended!!.main))
        // Không có mô hình gợi ý trong danh sách thì quay về cách chọn cũ
        val other = ModelOptions.merge(listOf(ListedModel("x/other", toolCalls = true)), preset.capabilities)
        assertEquals("x/other", ModelOptions.defaultMain(other, preferred = preset.recommended!!.main))
    }

    @Test fun recommendedLightAndVisionComeFromAvailableModels() {
        val rec = ModelOptions.recommendedOf("https://xkiro.com/v1")!!
        val all = ModelOptions.merge(XKiroModels.listed(), preset.capabilities)
        assertEquals("qwen/qwen3.8-omni-flash:free", ModelOptions.recommendedFor(rec, ModelRole.Light, all))
        assertEquals("qwen/qwen3.8-max:free", ModelOptions.recommendedFor(rec, ModelRole.Vision, all))
        // Mô hình gợi ý không xem được ảnh thì không chọn cho vai trò xem ảnh
        val blind = ModelOptions.merge(listOf(ListedModel("qwen/qwen3.8-max:free", toolCalls = true, vision = false)), preset.capabilities)
        assertNull(ModelOptions.recommendedFor(rec, ModelRole.Vision, blind))
        assertNull(ModelOptions.recommendedOf("https://api.deepseek.com"))
    }

    @Test fun providerOptionsFallBackToBuiltInCatalog() {
        val p = Provider("p", "xKiro", ProviderConfig.Kind.OpenAiCompat, "https://xkiro.com/v1", models = listOf(ListedModel("anthropic/claude-haiku-5.5")))
        val o = ModelOptions.ofProvider(p, emptyList()).single()
        assertTrue(o.capabilities.vision)
        assertEquals("Claude Haiku 5.5", o.displayName)
    }
}

package com.wangzan101.mika.core.model

/**
 * xKiro (https://xkiro.com): cổng OpenAI-compatible gom nhiều hãng (OpenAI, Anthropic, Google, Qwen, DeepSeek, GLM…),
 * một Key dùng được mọi mô hình. Danh sách dưới đây là bộ mô hình chọn sẵn (5 miễn phí, 7 trả phí), dùng khi
 * `GET /models` không trả được, và để bổ sung năng lực (context, xem ảnh, giới hạn trả lời) cho các mô hình này.
 *
 * Không chứa Key: Key do người dùng nhập trong Cài đặt › Mô hình và chỉ lưu trên máy.
 *
 * [main], [light], [vision] là thứ tự ưu tiên khi tự chọn mô hình cho từng vai trò (ModelRole Main / Light / Vision):
 * ưu tiên mô hình miễn phí trước, mô hình nào có trong danh sách của Key thì lấy mô hình đó.
 */
object XKiroModels {
    const val BASE_URL = "https://xkiro.com/v1"
    const val HOST = "xkiro.com"
    const val KEY_URL = "https://xkiro.com"

    data class Model(
        val id: String,
        val name: String,
        val free: Boolean,
        val vision: Boolean = true,
        val context: Int = 1_000_000,
        val output: Int = 65_536,
        val efforts: List<String>? = null,
    )

    private val ON_OFF = listOf("off", "on")
    private val FIVE = listOf("low", "medium", "high", "xhigh", "max")
    private val SIX = listOf("none", "low", "medium", "high", "xhigh", "max")

    val models: List<Model> = listOf(
        // Miễn phí
        Model("deepseek/deepseek-v4.1-flash-free", "DeepSeek V4.1 Flash · Free", free = true, efforts = FIVE),
        Model("qwen/qwen3.8-max:free", "Qwen 3.8 Max · Free", free = true, efforts = ON_OFF),
        Model("qwen/qwen3.8-omni-flash:free", "Qwen 3.8 Omni Flash · Free", free = true, efforts = ON_OFF),
        Model("z-ai/glm-5.3-flash-free", "GLM 5.3 Flash · Free", free = true, efforts = FIVE),
        Model("qwen/qwen3-coder-plus:free", "Qwen 3 Coder Plus · Free", free = true, context = 1_048_576, efforts = ON_OFF),
        // Trả phí
        Model("openai/gpt-6-luna", "GPT-6 Luna", free = false, context = 1_050_000, efforts = SIX),
        Model("openai/gpt-6.1-sol", "GPT-6.1 Sol", free = false, context = 1_050_000, efforts = SIX),
        Model("anthropic/claude-haiku-5.5", "Claude Haiku 5.5", free = false, output = 128_000, efforts = FIVE),
        Model("anthropic/claude-sonnet-5.5", "Claude Sonnet 5.5", free = false, output = 128_000, efforts = FIVE),
        Model("anthropic/claude-opus-5.5", "Claude Opus 5.5", free = false, output = 128_000, efforts = FIVE),
        Model("google/gemini-3.8-flash", "Gemini 3.8 Flash", free = false, efforts = FIVE),
        Model("google/gemini-4-neon", "Gemini 4 Neon", free = false, context = 1_048_576, efforts = FIVE),
    )

    /** Mô hình chính (làm việc, gọi công cụ): mạnh + miễn phí trước, rồi tới trả phí. */
    val main: List<String> = listOf(
        "qwen/qwen3.8-max:free", "deepseek/deepseek-v4.1-flash-free", "z-ai/glm-5.3-flash-free",
        "anthropic/claude-sonnet-5.5", "openai/gpt-6.1-sol", "google/gemini-4-neon",
    )

    /** Mô hình nhẹ (việc phụ: tóm tắt, đặt tên, phán đoán nhanh): nhanh, rẻ. */
    val light: List<String> = listOf(
        "qwen/qwen3.8-omni-flash:free", "z-ai/glm-5.3-flash-free", "deepseek/deepseek-v4.1-flash-free",
        "google/gemini-3.8-flash", "anthropic/claude-haiku-5.5",
    )

    /** Mô hình xem ảnh (đọc màn hình): đều có vision. */
    val vision: List<String> = listOf(
        "qwen/qwen3.8-max:free", "qwen/qwen3.8-omni-flash:free", "google/gemini-3.8-flash", "anthropic/claude-sonnet-5.5",
    )

    fun isXKiro(baseUrl: String?): Boolean {
        val u = baseUrl?.trim()?.lowercase()?.trimEnd('/') ?: return false
        return u == BASE_URL || u.startsWith("https://$HOST/") || u == "https://$HOST"
    }

    fun byId(id: String): Model? = models.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun listed(): List<ListedModel> = models.map { it.toListed() }

    /** Điền những năng lực danh sách không ghi cho mô hình trong bộ chọn sẵn; mô hình khác giữ nguyên. */
    fun fill(m: ListedModel): ListedModel {
        val k = byId(m.id) ?: return m
        return m.copy(
            displayName = m.displayName.ifBlank { k.name },
            toolCalls = m.toolCalls ?: true,
            vision = m.vision ?: k.vision,
            contextTokens = m.contextTokens ?: k.context,
            reasoning = m.reasoning ?: (k.efforts != null),
            reasoningEfforts = m.reasoningEfforts ?: k.efforts,
        )
    }

    /** Chọn mô hình đầu tiên trong [preference] có mặt trong [available]; không có thì null. */
    fun pick(preference: List<String>, available: Collection<String>): String? {
        val set = available.mapTo(mutableSetOf()) { it.lowercase() }
        return preference.firstOrNull { it.lowercase() in set }?.let { p -> available.first { it.equals(p, ignoreCase = true) } }
    }

    private fun Model.toListed() = ListedModel(
        id = id, displayName = name, toolCalls = true, vision = vision, contextTokens = context,
        reasoning = efforts != null, reasoningEfforts = efforts, chat = true,
    )
}

package com.example.domain.model

enum class AiTool(
    val id: String,
    val title: String,
    val description: String,
    val placeholder: String
) {
    GENERAL_QA(
        id = "general_qa",
        title = "General Health Q&A",
        description = "Ask general health-related questions.",
        placeholder = "Ask any general health question..."
    ),
    SYMPTOM_CHECKER(
        id = "symptom_checker",
        title = "Symptom Checker",
        description = "Get a preliminary assessment of your symptoms.",
        placeholder = "Describe your symptoms, duration, and severity..."
    ),
    PERSONALIZED_TIPS(
        id = "personalized_tips",
        title = "Personalized Tips",
        description = "Receive health tips tailored to you.",
        placeholder = "Ask for diet, sleep, stress, or wellness tips..."
    ),
    ACTIVITY_RECOMMENDATION(
        id = "activity_recommendation",
        title = "Activity Advice",
        description = "Get advice on physical activities.",
        placeholder = "Ask for safe workouts, pacing, or recovery advice..."
    );

    companion object {
        fun fromId(id: String?): AiTool = entries.firstOrNull { it.id == id } ?: GENERAL_QA
    }
}

data class ChatAttachment(
    val uriString: String,
    val displayName: String,
    val mimeType: String
)

data class ChatMessage(
    val id: Long = 0L,
    val tool: AiTool,
    val role: String, // "user" or "model"
    val content: String,
    val attachmentName: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

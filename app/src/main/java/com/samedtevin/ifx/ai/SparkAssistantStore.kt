package com.samedtevin.ifx.ai

import android.content.Context
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.home.ui.HomeNavTab
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONArray
import org.json.JSONObject

data class PersistedAssistantMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actionType: String = "NONE",
    val actionTab: String? = null,
    val actionLabel: String? = null,
    val actionOpenRunHistory: Boolean = false,
    val actionThemeMode: String? = null,
    val actionLanguageCode: String? = null,
    val actionSparkId: String? = null,
    val actionIsNewlyCreated: Boolean = false
)

data class AssistantConversation(
    val id: String,
    val title: String,
    val updatedAtMillis: Long,
    val messages: List<PersistedAssistantMessage>
)

data class AssistantStoreSnapshot(
    val conversations: List<AssistantConversation>,
    val activeConversationId: String?
)

/**
 * Lightweight local persistence for Spark Assistant conversations.
 * Survives screen switches, tab changes, app restarts, and logouts; cleared on account deletion.
 */
object SparkAssistantStore {
    private const val PREFS_NAME = "ifx_spark_assistant_store"
    private const val KEY_CONVERSATIONS = "conversations_json"
    private const val KEY_ACTIVE_ID = "active_conversation_id"

    private val _snapshotFlow = MutableSharedFlow<AssistantStoreSnapshot>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val snapshotFlow: SharedFlow<AssistantStoreSnapshot> = _snapshotFlow.asSharedFlow()

    fun ensureLoaded(context: Context): AssistantStoreSnapshot {
        _snapshotFlow.replayCache.firstOrNull()?.let { return it }
        val loaded = load(context)
        _snapshotFlow.tryEmit(loaded)
        return loaded
    }

    fun load(context: Context): AssistantStoreSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONVERSATIONS, null)
        val activeId = prefs.getString(KEY_ACTIVE_ID, null)
        if (raw.isNullOrBlank()) {
            return AssistantStoreSnapshot(emptyList(), null)
        }
        val list = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                    val msgs = buildList {
                        for (j in 0 until msgsArr.length()) {
                            val m = msgsArr.optJSONObject(j) ?: continue
                            add(
                                PersistedAssistantMessage(
                                    id = m.optString("id"),
                                    isUser = m.optBoolean("isUser"),
                                    text = m.optString("text"),
                                    actionType = m.optString("actionType", "NONE"),
                                    actionTab = m.optString("actionTab").ifBlank { null },
                                    actionLabel = m.optString("actionLabel").ifBlank { null },
                                    actionOpenRunHistory = m.optBoolean("actionOpenRunHistory", false),
                                    actionThemeMode = m.optString("actionThemeMode").ifBlank { null },
                                    actionLanguageCode = m.optString("actionLanguageCode").ifBlank { null },
                                    actionSparkId = m.optString("actionSparkId").ifBlank { null },
                                    actionIsNewlyCreated = m.optBoolean("actionIsNewlyCreated", false)
                                )
                            )
                        }
                    }
                    add(
                        AssistantConversation(
                            id = obj.optString("id"),
                            title = obj.optString("title", "New chat"),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                            messages = msgs
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        val resolvedActive = activeId?.takeIf { id -> list.any { it.id == id } }
        return AssistantStoreSnapshot(list, resolvedActive)
    }

    fun save(context: Context, conversations: List<AssistantConversation>, activeConversationId: String?) {
        val arr = JSONArray()
        conversations.take(20).forEach { conv ->
            val msgsArr = JSONArray()
            conv.messages.takeLast(60).forEach { m ->
                msgsArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("isUser", m.isUser)
                        put("text", m.text)
                        put("actionType", m.actionType)
                        m.actionTab?.let { put("actionTab", it) }
                        m.actionLabel?.let { put("actionLabel", it) }
                        put("actionOpenRunHistory", m.actionOpenRunHistory)
                        m.actionThemeMode?.let { put("actionThemeMode", it) }
                        m.actionLanguageCode?.let { put("actionLanguageCode", it) }
                        m.actionSparkId?.let { put("actionSparkId", it) }
                        put("actionIsNewlyCreated", m.actionIsNewlyCreated)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", conv.id)
                    put("title", conv.title)
                    put("updatedAtMillis", conv.updatedAtMillis)
                    put("messages", msgsArr)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONVERSATIONS, arr.toString())
            .putString(KEY_ACTIVE_ID, activeConversationId)
            .apply()
        _snapshotFlow.tryEmit(
            AssistantStoreSnapshot(
                conversations = conversations.take(20),
                activeConversationId = activeConversationId
            )
        )
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        _snapshotFlow.tryEmit(AssistantStoreSnapshot(emptyList(), null))
    }

    fun encodeAction(action: IfxAssistantAction): PersistedAssistantMessage {
        return when (action) {
            is IfxAssistantAction.OpenPage -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "OPEN_PAGE",
                actionTab = action.tab.name,
                actionLabel = action.label,
                actionOpenRunHistory = action.openRunHistory
            )
            is IfxAssistantAction.SwitchTheme -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "SWITCH_THEME",
                actionThemeMode = action.mode.name,
                actionLabel = action.label
            )
            is IfxAssistantAction.SwitchLanguage -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "SWITCH_LANGUAGE",
                actionLanguageCode = action.language.code,
                actionLabel = action.label
            )
            is IfxAssistantAction.ShowSparkCard -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "SHOW_SPARK",
                actionSparkId = action.spark.id,
                actionIsNewlyCreated = action.isNewlyCreated
            )
            IfxAssistantAction.None -> PersistedAssistantMessage(id = "", isUser = false, text = "")
        }
    }

    fun decodeAction(
        msg: PersistedAssistantMessage,
        sparks: List<SparkRoutineItem>
    ): IfxAssistantAction = when (msg.actionType) {
        "OPEN_PAGE" -> {
            val tab = HomeNavTab.entries.firstOrNull { it.name == msg.actionTab } ?: HomeNavTab.HOME
            IfxAssistantAction.OpenPage(
                tab = tab,
                label = msg.actionLabel ?: tab.name,
                openRunHistory = msg.actionOpenRunHistory
            )
        }
        "SWITCH_THEME" -> {
            val mode = AppThemeMode.entries.firstOrNull { it.name == msg.actionThemeMode } ?: AppThemeMode.DARK
            IfxAssistantAction.SwitchTheme(mode = mode, label = msg.actionLabel ?: mode.name)
        }
        "SWITCH_LANGUAGE" -> {
            val lang = AppLanguage.entries.firstOrNull { it.code == msg.actionLanguageCode } ?: AppLanguage.ENGLISH
            IfxAssistantAction.SwitchLanguage(language = lang, label = msg.actionLabel ?: lang.nativeName)
        }
        "SHOW_SPARK" -> {
            val found = msg.actionSparkId?.let { id -> sparks.firstOrNull { it.id == id } }
            if (found != null) {
                IfxAssistantAction.ShowSparkCard(found, isNewlyCreated = msg.actionIsNewlyCreated)
            } else {
                IfxAssistantAction.None
            }
        }
        else -> IfxAssistantAction.None
    }
}

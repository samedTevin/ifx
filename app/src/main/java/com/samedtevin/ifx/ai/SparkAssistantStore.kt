package com.samedtevin.ifx.ai

import android.content.Context
import com.samedtevin.ifx.auth.FirebaseAuthService
import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.AppThemeMode
import com.samedtevin.ifx.data.local.IfxDatabaseHelper
import com.samedtevin.ifx.home.ui.HomeNavTab
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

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
    val ownerKey: String,
    val conversations: List<AssistantConversation>,
    val activeConversationId: String?
)

/**
 * Per-user SQLite-backed persistence for Spark Assistant conversations.
 * Every user (Google, Email, or Guest) has strictly isolated rows keyed by `owner_key`
 * in `ifx_local.db` (`assistant_conversations`) + a replay-1 `SharedFlow` per user
 * for instant zero-flash chat hydration.
 */
object SparkAssistantStore {
    private val userFlows = ConcurrentHashMap<String, MutableSharedFlow<AssistantStoreSnapshot>>()

    @Volatile
    private var dbHelper: IfxDatabaseHelper? = null

    private fun db(context: Context): IfxDatabaseHelper =
        dbHelper ?: synchronized(this) {
            dbHelper ?: IfxDatabaseHelper(context.applicationContext).also { dbHelper = it }
        }

    /**
     * Resolves a strict, unique storage key per account so Guests never see signed-in chats
     * and signed-in users never see each other's chats.
     */
    fun resolveOwnerKey(isGuest: Boolean, accountEmail: String?): String {
        val fbUser = FirebaseAuthService.currentUser
        if (isGuest) {
            return if (fbUser != null && fbUser.isAnonymous) {
                "guest_${fbUser.uid}"
            } else {
                "guest_local"
            }
        }
        val uid = fbUser?.takeIf { !it.isAnonymous }?.uid
        if (!uid.isNullOrBlank()) return "user_$uid"
        val cleanEmail = accountEmail?.trim()?.lowercase().orEmpty()
        if (cleanEmail.isNotBlank()) return "email_$cleanEmail"
        return "guest_local"
    }

    private fun flowFor(ownerKey: String): MutableSharedFlow<AssistantStoreSnapshot> =
        userFlows.getOrPut(ownerKey) {
            MutableSharedFlow(
                replay = 1,
                extraBufferCapacity = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST
            )
        }

    fun snapshotFlow(ownerKey: String): SharedFlow<AssistantStoreSnapshot> =
        flowFor(ownerKey).asSharedFlow()

    fun ensureLoaded(context: Context, ownerKey: String): AssistantStoreSnapshot {
        val flow = flowFor(ownerKey)
        flow.replayCache.firstOrNull()?.let { return it }
        val loaded = load(context, ownerKey)
        flow.tryEmit(loaded)
        return loaded
    }

    fun load(context: Context, ownerKey: String): AssistantStoreSnapshot {
        val rows = runCatching { db(context).getAssistantConversations(ownerKey) }.getOrDefault(emptyList())
        if (rows.isEmpty()) {
            return AssistantStoreSnapshot(ownerKey, emptyList(), null)
        }
        var activeId: String? = null
        val list = rows.map { row ->
            if (row.isActive && activeId == null) {
                activeId = row.id
            }
            val msgs = decodeMessagesJson(row.messagesJson)
            AssistantConversation(
                id = row.id,
                title = row.title,
                updatedAtMillis = row.updatedAtMillis,
                messages = msgs
            )
        }
        val resolvedActive = activeId?.takeIf { id -> list.any { it.id == id } }
        return AssistantStoreSnapshot(ownerKey, list, resolvedActive)
    }

    fun save(
        context: Context,
        ownerKey: String,
        conversations: List<AssistantConversation>,
        activeConversationId: String?
    ) {
        val trimmed = conversations.take(20)
        val rows = trimmed.map { conv ->
            IfxDatabaseHelper.AssistantConversationRow(
                id = conv.id,
                title = conv.title,
                updatedAtMillis = conv.updatedAtMillis,
                messagesJson = encodeMessagesJson(conv.messages.takeLast(60)),
                isActive = conv.id == activeConversationId
            )
        }
        runCatching { db(context).replaceAssistantConversations(ownerKey, rows) }
        flowFor(ownerKey).tryEmit(
            AssistantStoreSnapshot(
                ownerKey = ownerKey,
                conversations = trimmed,
                activeConversationId = activeConversationId
            )
        )
    }

    fun clearForOwner(context: Context, ownerKey: String) {
        runCatching { db(context).clearAssistantConversations(ownerKey) }
        flowFor(ownerKey).tryEmit(AssistantStoreSnapshot(ownerKey, emptyList(), null))
    }

    private fun decodeMessagesJson(raw: String): List<PersistedAssistantMessage> = runCatching {
        val msgsArr = JSONArray(raw)
        buildList {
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
    }.getOrDefault(emptyList())

    private fun encodeMessagesJson(messages: List<PersistedAssistantMessage>): String {
        val msgsArr = JSONArray()
        messages.forEach { m ->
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
        return msgsArr.toString()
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
            is IfxAssistantAction.OpenSpark -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "OPEN_SPARK",
                actionSparkId = action.spark.id
            )
            is IfxAssistantAction.DeleteSpark -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "DELETE_SPARK",
                actionSparkId = action.spark.id
            )
            is IfxAssistantAction.RunSpark -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "RUN_SPARK",
                actionSparkId = action.spark.id,
                actionLabel = action.startedAtMillis.toString()
            )
            IfxAssistantAction.ClearConversation -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "CLEAR_CONVERSATION"
            )
            IfxAssistantAction.StartNewChat -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "NEW_CHAT"
            )
            IfxAssistantAction.CloseAssistant -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "CLOSE_ASSISTANT"
            )
            IfxAssistantAction.CloseApp -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "CLOSE_APP"
            )
            IfxAssistantAction.StopVoiceSession -> PersistedAssistantMessage(
                id = "",
                isUser = false,
                text = "",
                actionType = "STOP_VOICE"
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
        "OPEN_SPARK" -> sparks.firstOrNull { it.id == msg.actionSparkId }?.let { IfxAssistantAction.OpenSpark(it) } ?: IfxAssistantAction.None
        "DELETE_SPARK" -> sparks.firstOrNull { it.id == msg.actionSparkId }?.let { IfxAssistantAction.DeleteSpark(it) } ?: IfxAssistantAction.None
        "RUN_SPARK" -> sparks.firstOrNull { it.id == msg.actionSparkId }
            ?.let { IfxAssistantAction.RunSpark(it, msg.actionLabel?.toLongOrNull() ?: 0L) } ?: IfxAssistantAction.None
        "CLEAR_CONVERSATION" -> IfxAssistantAction.ClearConversation
        "NEW_CHAT" -> IfxAssistantAction.StartNewChat
        "CLOSE_ASSISTANT" -> IfxAssistantAction.CloseAssistant
        "CLOSE_APP" -> IfxAssistantAction.CloseApp
        "STOP_VOICE" -> IfxAssistantAction.StopVoiceSession
        else -> IfxAssistantAction.None
    }
}

package com.samedtevin.ifx.engine

import com.samedtevin.ifx.data.AppLanguage
import com.samedtevin.ifx.data.local.RunExecutionMode
import com.samedtevin.ifx.data.local.RunExecutionStatus
import com.samedtevin.ifx.data.local.RunHistoryEntry
import com.samedtevin.ifx.home.ui.IfxText
import com.samedtevin.ifx.home.ui.SparkEditableParam
import com.samedtevin.ifx.home.ui.SparkIconKind
import com.samedtevin.ifx.home.ui.SparkParamType
import com.samedtevin.ifx.home.ui.SparkRoutineItem
import com.samedtevin.ifx.home.ui.localizePresetParamValue
import com.samedtevin.ifx.home.ui.localizeRunText
import com.samedtevin.ifx.home.ui.localizedAbout
import com.samedtevin.ifx.home.ui.localizedActions
import com.samedtevin.ifx.home.ui.localizedTitle
import com.samedtevin.ifx.home.ui.localizedTriggerText
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Core IFX Automation Engine implementing the proposal's deterministic pipeline:
 *   1. Parameter & Step Validation
 *   2. Trigger Evaluation (When)
 *   3. Condition Evaluation (If)
 *   4. Action Classification & Dispatch (Do) — or zero-side-effect simulation in DRY_RUN mode.
 */
object IfxWorkflowEngine {

    private val time12hRegex = Regex("""^(0?[1-9]|1[0-2]):[0-5]\d\s?(AM|PM)$""", RegexOption.IGNORE_CASE)
    private val time24hRegex = Regex("""^([01]?\d|2[0-3]):[0-5]\d$""")
    private const val LONG_EMAIL_CHARS = 600
    private val numberPrefixRegex = Regex("""^\d+""")

    suspend fun execute(
        spark: SparkRoutineItem,
        mode: RunExecutionMode,
        context: SparkExecutionContext = SparkExecutionContext(),
        dispatcher: IfxActionDispatcher = DryRunNoOpDispatcher
    ): WorkflowExecutionOutcome {
        val startedNano = System.nanoTime()
        val trace = mutableListOf<String>()
        val triggerKind = classifyTrigger(spark)

        // 1. Validate Spark parameters & step descriptions before running
        val validationErrors = validateSpark(spark)
        if (validationErrors.isNotEmpty()) {
            trace.addAll(validationErrors.mapIndexed { idx, err -> "${idx + 1}. [Validation] $err" })
            return buildOutcome(
                spark = spark,
                mode = mode,
                status = RunExecutionStatus.FAILED,
                triggerKind = triggerKind,
                startedNano = startedNano,
                summary = "Blocked by validation: ${validationErrors.first()}",
                trace = trace,
                actionsCount = 0
            )
        }

        // 2. Evaluate Trigger (When)
        val resolvedTrigger = spark.resolvedTriggerText()
        val triggerError = evaluateTrigger(spark, triggerKind, context)
        if (triggerError != null) {
            trace.add("1. [Trigger] $resolvedTrigger — skipped ($triggerError)")
            return buildOutcome(
                spark = spark,
                mode = mode,
                status = RunExecutionStatus.SKIPPED,
                triggerKind = triggerKind,
                startedNano = startedNano,
                summary = triggerError,
                trace = trace,
                actionsCount = 0
            )
        }
        trace.add("1. [Trigger] $resolvedTrigger — matched")

        // 3. Evaluate Condition (If — e.g., Repeat / Day-of-week filter)
        val conditionResult = evaluateCondition(spark, context)
        if (conditionResult.blockedReason != null) {
            trace.add("2. [Condition] ${conditionResult.blockedReason}")
            return buildOutcome(
                spark = spark,
                mode = mode,
                status = RunExecutionStatus.SKIPPED,
                triggerKind = triggerKind,
                startedNano = startedNano,
                summary = conditionResult.blockedReason,
                trace = trace,
                actionsCount = 0
            )
        }
        if (conditionResult.passedNote != null) {
            trace.add("2. [Condition] ${conditionResult.passedNote}")
        }

        // 4. Parse & Execute (or Simulate) Actions
        val parsedActions = parseActions(spark, context)
        var executedCount = 0
        val done = mutableSetOf<SparkActionKind>()
        var skippedReason: String? = null

        for (action in parsedActions) {
            val stepNumber = trace.size + 1
            val sourceKey = context.emailId?.let { "${spark.id}_${it}_${action.stepNumber}" }
            if (mode == RunExecutionMode.DRY_RUN) {
                val simDetail = when (action.kind) {
                    SparkActionKind.SEND_NOTIFICATION ->
                        "[Dry-Run Notification] \"${action.title}\" -> ${action.body}"
                    SparkActionKind.ADD_CALENDAR_EVENT ->
                        "[Dry-Run Calendar] Event \"${action.title}\" (${action.durationMinutes}m, reminder ${action.reminderMinutes}m before)"
                    SparkActionKind.SAVE_NOTEBOOK_ENTRY ->
                        "[Dry-Run Notebook] Save note \"${action.title}\" (#${action.targetTagOrCalendar})"
                }
                trace.add("$stepNumber. $simDetail")
                executedCount++
            } else {
                val eventStart = if (action.kind == SparkActionKind.ADD_CALENDAR_EVENT) eventStartMillis(spark, context) else null
                if (action.kind == SparkActionKind.ADD_CALENDAR_EVENT) {
                    val reason = when {
                        eventStart == null && context.emailNamesNoDate -> IfxText.EMAIL_WITHOUT_DATE.en
                        eventStart == null -> IfxText.EMAIL_NOT_READ.en
                        context.emailId != null && eventStart < startOfDay(context.referenceTimeMillis) -> IfxText.EMAIL_DATE_PASSED.en
                        else -> null
                    }
                    if (reason != null) {
                        trace.add("$stepNumber. [Skipped] $reason")
                        skippedReason = reason
                        continue
                    }
                }
                val dispatchResult = when (action.kind) {
                    SparkActionKind.SEND_NOTIFICATION -> dispatcher.sendNotification(
                        sparkId = spark.id,
                        sparkTitle = spark.title,
                        title = action.title,
                        message = action.body
                    )
                    SparkActionKind.ADD_CALENDAR_EVENT -> dispatcher.addCalendarEvent(
                        title = action.title,
                        description = action.body,
                        startMillis = eventStart ?: context.referenceTimeMillis,
                        durationMinutes = action.durationMinutes,
                        reminderMinutes = action.reminderMinutes,
                        sourceKey = sourceKey
                    )
                    SparkActionKind.SAVE_NOTEBOOK_ENTRY -> dispatcher.saveNotebookNote(
                        sparkId = spark.id,
                        sparkTitle = spark.title,
                        title = action.title,
                        content = action.body,
                        tags = listOf(spark.topic.label, action.targetTagOrCalendar).distinct(),
                        sourceKey = sourceKey
                    )
                }

                if (!dispatchResult.succeeded) {
                    trace.add("$stepNumber. [Action Failed] ${dispatchResult.detail}")
                    return buildOutcome(
                        spark = spark,
                        mode = mode,
                        status = RunExecutionStatus.FAILED,
                        triggerKind = triggerKind,
                        startedNano = startedNano,
                        summary = dispatchResult.detail,
                        trace = trace,
                        actionsCount = executedCount
                    )
                }

                trace.add("$stepNumber. [Executed] ${dispatchResult.detail}")
                executedCount++
                done += action.kind
            }
        }

        val summary = if (mode == RunExecutionMode.DRY_RUN) {
            "Dry-run simulated $executedCount action${if (executedCount == 1) "" else "s"} cleanly with zero side effects."
        } else {
            skippedReason ?: when {
                SparkActionKind.ADD_CALENDAR_EVENT in done && SparkActionKind.SAVE_NOTEBOOK_ENTRY in done -> IfxText.DONE_CALENDAR_AND_NOTE
                SparkActionKind.ADD_CALENDAR_EVENT in done -> IfxText.DONE_CALENDAR
                SparkActionKind.SAVE_NOTEBOOK_ENTRY in done -> IfxText.DONE_NOTE
                else -> IfxText.DONE_REMINDER
            }.en
        }

        return buildOutcome(
            spark = spark,
            mode = mode,
            status = if (executedCount == 0 && skippedReason != null) RunExecutionStatus.SKIPPED else RunExecutionStatus.PASSED,
            triggerKind = triggerKind,
            startedNano = startedNano,
            summary = summary,
            trace = trace,
            actionsCount = executedCount
        )
    }

    fun classifyTrigger(spark: SparkRoutineItem): SparkTriggerKind {
        val triggerLower = spark.resolvedTriggerText().lowercase()
        return when {
            spark.primaryIcon == SparkIconKind.MAIL_DEADLINE ||
                spark.primaryIcon == SparkIconKind.RECEIPT_DOC ||
                triggerLower.contains("email") ||
                triggerLower.contains("inbox") -> SparkTriggerKind.EMAIL_KEYWORD

            spark.primaryIcon == SparkIconKind.CALENDAR_EVENT ||
                triggerLower.contains("event starts") ||
                triggerLower.contains("calendar") -> SparkTriggerKind.CALENDAR_UPCOMING

            spark.params.any { it.type == SparkParamType.TIME } ||
                triggerLower.contains("clock hits") ||
                triggerLower.contains("every ") -> SparkTriggerKind.SCHEDULE_TIME

            else -> SparkTriggerKind.CUSTOM_EVENT
        }
    }

    fun validateSpark(spark: SparkRoutineItem): List<String> {
        val errors = mutableListOf<String>()
        if (spark.title.trim().length < 2) {
            errors.add("Spark title cannot be empty.")
        }
        if (spark.resolvedTriggerText().trim().length < 3) {
            errors.add("Trigger description is too short.")
        }
        val actions = spark.resolvedActions()
        if (actions.isEmpty() || actions.any { it.trim().length < 3 }) {
            errors.add("Each action step must have a valid description.")
        }

        spark.params.forEach { param ->
            val err = validateParameter(param)
            if (err != null) errors.add("${param.label}: $err")
        }
        return errors
    }

    fun validateParameter(param: SparkEditableParam): String? {
        val v = param.value.trim()
        if (v.isEmpty()) return "Value is required."
        return when (param.type) {
            SparkParamType.TIME -> {
                if (!time12hRegex.matches(v) && !time24hRegex.matches(v)) {
                    "Time \"$v\" must use HH:MM AM/PM or 24-hour HH:MM format."
                } else {
                    null
                }
            }
            SparkParamType.DURATION -> {
                val num = numberPrefixRegex.find(v)?.value?.toIntOrNull()
                if (num == null || num <= 0) {
                    "Duration \"$v\" must start with a positive number."
                } else {
                    null
                }
            }
            else -> if (v.length < 2) "Value \"$v\" is too short." else null
        }
    }

    fun parseActions(
        spark: SparkRoutineItem,
        context: SparkExecutionContext = SparkExecutionContext()
    ): List<ParsedSparkAction> {
        val rawActions = spark.resolvedActions().ifEmpty { listOf("Send notification for ${spark.title}") }
        val result = mutableListOf<ParsedSparkAction>()
        val formattedTime = SimpleDateFormat("EEE, d MMM · HH:mm", context.language.toJavaLocale())
            .format(Date(context.referenceTimeMillis))

        val durationParam = spark.params.firstOrNull { it.type == SparkParamType.DURATION }?.value ?: "45 min"
        val parsedMinutes = parseMinutesFromLabel(durationParam, defaultMinutes = 45)
        val destinationParam = spark.params.firstOrNull { it.type == SparkParamType.DESTINATION }?.value ?: spark.topic.label

        val shownTitle = spark.localizedTitle(context.language)
        val shownActions = spark.localizedActions(context.language)

        // Before a calendar event, the notification is about that event.
        val eventStart = context.eventStartMillisOverride
            ?.takeIf { classifyTrigger(spark) == SparkTriggerKind.CALENDAR_UPCOMING }
        fun param(key: String): String? =
            spark.params.firstOrNull { it.key == key }?.value?.let { localizePresetParamValue(it, context.language) }?.ifBlank { null }
        // What the user wants to be told, not what the Spark does.
        fun notificationText(action: String): String {
            val own = if (spark.isOfficial) null else reminderIn(action).takeUnless { it.equals(shownTitle, ignoreCase = true) }
            return if (context.emailId != null) {
                listOfNotNull(own?.ifBlank { null }, emailNews(context)).joinToString("\n")
            } else if (eventStart != null) {
                val event = context.eventTitleOverride ?: shownTitle
                val text = CalendarWatch.announcement(event, eventStart, context.referenceTimeMillis, context.language)
                listOfNotNull(text, own?.ifBlank { null }).joinToString("\n")
            } else {
                when (spark.id) {
                    "morning_briefing" -> IfxText.DAY_STARTS.of(context.language)
                    "routine_reminder", "night_winddown" -> param("activity")
                    "focus_session" -> listOfNotNull(param("label"), param("duration")).joinToString(" · ")
                    else -> own
                }?.ifBlank { null } ?: IfxText.IT_IS_TIME.of(context.language)
            }
        }

        rawActions.forEachIndexed { idx, rawOriginal ->
            val tag = SparkStepTag.of(rawOriginal)
            val raw = SparkStepTag.strip(rawOriginal)
            val lower = raw.lowercase()
            val shownAction = if (spark.isOfficial) shownActions.getOrNull(idx) ?: raw else raw

            val mentionsCalendar = if (tag != null) tag == SparkStepTag.CALENDAR else
                lower.contains("calendar") ||
                (!spark.isOfficial && idx == 0 && spark.actionIcon == SparkIconKind.CALENDAR_EVENT)
            val mentionsNotebook = if (tag != null) tag == SparkStepTag.NOTEBOOK else
                lower.contains("notebook") ||
                lower.contains("prep note") ||
                (lower.contains("save ") && lower.contains("note")) ||
                lower.contains("log entry") ||
                (!spark.isOfficial && idx == 0 && spark.actionIcon == SparkIconKind.NOTEBOOK_PAGE)
            val mentionsHeadsUpNotif = lower.contains("send heads-up") || lower.contains("send reminder")

            val keywordSuffix = spark.params.firstOrNull { it.type == SparkParamType.KEYWORD }
                ?.value?.takeIf { it.isNotBlank() }
                ?.let { " ($it)" }
                .orEmpty()
            val calTitle = context.eventTitleOverride
                ?: if (!spark.isOfficial) raw else "$shownTitle$keywordSuffix"

            val noteTitle = buildNotebookTitle(spark, context)
            val noteBody = buildNotebookBody(spark, context, formattedTime)

            if (mentionsCalendar && mentionsNotebook) {
                // Compound action (e.g. "Add to Calendar & save a note") -> expand into both real steps!
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.ADD_CALENDAR_EVENT,
                        rawLabel = raw,
                        title = calTitle,
                        body = noteBody,
                        targetTagOrCalendar = destinationParam,
                        reminderMinutes = parsedMinutes.coerceIn(5, 1440),
                        durationMinutes = 45
                    )
                )
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.SAVE_NOTEBOOK_ENTRY,
                        rawLabel = raw,
                        title = noteTitle,
                        body = noteBody,
                        targetTagOrCalendar = destinationParam
                    )
                )
            } else if (mentionsHeadsUpNotif && mentionsNotebook) {
                // Compound action (e.g. "Send heads-up & open prep note" in Meeting Heads-Up)
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.SEND_NOTIFICATION,
                        rawLabel = raw,
                        title = shownTitle,
                        body = notificationText(shownAction),
                        targetTagOrCalendar = destinationParam,
                        durationMinutes = parsedMinutes
                    )
                )
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.SAVE_NOTEBOOK_ENTRY,
                        rawLabel = raw,
                        title = noteTitle,
                        body = noteBody,
                        targetTagOrCalendar = destinationParam
                    )
                )
            } else if (mentionsCalendar) {
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.ADD_CALENDAR_EVENT,
                        rawLabel = raw,
                        title = calTitle,
                        body = noteBody,
                        targetTagOrCalendar = destinationParam,
                        reminderMinutes = parsedMinutes.coerceIn(5, 1440),
                        durationMinutes = 45
                    )
                )
            } else if (mentionsNotebook) {
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.SAVE_NOTEBOOK_ENTRY,
                        rawLabel = raw,
                        title = noteTitle,
                        body = noteBody,
                        targetTagOrCalendar = destinationParam
                    )
                )
            } else {
                result.add(
                    ParsedSparkAction(
                        stepNumber = result.size + 1,
                        kind = SparkActionKind.SEND_NOTIFICATION,
                        rawLabel = raw,
                        title = shownTitle,
                        body = notificationText(shownAction),
                        targetTagOrCalendar = destinationParam,
                        durationMinutes = parsedMinutes
                    )
                )
            }
        }
        return result
    }

    /** An email has to say itself when its event is, unless the user has chosen a time. Null if it does not. Never a guess. */
    private fun eventStartMillis(spark: SparkRoutineItem, context: SparkExecutionContext): Long? {
        context.eventStartMillisOverride?.let { return it }
        if (context.emailId != null && spark.params.none { it.type == SparkParamType.TIME }) return null
        return computeSuggestedEventStartMillis(
            spark = spark,
            nowMillis = context.referenceTimeMillis,
            incomingText = context.sampleIncomingText.takeIf { context.emailId == null }
        )
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun evaluateTrigger(
        spark: SparkRoutineItem,
        triggerKind: SparkTriggerKind,
        context: SparkExecutionContext
    ): String? {
        if (!context.enforceStrictTriggerMatch && context.sampleIncomingText == null) {
            return null
        }

        // Gmail has looked for the keyword in the whole email. The text here is only its beginning.
        if (triggerKind == SparkTriggerKind.EMAIL_KEYWORD && context.emailId == null) {
            val keyword = spark.params.firstOrNull { it.type == SparkParamType.KEYWORD }?.value?.trim().orEmpty()
            val sample = context.sampleIncomingText?.trim().orEmpty()
            if (context.enforceStrictTriggerMatch && context.sampleIncomingText != null && sample.isEmpty()) {
                return IfxText.NO_EMAIL_MATCHED.of(AppLanguage.ENGLISH, keyword)
            }
            if (keyword.isNotEmpty() && sample.isNotEmpty() && !sample.contains(keyword, ignoreCase = true)) {
                return "Incoming text did not contain keyword \"$keyword\"."
            }
        }
        return null
    }

    private data class ConditionCheck(
        val passedNote: String? = null,
        val blockedReason: String? = null
    )

    private fun evaluateCondition(
        spark: SparkRoutineItem,
        context: SparkExecutionContext
    ): ConditionCheck {
        val dayParam = spark.params.firstOrNull { it.type == SparkParamType.DAY }?.value?.trim()
            ?: return ConditionCheck()

        if (parseRuleDate(dayParam) != null) {
            val today = formatRuleDate(context.referenceTimeMillis)
            return if (context.enforceStrictTriggerMatch && !dayParam.equals(today, ignoreCase = true)) {
                ConditionCheck(blockedReason = "Skipped because today is $today (expects $dayParam).")
            } else {
                ConditionCheck(passedNote = "Day rule: $dayParam")
            }
        }

        val activeDay = context.sampleDayOfWeek ?: run {
            if (!context.enforceStrictTriggerMatch) return ConditionCheck(passedNote = "Schedule rule \"$dayParam\" active")
            SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date(context.referenceTimeMillis))
        }

        val isWeekend = activeDay.equals("Saturday", ignoreCase = true) ||
            activeDay.equals("Sunday", ignoreCase = true)

        return when {
            dayParam.equals("Daily", ignoreCase = true) ->
                ConditionCheck(passedNote = "Daily schedule matched ($activeDay)")
            dayParam.equals("Weekdays", ignoreCase = true) -> {
                if (isWeekend && context.enforceStrictTriggerMatch) {
                    ConditionCheck(blockedReason = "Skipped because $activeDay is not in Weekdays.")
                } else {
                    ConditionCheck(passedNote = "Schedule window: Weekdays")
                }
            }
            dayParam.equals("Weekends", ignoreCase = true) -> {
                if (!isWeekend && context.enforceStrictTriggerMatch) {
                    ConditionCheck(blockedReason = "Skipped because $activeDay is not in Weekends.")
                } else {
                    ConditionCheck(passedNote = "Schedule window: Weekends")
                }
            }
            else -> {
                if (!dayParam.equals(activeDay, ignoreCase = true) && context.enforceStrictTriggerMatch) {
                    ConditionCheck(blockedReason = "Skipped because today is $activeDay (expects $dayParam).")
                } else {
                    ConditionCheck(passedNote = "Day rule: $dayParam")
                }
            }
        }
    }

    private fun emailNews(context: SparkExecutionContext): String {
        val sender = cleanEmailSenderName(emailHeader(context, "From:"))
        val subject = emailHeader(context, "Subject:")
        return if (sender.isBlank() || subject.isBlank()) {
            IfxText.EMAIL_ARRIVED.of(context.language, subject.ifBlank { sender })
        } else {
            IfxText.EMAIL_ARRIVED_FROM.of(context.language, sender, subject)
        }
    }

    private val sendWords = listOf(
        // When it happens is not what the user wants to read
        Regex("""^(send|show|give|notify|alert|remind)\b.*?\b(notification|reminder|alert|me)\s+(when|whenever|if|once|as soon as|every time)\b.*$""", RegexOption.IGNORE_CASE),
        Regex("""^(please\s+)?(send|show|push|give|create)\s+(me\s+)?((an?|the)\s+)?(\w+\s+)?(notification|reminder|alert)s?\b(\s+(to me|to|that says|saying|that|about|for|with))?[\s:–-]*""", RegexOption.IGNORE_CASE),
        Regex("""^(remind|notify|alert)(\s+me)?\b(\s+(to|that|about))?[\s:–-]*""", RegexOption.IGNORE_CASE),
        Regex("""^(bildirim|hatırlatma|hatırlatıcı)(\s+(gönder|ver|göster))?\.?\s*(:\s*|$)""", RegexOption.IGNORE_CASE),
        Regex("""\s+(bildirimi|hatırlatması|hatırlatıcısı)\s+(gönder|ver|göster)\.?$""", RegexOption.IGNORE_CASE)
    )

    /** "Send a notification: Drink water" is an order to the app. The user only wants to read "Drink water". */
    internal fun reminderIn(action: String): String =
        sendWords.fold(action.trim()) { text, words -> words.replace(text, "") }
            .trim().trim('"', '\'', '“', '”', ' ')
            .takeUnless { SparkStepTag.isOnlyAnOrder(it) }.orEmpty()
            .replaceFirstChar { it.uppercase() }

    /** Title and text for a run in the background that has no notification of its own: what came, and where it is now. */
    fun doneNotification(spark: SparkRoutineItem, context: SparkExecutionContext, summary: String): Pair<String, String> {
        val language = context.language
        val title = if (context.emailId != null) {
            IfxText.EMAIL_ARRIVED.of(language, emailHeader(context, "Subject:").ifBlank { cleanEmailSenderName(emailHeader(context, "From:")) })
        } else {
            spark.localizedTitle(language)
        }
        val start = context.eventStartMillisOverride?.takeIf { summary == IfxText.DONE_CALENDAR.en || summary == IfxText.DONE_CALENDAR_AND_NOTE.en }
        val date = start?.let {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, language.toJavaLocale()).format(Date(it))
        }
        return title to listOfNotNull(date, localizeRunText(summary, language)).joinToString("\n")
    }

    private fun emailHeader(context: SparkExecutionContext, name: String): String =
        context.sampleIncomingText.orEmpty().lineSequence().firstOrNull { it.startsWith(name) }?.substringAfter(":")?.trim().orEmpty()

    fun usesCalendar(spark: SparkRoutineItem): Boolean = parseActions(spark).any { it.kind == SparkActionKind.ADD_CALENDAR_EVENT }

    private fun buildNotebookTitle(
        spark: SparkRoutineItem,
        context: SparkExecutionContext
    ): String {
        val incoming = context.sampleIncomingText?.trim().orEmpty()
        val subjectLine = incoming.lineSequence()
            .firstOrNull { it.startsWith("Subject:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("(No subject)", ignoreCase = true) }
        val overrideTitle = context.eventTitleOverride?.trim()?.takeIf { it.isNotBlank() }
        // The note keeps the title of the email. The one that AI has made up is for the calendar.
        (if (context.emailId != null) subjectLine ?: overrideTitle else overrideTitle ?: subjectLine)?.let { return it }

        val shortDate = SimpleDateFormat("d MMM", context.language.toJavaLocale()).format(Date(context.referenceTimeMillis))
        return "${spark.localizedTitle(context.language)} ($shortDate)"
    }

    private fun buildNotebookBody(
        spark: SparkRoutineItem,
        context: SparkExecutionContext,
        formattedTime: String
    ): String {
        val incoming = context.sampleIncomingText?.trim().orEmpty()
        val isStructuredEmail = incoming.contains("Subject:", ignoreCase = true) ||
            incoming.contains("From:", ignoreCase = true)

        if (!isStructuredEmail) {
            return buildString {
                if (incoming.isNotBlank()) {
                    append(incoming)
                } else {
                    append(spark.localizedAbout(context.language))
                }
                append("\n\n").append(IfxText.NOTE_SAVED_ON.of(context.language, formattedTime))
            }
        }

        // Parse clean human-readable fields from the email instead of dumping raw Gmail headers
        val lines = incoming.lines()
        val rawFrom = lines.firstOrNull { it.startsWith("From:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty()
        val cleanSender = cleanEmailSenderName(rawFrom)
        val aiSummary = lines.firstOrNull { it.startsWith("Summary:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty()

        // The email in its own words (everything after the header block)
        val emailText = unwrapLines(incoming.substringAfter("\n\n", missingDelimiterValue = ""))
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
        val subject = lines.firstOrNull { it.startsWith("Subject:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty()

        val dueFormatted = context.eventStartMillisOverride?.let {
            SimpleDateFormat("EEE, d MMM · HH:mm", context.language.toJavaLocale()).format(Date(it))
        }

        return buildString {
            // Only a long email needs a summary. A short one is read as fast as its summary.
            if (aiSummary.isNotBlank() && emailText.length > LONG_EMAIL_CHARS) {
                append(IfxText.NOTE_SUMMARY.of(context.language, aiSummary)).append("\n\n")
            }
            append(emailText.ifBlank { subject.ifBlank { spark.localizedAbout(context.language) } })

            val metaLines = mutableListOf<String>()
            if (!dueFormatted.isNullOrBlank()) metaLines.add(IfxText.NOTE_WHEN.of(context.language, dueFormatted))
            if (cleanSender.isNotBlank()) metaLines.add(IfxText.NOTE_FROM.of(context.language, cleanSender))
            if (metaLines.isNotEmpty()) {
                append("\n\n")
                append(metaLines.joinToString("\n"))
            }
        }.trim()
    }

    /** Emails break their lines after about 75 characters, wherever that is. Such a line goes on in the next one. */
    internal fun unwrapLines(text: String): String {
        val lines = text.lines()
        return buildString {
            lines.forEachIndexed { index, line ->
                append(line)
                val next = lines.getOrNull(index + 1) ?: return@forEachIndexed
                val nextWord = next.substringBefore(' ')
                val isFull = line.length <= 80 && line.length + 1 + nextWord.length > 72
                append(if (isFull && line.length > 40 && nextWord.isNotBlank()) ' ' else '\n')
            }
        }
    }

    private fun cleanEmailSenderName(rawFrom: String): String {
        if (rawFrom.isBlank()) return ""
        val beforeBracket = rawFrom.substringBefore("<").trim().trim('"', '\'')
        return if (beforeBracket.isNotBlank()) {
            beforeBracket
        } else {
            rawFrom.substringAfter("<").substringBefore(">").trim()
        }
    }

    internal fun parseMinutesFromLabel(raw: String, defaultMinutes: Int): Int {
        val lower = raw.lowercase()
        val num = numberPrefixRegex.find(lower.trim())?.value?.toIntOrNull() ?: return defaultMinutes
        return when {
            lower.contains("day") -> num * 24 * 60
            lower.contains("hour") || lower.contains("hr") -> num * 60
            else -> num
        }
    }

    fun computeSuggestedEventStartMillis(
        spark: SparkRoutineItem,
        nowMillis: Long,
        incomingText: String? = null
    ): Long {
        // 1. If a real email/message mentions a date or time (e.g. "tomorrow at 8 am" or "14 december 2026 and 4:00 am"), honor it!
        if (!incomingText.isNullOrBlank()) {
            extractDateTimeFromText(incomingText, nowMillis)?.let { return it }
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        // Apply explicit date if user picked a specific date in Builder (e.g. "Dec 14, 2026")
        val dayParam = spark.params.firstOrNull { it.type == SparkParamType.DAY }?.value?.trim()
        var hasExplicitDate = false
        if (!dayParam.isNullOrBlank()) {
            try {
                val parsedDate = SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).parse(dayParam)
                if (parsedDate != null) {
                    val dateCal = Calendar.getInstance().apply { time = parsedDate }
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
                    cal.set(Calendar.MONTH, dateCal.get(Calendar.MONTH))
                    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, dateCal.get(Calendar.DAY_OF_MONTH).coerceAtMost(maxDay))
                    hasExplicitDate = true
                }
            } catch (_: Exception) {
            }
        }

        val timeParam = spark.params.firstOrNull { it.type == SparkParamType.TIME }?.value
        if (timeParam != null) {
            val parsedHourMin = parseHourMinute(timeParam)
            if (parsedHourMin != null) {
                cal.set(Calendar.HOUR_OF_DAY, parsedHourMin.first)
                cal.set(Calendar.MINUTE, parsedHourMin.second)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                // Only roll to tomorrow if no explicit date was chosen AND the time was more than 5 min ago
                if (!hasExplicitDate && cal.timeInMillis < nowMillis - 5 * 60_000L) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                return cal.timeInMillis
            }
        }

        if (hasExplicitDate) {
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        // Default when no time param exists: 15 minutes from now so it lands visibly right on today's timeline!
        cal.add(Calendar.MINUTE, 15)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    internal fun extractDateTimeFromText(rawText: String, nowMillis: Long): Long? {
        // Strip email header "Date:" line so we parse the deadline inside the subject/body, not the sent timestamp
        val cleaned = rawText.lines()
            .filterNot { it.trimStart().startsWith("Date:", ignoreCase = true) || it.trimStart().startsWith("From:", ignoreCase = true) }
            .joinToString(" ")
        val lower = cleaned.lowercase(Locale.ENGLISH)

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        var foundDate = false
        var foundTime = false

        val monthMap = mapOf(
            "january" to Calendar.JANUARY, "jan" to Calendar.JANUARY, "ocak" to Calendar.JANUARY,
            "february" to Calendar.FEBRUARY, "feb" to Calendar.FEBRUARY, "şubat" to Calendar.FEBRUARY,
            "march" to Calendar.MARCH, "mar" to Calendar.MARCH, "mart" to Calendar.MARCH,
            "april" to Calendar.APRIL, "apr" to Calendar.APRIL, "nisan" to Calendar.APRIL,
            "may" to Calendar.MAY, "mayıs" to Calendar.MAY,
            "june" to Calendar.JUNE, "jun" to Calendar.JUNE, "haziran" to Calendar.JUNE,
            "july" to Calendar.JULY, "jul" to Calendar.JULY, "temmuz" to Calendar.JULY,
            "august" to Calendar.AUGUST, "aug" to Calendar.AUGUST, "ağustos" to Calendar.AUGUST,
            "september" to Calendar.SEPTEMBER, "sep" to Calendar.SEPTEMBER, "sept" to Calendar.SEPTEMBER, "eylül" to Calendar.SEPTEMBER,
            "october" to Calendar.OCTOBER, "oct" to Calendar.OCTOBER, "ekim" to Calendar.OCTOBER,
            "november" to Calendar.NOVEMBER, "nov" to Calendar.NOVEMBER, "kasım" to Calendar.NOVEMBER,
            "december" to Calendar.DECEMBER, "dec" to Calendar.DECEMBER, "aralık" to Calendar.DECEMBER
        )

        // Match "14 december 2026" / "14 dec" OR "december 14, 2026" / "dec 14"
        val dayMonthRegex = Regex("""\b(\d{1,2})\s+([a-zçğıöşü]{3,10})(?:\s+(\d{4}))?\b""")
        val dmMatch = dayMonthRegex.findAll(lower).firstOrNull { m ->
            monthMap.containsKey(m.groupValues[2])
        }
        val monthDayRegex = Regex("""\b([a-zçğıöşü]{3,10})\s+(\d{1,2})(?:st|nd|rd|th)?(?:\s*,?\s*(\d{4}))?\b""")
        val mdMatch = if (dmMatch == null) {
            monthDayRegex.findAll(lower).firstOrNull { m ->
                monthMap.containsKey(m.groupValues[1])
            }
        } else null

        if (dmMatch != null) {
            val day = dmMatch.groupValues[1].toIntOrNull()
            val month = monthMap[dmMatch.groupValues[2]]
            val year = dmMatch.groupValues[3].toIntOrNull()
            if (day != null && day in 1..31 && month != null) {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                if (year != null) cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, day.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
                foundDate = true
            }
        } else if (mdMatch != null) {
            val month = monthMap[mdMatch.groupValues[1]]
            val day = mdMatch.groupValues[2].toIntOrNull()
            val year = mdMatch.groupValues[3].toIntOrNull()
            if (day != null && day in 1..31 && month != null) {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                if (year != null) cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, day.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
                foundDate = true
            }
        } else if (lower.contains("tomorrow") || lower.contains("yarın")) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            foundDate = true
        } else if (lower.contains("today") || lower.contains("bugün")) {
            foundDate = true
        }

        // Match "8 am", "8:30 am", "4:00 am", "5 pm", or "14:30"
        val timeAmPmRegex = Regex("""\b(1[0-2]|0?[1-9])(?::([0-5]\d))?\s*(am|pm)\b""")
        val amPmMatch = timeAmPmRegex.find(lower)
        if (amPmMatch != null) {
            var hour = amPmMatch.groupValues[1].toInt()
            val minute = amPmMatch.groupValues[2].toIntOrNull() ?: 0
            val meridiem = amPmMatch.groupValues[3]
            if (meridiem == "pm" && hour != 12) hour += 12
            if (meridiem == "am" && hour == 12) hour = 0
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            foundTime = true
        } else {
            val time24Regex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
            val t24 = time24Regex.find(lower)
            if (t24 != null) {
                cal.set(Calendar.HOUR_OF_DAY, t24.groupValues[1].toInt())
                cal.set(Calendar.MINUTE, t24.groupValues[2].toInt())
                foundTime = true
            }
        }

        if (!foundDate && !foundTime) return null
        if (foundDate && !foundTime) {
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
        }
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (!foundDate && cal.timeInMillis < nowMillis - 5 * 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val yearIsWritten = (dmMatch ?: mdMatch)?.groupValues?.get(3).orEmpty().isNotEmpty()
        return if (yearIsWritten) cal.timeInMillis else YearInText.next(cal.timeInMillis, nowMillis)
    }

    internal fun parseHourMinute(raw: String): Pair<Int, Int>? {
        val clean = raw.trim().uppercase(Locale.US)
        if (time24hRegex.matches(clean)) {
            val parts = clean.split(":")
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            return h to m
        }
        val match12 = Regex("""^(0?[1-9]|1[0-2]):([0-5]\d)\s?(AM|PM)$""").matchEntire(clean) ?: return null
        var hour = match12.groupValues[1].toInt()
        val minute = match12.groupValues[2].toInt()
        val amPm = match12.groupValues[3]
        if (amPm == "PM" && hour != 12) hour += 12
        if (amPm == "AM" && hour == 12) hour = 0
        return hour to minute
    }

    private fun buildOutcome(
        spark: SparkRoutineItem,
        mode: RunExecutionMode,
        status: RunExecutionStatus,
        triggerKind: SparkTriggerKind,
        startedNano: Long,
        summary: String,
        trace: List<String>,
        actionsCount: Int
    ): WorkflowExecutionOutcome {
        val elapsedMs = ((System.nanoTime() - startedNano) / 1_000_000L).coerceAtLeast(1L)
        val now = System.currentTimeMillis()
        val history = RunHistoryEntry(
            id = "run_${mode.name.lowercase()}_$now",
            sparkId = spark.id,
            sparkTitle = spark.title,
            iconKind = spark.primaryIcon,
            mode = mode,
            status = status,
            durationMs = elapsedMs,
            summary = summary,
            stepTrace = trace,
            timestampMillis = now
        )
        return WorkflowExecutionOutcome(
            status = status,
            mode = mode,
            triggerKind = triggerKind,
            durationMs = elapsedMs,
            summary = summary,
            stepTrace = trace,
            actionsExecutedCount = actionsCount,
            historyEntry = history
        )
    }
}

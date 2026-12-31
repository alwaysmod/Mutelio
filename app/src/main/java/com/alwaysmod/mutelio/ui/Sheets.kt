package com.alwaysmod.mutelio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.calendar.CalendarEvent
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.Session
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.ui.theme.Ink
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.Muted
import com.alwaysmod.mutelio.ui.theme.Sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Panel(title: String, note: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onClose, containerColor = Sheet, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(title, color = Ink, fontFamily = Figtree, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text(note, color = Muted, fontFamily = Figtree, fontSize = 16.sp)
            content()
        }
    }
}

private fun span(begin: Long, end: Long) = "${TimeRules.format(begin)} to ${TimeRules.format(end)}"

@Composable
fun EventsSheet(
    /** Null while the calendar is being read. */
    events: List<CalendarEvent>?,
    now: Long,
    mode: Mode,
    added: Set<String>,
    onToggle: (CalendarEvent) -> Unit,
    onClose: () -> Unit,
) {
    val verb = if (mode == Mode.SILENT) "Silent" else "Vibrate"
    Panel("Calendar events", "$verb for an event in the next 12 hours", onClose) {
        if (events?.isEmpty() == true) Text("Nothing on in the next 12 hours.", color = Ink, fontFamily = Figtree, fontSize = 17.sp)
        events?.forEach { event ->
            val on = event.begin <= now
            val set = event.id in added
            EntryRow(
                event.title,
                if (on) "On now, ends ${TimeRules.format(event.end)}" else span(event.begin, event.end),
                if (set) "Added" else if (on) "Until ${TimeRules.format(minOf(event.end, now + TimeRules.MAX_LENGTH))}" else "Add",
                primary = on && !set,
            ) { onToggle(event) }
        }
    }
}

@Composable
fun UpcomingSheet(sessions: List<Session>, onRemove: (Session) -> Unit, onClose: () -> Unit) {
    Panel("Upcoming", "Your phone switches by itself at these times", onClose) {
        if (sessions.isEmpty()) {
            Text("Nothing planned. Pick a later start time, or add a calendar event.", color = Ink, fontFamily = Figtree, fontSize = 17.sp)
        }
        sessions.forEach { session ->
            val kind = if (session.mode == Mode.SILENT) "Silent" else "Vibrate"
            EntryRow(
                span(session.start, session.end),
                if (session.label.isEmpty()) kind else "$kind, ${session.label}",
                "Remove",
            ) { onRemove(session) }
        }
    }
}

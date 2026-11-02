package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.service.*

class TelegramOperatorHandler(
    private val pointService: ServicePointService, private val progression: QueueProgressionService,
    private val ticketService: TicketService, private val send: (Long, String, Keyboard?) -> Unit
) {
    fun handleMsg(cid: Long, txt: String) = when {
        txt.startsWith("/create") -> handleCreate(cid, txt)
        txt == "/my_desk" || txt == "/desk" -> handleConsole(cid)
        else -> Unit
    }

    private fun handleCreate(cid: Long, txt: String) {
        val args = txt.removePrefix("/create_desk").removePrefix("/create").trim()
        if (args.isBlank()) return send(cid, "Usage: /create_desk <name> [minutes]\nExample: /create_desk Consultation 15", null)
        if (pointService.getByOwnerId(cid) != null) return send(cid, "⚠️ You already own a desk. Delete it first via /my_desk.", null)
        val parts = args.split(" "); val dur = parts.last().toLongOrNull()
        val name = if (dur != null && parts.size > 1) parts.dropLast(1).joinToString(" ") else args
        val desk = pointService.register(name, dur ?: 15L, cid)
        send(cid, "🎉 Desk '${desk.name}' created! (${desk.slotDurationMinutes}m slots)", TelegramKeyboardFactory.operatorConsole(desk.id))
    }

    private fun handleConsole(cid: Long) = pointService.getByOwnerId(cid)?.let {
        send(cid, "🛠 Console: ${it.name} (${it.slotDurationMinutes}m)\nHours: ${it.openingTime} - ${it.closingTime}", TelegramKeyboardFactory.operatorConsole(it.id))
    } ?: send(cid, "ℹ️ You don't have a desk. Create one with /create_desk <name> [min]!", null)

    fun handleCb(cid: Long, d: String) = when {
        d.startsWith("op_call_") -> when (val res = progression.callNext(d.removePrefix("op_call_"))) {
            is CallResult.Success -> send(cid, "📢 Called #${res.ticket.number} (${res.ticket.clientName})", null)
            is CallResult.TooEarly -> send(cid, "⏳ Too early for #${res.ticket.number}. Earliest: ${res.earliestCallTime}", null)
            is CallResult.DeskBusy -> send(cid, "⚠️ Desk is currently busy.", null)
            is CallResult.QueueEmpty -> send(cid, "ℹ️ Queue is empty.", null)
        }
        d.startsWith("op_serve_") -> progression.startServing(d.removePrefix("op_serve_"))?.let { send(cid, "▶️ Serving #${it.number}", null) } ?: send(cid, "⚠️ No called ticket.", null)
        d.startsWith("op_comp_") -> progression.completeServing(d.removePrefix("op_comp_"))?.let { send(cid, "✅ Completed #${it.number}", null) } ?: send(cid, "⚠️ No ticket being served.", null)
        d.startsWith("op_delay_") -> progression.addDelay(d.removePrefix("op_delay_"), 10)?.let { send(cid, "⏱ Added 10m delay.", null) } ?: send(cid, "⚠️ Desk not serving.", null)
        d.startsWith("op_board_") -> d.removePrefix("op_board_").let { id ->
            val q = ticketService.getQueue(id); val s = q.firstOrNull { it.status == TicketStatus.SERVING }?.number ?: "-"
            val c = q.firstOrNull { it.status == TicketStatus.CALLED }?.number ?: "-"; val w = q.filter { it.status == TicketStatus.WAITING }
            send(cid, "📋 Queue Board:\nServing: #$s | Called: #$c | Waiting: ${w.size}", null)
        }
        d.startsWith("op_del_") -> when (pointService.delete(d.removePrefix("op_del_"))) {
            DeletionResult.Success -> send(cid, "🗑 Desk deleted.", null)
            DeletionResult.HasActiveTickets -> send(cid, "❌ Cannot delete: active tickets remain.", null)
            DeletionResult.NotFound -> send(cid, "⚠️ Desk not found.", null)
        }
        else -> Unit
    }
}

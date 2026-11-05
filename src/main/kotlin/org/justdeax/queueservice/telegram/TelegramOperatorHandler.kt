package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.service.*

class TelegramOperatorHandler(
    private val deskService: DeskService, private val progression: QueueProgressionService,
    private val ticketService: TicketService, private val send: (Long, String, Keyboard?) -> Unit
) {
    private val usage = "Usage: /create_desk <name> [opening hour - closing hour] [slot duration in minutes] [max wait time in minutes]\nExample: /create_desk Consultation 9:00-18:00 15 20"

    fun handleMsg(cid: Long, txt: String) = when {
        txt.startsWith("/create") -> handleCreate(cid, txt.removePrefix("/create_desk").removePrefix("/create").trim())
        txt == "/my_desk" || txt == "/desk" -> showConsole(cid)
        txt == "/admin_delete_all" -> { deskService.deleteAll(); ticketService.deleteAll(); send(cid, "🗑 All data has been deleted from the server.", null) }
        else -> Unit
    }

    private fun handleCreate(cid: Long, raw: String) {
        val parsed = TelegramDeskParser.parse(raw) ?: return send(cid, usage, null)
        if (deskService.getByOwnerId(cid) != null) return send(cid, "⚠️ You already own a desk. Use /desk to manage or delete it.", null)
        val d = deskService.register(parsed.name, parsed.slotDur, cid, parsed.open, parsed.close, parsed.maxWait)
        sendDeskConsole(cid, d)
    }

    private fun showConsole(cid: Long) = deskService.getByOwnerId(cid)?.let { sendDeskConsole(cid, it) } ?: send(cid, "ℹ️ You do not own a desk yet. Create one with /create_desk!", null)

    private fun sendDeskConsole(cid: Long, d: Desk) = send(cid, "Desk control panel: \"${d.name}\"\n| Working hours: ${d.openingTime} – ${d.closingTime}\n| Slot duration: ${d.slotDurationMinutes} min\n| Max wait time: ${d.maxWaitTimeMinutes} min", TelegramKeyboardFactory.operatorConsole(d.id))

    fun handleCb(cid: Long, d: String) = when {
        d.startsWith("op_call_") -> send(cid, when (val res = progression.callNext(d.removePrefix("op_call_"))) {
            is CallResult.Success -> "📢 Called #${res.ticket.number} (${res.ticket.clientName})"
            is CallResult.DeskBusy -> "⚠️ Desk is currently busy."; else -> "ℹ️ Queue is empty."
        }, null)
        d.startsWith("op_serve_") -> progression.startServing(d.removePrefix("op_serve_"))?.let { send(cid, "▶️ Serving #${it.number}", null) } ?: send(cid, "⚠️ No called ticket.", null)
        d.startsWith("op_end_") || d.startsWith("op_comp_") -> (progression.completeServing(d.removePrefix("op_end_").removePrefix("op_comp_")))?.let { send(cid, "⏹ Completed serving #${it.number}", null) } ?: send(cid, "⚠️ No ticket being served.", null)
        d.startsWith("op_delay_") -> progression.addDelay(d.removePrefix("op_delay_"), 10)?.let { send(cid, "⏱ Added 10m delay.", null) } ?: send(cid, "⚠️ Desk not serving.", null)
        d.startsWith("op_board_") -> d.removePrefix("op_board_").let { send(cid, TelegramQueueBoardFormatter.format(deskService.getById(it)?.name ?: it, ticketService.getQueue(it)), null) }
        d.startsWith("op_del_") -> (deskService.getById(d.removePrefix("op_del_").trim()) ?: deskService.getByOwnerId(cid))?.let { target ->
            send(cid, when (deskService.delete(target.id)) {
                DeletionResult.Success -> "🗑 Desk '${target.name}' deleted."
                DeletionResult.HasActiveTickets -> "❌ Cannot delete: active tickets remain in queue."
                else -> "⚠️ Desk not found."
            }, null)
        } ?: send(cid, "⚠️ Desk not found.", null)
        else -> Unit
    }
}

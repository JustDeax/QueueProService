package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.Ticket
import org.justdeax.queueservice.repository.ServicePointRepository
import java.util.concurrent.*

class QueueSupervisor(
    private val pointService: ServicePointService,
    private val progressionService: QueueProgressionService,
    private val timeoutMinutes: Long = 10,
    private val period: Long = 10,
    private val unit: TimeUnit = TimeUnit.SECONDS,
    private val initialDelay: Long = period,
    private val clock: AppClock = SystemClock
) {
    constructor(repo: ServicePointRepository, prog: QueueProgressionService, timeout: Long = 10, per: Long = 10, u: TimeUnit = TimeUnit.SECONDS, init: Long = per, clk: AppClock = SystemClock) :
        this(ServicePointService(repo), prog, timeout, per, u, init, clk)

    private var executor: ScheduledExecutorService? = null
    val isRunning: Boolean get() = executor?.let { !it.isShutdown } ?: false

    @Synchronized fun start() {
        if (executor != null && !executor!!.isShutdown) return
        val ex = Executors.newSingleThreadScheduledExecutor { Thread(it).apply { isDaemon = true; name = "queue-supervisor" } }
        executor = ex
        ex.scheduleWithFixedDelay(::checkTimeouts, initialDelay, period, unit)
    }

    @Synchronized fun stop() {
        executor?.shutdownNow()
        executor = null
    }

    fun checkTimeouts(): List<Ticket> = runCatching {
        pointService.getAll().flatMap { progressionService.processTimeouts(it.id, timeoutMinutes) }
    }.getOrDefault(emptyList())
}

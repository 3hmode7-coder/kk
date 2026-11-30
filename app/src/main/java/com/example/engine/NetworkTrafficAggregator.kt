package com.example.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class TrafficTimeWindow(
    val tagSuffix: String,
    val label: String,
    val windowMs: Long,
    val bucketCount: Int
) {
    LIVE_30S("30s", "30s", 30_000L, 15),
    LIVE_1M("1m", "1m", 60_000L, 20),
    LIVE_5M("5m", "5m", 300_000L, 20);

    val bucketDurationMs: Long
        get() = windowMs / bucketCount
}

data class TrafficDataPoint(
    val bucketStartMs: Long,
    val bucketEndMs: Long,
    val label: String,
    val outgoingBytes: Long,
    val incomingBytes: Long,
    val requestCount: Int
)

data class TrafficSeriesSnapshot(
    val points: List<TrafficDataPoint>,
    val totalOutgoingBytes: Long,
    val totalIncomingBytes: Long,
    val peakBytes: Long,
    val latestOutgoingBytes: Long,
    val latestIncomingBytes: Long,
    val totalRequests: Int,
    val window: TrafficTimeWindow
)

/**
 * Single-pass real-time aggregator that transforms captured [NetworkRequestLog] records
 * into evenly spaced outgoing (TX) and incoming (RX) byte-volume time-series buckets.
 */
object NetworkTrafficAggregator {

    fun estimateOutgoingBytes(log: NetworkRequestLog): Long {
        val requestLineBytes = (log.method.length + log.path.length + 12).toLong()
        var headerBytes = 0L
        var hasHostHeader = false
        var contentLengthHeader: Long? = null

        for ((key, value) in log.requestHeaders) {
            headerBytes += (key.length + value.length + 4).toLong()
            if (key.equals("Host", ignoreCase = true)) {
                hasHostHeader = true
            } else if (key.equals("Content-Length", ignoreCase = true)) {
                contentLengthHeader = value.trim().toLongOrNull()
            }
        }
        if (!hasHostHeader && log.host.isNotBlank()) {
            headerBytes += (log.host.length + 8).toLong()
        }

        val bodyBytes = contentLengthHeader?.coerceAtLeast(0L)
            ?: log.requestBodyPreview.toByteArray(Charsets.UTF_8).size.toLong()

        return (requestLineBytes + headerBytes + bodyBytes).coerceAtLeast(0L)
    }

    fun estimateIncomingBytes(log: NetworkRequestLog): Long {
        if (log.isBlocked) return 0L

        var headerBytes = 0L
        var contentLengthHeader: Long? = null
        for ((key, value) in log.responseHeaders) {
            headerBytes += (key.length + value.length + 4).toLong()
            if (key.equals("Content-Length", ignoreCase = true)) {
                contentLengthHeader = value.trim().toLongOrNull()
            }
        }

        val reportedSize = log.sizeBytes?.takeIf { it > 0L }
        val previewBytes = log.responseBodyPreview.toByteArray(Charsets.UTF_8).size.toLong()
        val bodyBytes = reportedSize
            ?: contentLengthHeader?.coerceAtLeast(0L)
            ?: previewBytes

        return (bodyBytes + headerBytes).coerceAtLeast(0L)
    }

    fun aggregate(
        logs: List<NetworkRequestLog>,
        nowMs: Long,
        window: TrafficTimeWindow
    ): TrafficSeriesSnapshot {
        val bucketCount = window.bucketCount
        val bucketMs = window.bucketDurationMs.coerceAtLeast(1L)
        val windowStartMs = nowMs - window.windowMs

        val outgoingBuckets = LongArray(bucketCount)
        val incomingBuckets = LongArray(bucketCount)
        val requestCounts = IntArray(bucketCount)

        var totalOutgoing = 0L
        var totalIncoming = 0L
        var totalRequests = 0

        for (log in logs) {
            val ts = log.timestamp
            if (ts < windowStartMs || ts > nowMs + bucketMs) continue
            val rawIndex = ((ts - windowStartMs) / bucketMs).toInt()
            val idx = rawIndex.coerceIn(0, bucketCount - 1)

            val outBytes = estimateOutgoingBytes(log)
            val inBytes = estimateIncomingBytes(log)

            outgoingBuckets[idx] += outBytes
            incomingBuckets[idx] += inBytes
            requestCounts[idx] += 1

            totalOutgoing += outBytes
            totalIncoming += inBytes
            totalRequests += 1
        }

        val labelFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
        val points = ArrayList<TrafficDataPoint>(bucketCount)
        var peak = 0L
        for (i in 0 until bucketCount) {
            val start = windowStartMs + i * bucketMs
            val end = start + bucketMs
            val outVal = outgoingBuckets[i]
            val inVal = incomingBuckets[i]
            peak = max(peak, max(outVal, inVal))
            points.add(
                TrafficDataPoint(
                    bucketStartMs = start,
                    bucketEndMs = end,
                    label = labelFormatter.format(Date(end)),
                    outgoingBytes = outVal,
                    incomingBytes = inVal,
                    requestCount = requestCounts[i]
                )
            )
        }

        return TrafficSeriesSnapshot(
            points = points,
            totalOutgoingBytes = totalOutgoing,
            totalIncomingBytes = totalIncoming,
            peakBytes = peak,
            latestOutgoingBytes = outgoingBuckets.lastOrNull() ?: 0L,
            latestIncomingBytes = incomingBuckets.lastOrNull() ?: 0L,
            totalRequests = totalRequests,
            window = window
        )
    }

    fun formatCompactBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        }
    }
}

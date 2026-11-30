package com.example.engine

import java.util.Locale

data class SiteConnectionGroup(
    val host: String,
    val requests: List<NetworkRequestLog>,
    val totalBytes: Long,
    val errorCount: Int,
    val blockedCount: Int,
    val avgDurationMs: Long?,
    val typeBreakdown: Map<String, Int>,
    val latestTimestamp: Long
)

data class NetworkPartitionSummary(
    val filtered: List<NetworkRequestLog>,
    val siteGroups: List<SiteConnectionGroup>,
    val blockedCount: Int,
    val errorCount: Int,
    val totalBytes: Long
)

/**
 * Single-pass O(N) network log filter and website/domain partitioner designed to minimize
 * allocations and keep LazyColumn recompositions fast even with hundreds of captured requests.
 */
object NetworkPartitioner {

    fun partitionByWebsite(
        logs: List<NetworkRequestLog>,
        filter: NetworkFilter = NetworkFilter.ALL,
        searchQuery: String = ""
    ): NetworkPartitionSummary {
        if (logs.isEmpty()) {
            return NetworkPartitionSummary(
                filtered = emptyList(),
                siteGroups = emptyList(),
                blockedCount = 0,
                errorCount = 0,
                totalBytes = 0L
            )
        }

        val query = searchQuery.trim().lowercase(Locale.US)
        val hasQuery = query.isNotEmpty()
        val filteredList = ArrayList<NetworkRequestLog>(logs.size)
        val hostBuckets = LinkedHashMap<String, MutableGroupAccumulator>()

        var totalBlocked = 0
        var totalErrors = 0
        var totalBytesAll = 0L

        for (i in logs.indices) {
            val log = logs[i]
            if (log.isBlocked) totalBlocked++
            val isErr = (log.statusCode ?: 0) >= 400 || log.probeError != null
            if (isErr) totalErrors++
            val bytes = log.sizeBytes ?: 0L
            if (bytes > 0L) totalBytesAll += bytes

            val matchesFilter = when (filter) {
                NetworkFilter.ALL -> true
                NetworkFilter.XHR_FETCH -> log.resourceType == "XHR/Fetch"
                NetworkFilter.SCRIPT -> log.resourceType == "Script"
                NetworkFilter.STYLE -> log.resourceType == "Stylesheet"
                NetworkFilter.IMAGE -> log.resourceType == "Image"
                NetworkFilter.BLOCKED -> log.isBlocked
                NetworkFilter.ERRORS -> isErr
            }
            if (!matchesFilter) continue

            if (hasQuery) {
                val matched = log.url.contains(query, ignoreCase = true) ||
                    log.host.contains(query, ignoreCase = true) ||
                    log.method.contains(query, ignoreCase = true)
                if (!matched) continue
            }

            filteredList.add(log)
            val normalizedHost = log.host.ifBlank { "unknown" }.lowercase(Locale.US)
            val acc = hostBuckets.getOrPut(normalizedHost) { MutableGroupAccumulator(normalizedHost) }
            acc.add(log, isErr, bytes)
        }

        val groups = ArrayList<SiteConnectionGroup>(hostBuckets.size)
        for (acc in hostBuckets.values) {
            groups.add(acc.build())
        }
        groups.sortWith(
            compareByDescending<SiteConnectionGroup> { it.requests.size }
                .thenByDescending { it.latestTimestamp }
        )

        return NetworkPartitionSummary(
            filtered = filteredList,
            siteGroups = groups,
            blockedCount = totalBlocked,
            errorCount = totalErrors,
            totalBytes = totalBytesAll
        )
    }

    fun partitionLogsByWebsite(logs: List<NetworkRequestLog>): List<SiteConnectionGroup> {
        if (logs.isEmpty()) return emptyList()
        val hostBuckets = LinkedHashMap<String, MutableGroupAccumulator>()
        for (i in logs.indices) {
            val log = logs[i]
            val normalizedHost = log.host.ifBlank { "unknown" }.lowercase(Locale.US)
            val isErr = (log.statusCode ?: 0) >= 400 || log.probeError != null
            val bytes = log.sizeBytes ?: 0L
            val acc = hostBuckets.getOrPut(normalizedHost) { MutableGroupAccumulator(normalizedHost) }
            acc.add(log, isErr, bytes)
        }
        val groups = ArrayList<SiteConnectionGroup>(hostBuckets.size)
        for (acc in hostBuckets.values) {
            groups.add(acc.build())
        }
        groups.sortWith(
            compareByDescending<SiteConnectionGroup> { it.requests.size }
                .thenByDescending { it.latestTimestamp }
        )
        return groups
    }

    private class MutableGroupAccumulator(private val host: String) {
        private val items = ArrayList<NetworkRequestLog>()
        private val types = LinkedHashMap<String, Int>()
        private var bytesTotal = 0L
        private var errorTotal = 0
        private var blockedTotal = 0
        private var durationSum = 0L
        private var durationCount = 0
        private var latestTs = 0L

        fun add(log: NetworkRequestLog, isError: Boolean, bytes: Long) {
            items.add(log)
            if (bytes > 0L) bytesTotal += bytes
            if (isError) errorTotal++
            if (log.isBlocked) blockedTotal++
            val dur = log.durationMs
            if (dur != null && dur >= 0L) {
                durationSum += dur
                durationCount++
            }
            if (log.timestamp > latestTs) latestTs = log.timestamp
            val typeKey = when (log.resourceType) {
                "XHR/Fetch" -> "XHR"
                "Script" -> "JS"
                "Stylesheet" -> "CSS"
                "Document" -> "HTML"
                "Image" -> "IMG"
                else -> "Other"
            }
            types[typeKey] = (types[typeKey] ?: 0) + 1
        }

        fun build(): SiteConnectionGroup = SiteConnectionGroup(
            host = host,
            requests = items,
            totalBytes = bytesTotal,
            errorCount = errorTotal,
            blockedCount = blockedTotal,
            avgDurationMs = if (durationCount > 0) durationSum / durationCount else null,
            typeBreakdown = types,
            latestTimestamp = latestTs
        )
    }
}

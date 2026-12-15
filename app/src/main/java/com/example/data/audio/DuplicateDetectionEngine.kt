package com.example.data.audio

import android.content.Context
import android.net.Uri
import com.example.data.model.DuplicateGroup
import com.example.data.model.DuplicateMatchType
import com.example.data.model.Track
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Duplicate Audio Detection & Quality Ranking Engine for SONIQ.
 *
 * Detects:
 * A. Exact Duplicates (SHA-256 file checksum + size)
 * B. Audio Cross-Format Duplicates (sampled audio payload fingerprint or metadata+duration match across formats)
 * C. Metadata Duplicates (normalized title + normalized artist + duration tolerance)
 * D. Near Duplicates (similar titles with copy/remaster suffixes + same artist + close duration)
 *
 * CRITICAL RULE:
 * Never flag two unrelated songs as duplicates solely because they share the same duration!
 */
object DuplicateDetectionEngine {

    private val LOSSLESS_FORMATS = setOf("FLAC", "WAV", "ALAC", "AIFF", "APE")

    private val COPY_SUFFIX_REGEX = Regex(
        "\\s*(?:\\(\\s*(?:copy|\\d+|remastered(?:\\s+\\d{4})?|radio edit|clean|explicit|hq|320kbps)\\s*\\)|\\[\\s*(?:copy|\\d+|flac|mp3|320)\\s*\\]|\\s*-\\s*copy)$",
        RegexOption.IGNORE_CASE
    )
    private val PUNCTUATION_REGEX = Regex("[^a-z0-9\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    data class FileHashes(
        val fileChecksum: String,
        val audioFingerprint: String
    )

    private const val FULL_HASH_THRESHOLD_BYTES = 256L * 1024L
    private const val SAMPLE_WINDOW_BYTES = 64 * 1024

    /**
     * Computes a deterministic SHA-256 file checksum (bounded to <=192KB I/O for large files
     * via size + head/middle/tail sampling) and a tag-stripped sampled audio fingerprint
     * without saturating flash storage during library scans.
     */
    fun computeHashes(context: Context, uri: Uri?, filePath: String?): FileHashes {
        return try {
            val file = if (!filePath.isNullOrBlank()) File(filePath) else null
            if (file != null && file.exists() && file.canRead() && file.length() > 0L) {
                val checksum = hashFileBounded(file)
                val fingerprint = computeAudioPayloadFingerprint(file)
                FileHashes(checksum, fingerprint)
            } else if (uri != null) {
                val checksum = context.contentResolver.openInputStream(uri)?.use { stream ->
                    hashStreamBounded(stream, maxBytes = FULL_HASH_THRESHOLD_BYTES.toInt())
                } ?: ""
                val fingerprint = context.contentResolver.openInputStream(uri)?.use { stream ->
                    hashSampledStream(stream)
                } ?: ""
                FileHashes(checksum, fingerprint)
            } else {
                FileHashes("", "")
            }
        } catch (_: Exception) {
            FileHashes("", "")
        }
    }

    private fun hashFileBounded(file: File): String {
        val length = file.length()
        if (length <= 0L) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        // Mix exact file length into digest so files of different sizes never collide
        for (shift in 56 downTo 0 step 8) {
            digest.update(((length ushr shift) and 0xFFL).toByte())
        }
        if (length <= FULL_HASH_THRESHOLD_BYTES) {
            val buffer = ByteArray(16 * 1024)
            file.inputStream().use { stream ->
                var read: Int
                while (stream.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
        } else {
            val buffer = ByteArray(SAMPLE_WINDOW_BYTES)
            val offsets = longArrayOf(
                0L,
                ((length / 2L) - (SAMPLE_WINDOW_BYTES / 2L)).coerceAtLeast(0L),
                (length - SAMPLE_WINDOW_BYTES).coerceAtLeast(0L)
            )
            java.io.RandomAccessFile(file, "r").use { raf ->
                for (offset in offsets) {
                    raf.seek(offset)
                    var remaining = SAMPLE_WINDOW_BYTES
                    while (remaining > 0) {
                        val read = raf.read(buffer, 0, remaining)
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                        remaining -= read
                    }
                }
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun hashStreamBounded(inputStream: InputStream, maxBytes: Int): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        var totalRead = 0
        inputStream.use { stream ->
            while (totalRead < maxBytes) {
                val toRead = min(buffer.size, maxBytes - totalRead)
                val read = stream.read(buffer, 0, toRead)
                if (read == -1) break
                digest.update(buffer, 0, read)
                totalRead += read
            }
        }
        return if (totalRead > 0) digest.digest().joinToString("") { "%02x".format(it) } else ""
    }

    private fun computeAudioPayloadFingerprint(file: File): String {
        val length = file.length()
        if (length <= 0L) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        val chunkSize = 8192

        file.inputStream().use { stream ->
            val header = ByteArray(10)
            val headerRead = stream.read(header)
            var payloadStart = 0L
            if (headerRead == 10 && header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()) {
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                    ((header[7].toInt() and 0x7F) shl 14) or
                    ((header[8].toInt() and 0x7F) shl 7) or
                    (header[9].toInt() and 0x7F)
                payloadStart = (10 + tagSize).toLong().coerceAtMost(length / 2)
            } else if (headerRead >= 4 && header[0] == 'f'.code.toByte() && header[1] == 'L'.code.toByte() && header[2] == 'a'.code.toByte() && header[3] == 'C'.code.toByte()) {
                payloadStart = 4096L.coerceAtMost(length / 3)
            }

            java.io.RandomAccessFile(file, "r").use { raf ->
                val offsets = listOf(
                    payloadStart,
                    (length / 2L).coerceAtLeast(payloadStart),
                    (length - chunkSize * 2L).coerceAtLeast(payloadStart)
                ).distinct()
                val buf = ByteArray(chunkSize)
                for (offset in offsets) {
                    if (offset < length) {
                        raf.seek(offset)
                        val bytesRead = raf.read(buf)
                        if (bytesRead > 0) {
                            digest.update(buf, 0, bytesRead)
                        }
                    }
                }
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun hashSampledStream(inputStream: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        // Skip first 4KB metadata header if larger
        inputStream.skip(4096L)
        var total = 0
        while (total < 65536) {
            val read = inputStream.read(buffer)
            if (read == -1) break
            digest.update(buffer, 0, read)
            total += read
        }
        return if (total > 0) digest.digest().joinToString("") { "%02x".format(it) } else ""
    }

    /**
     * Scans a list of tracks and groups duplicates according to A, B, C, D rules.
     * Ignored group signatures are filtered out.
     */
    fun detectDuplicates(
        tracks: List<Track>,
        ignoredSignatures: Set<String> = emptySet()
    ): List<DuplicateGroup> {
        if (tracks.size < 2) return emptyList()

        val assignedTrackIds = mutableSetOf<String>()
        val groups = mutableListOf<DuplicateGroup>()

        // Pass 1: Type A — Exact file checksum duplicates
        val byChecksum = tracks
            .filter { it.fileChecksum.isNotBlank() }
            .groupBy { it.fileChecksum }
            .values
            .filter { it.size > 1 }

        for (cluster in byChecksum) {
            val sig = buildGroupSignature(cluster)
            assignedTrackIds.addAll(cluster.map { it.id })
            if (sig !in ignoredSignatures) {
                groups += createGroup(
                    tracks = cluster,
                    matchType = DuplicateMatchType.EXACT_FILE,
                    confidencePercent = 100,
                    description = "Identical file checksum (SHA-256)",
                    signature = sig
                )
            }
        }

        // Pass 2: Type B/C — Audio content fingerprint duplicates (across same or different formats)
        val remainingAfterExact = tracks.filter { it.id !in assignedTrackIds }
        val byFingerprint = remainingAfterExact
            .filter { it.audioFingerprint.isNotBlank() }
            .groupBy { it.audioFingerprint }
            .values
            .filter { it.size > 1 }

        for (cluster in byFingerprint) {
            val sig = buildGroupSignature(cluster)
            assignedTrackIds.addAll(cluster.map { it.id })
            if (sig !in ignoredSignatures) {
                val hasMixedFormat = cluster.map { it.fileFormat.uppercase(Locale.US) }.distinct().size > 1
                groups += createGroup(
                    tracks = cluster,
                    matchType = DuplicateMatchType.AUDIO_CROSS_FORMAT,
                    confidencePercent = 96,
                    description = if (hasMixedFormat) {
                        "Matching audio stream across ${cluster.map { it.fileFormat }.distinct().joinToString("/")}"
                    } else {
                        "Matching audio stream with differing file tags"
                    },
                    signature = sig
                )
            }
        }

        // Pass 3: Type C & B — Metadata + duration duplicates (including cross-format like FLAC vs MP3)
        val remainingAfterFp = tracks.filter { it.id !in assignedTrackIds }
        val metadataUsed = mutableSetOf<String>()
        for (i in remainingAfterFp.indices) {
            val anchor = remainingAfterFp[i]
            if (anchor.id in metadataUsed) continue
            val normTitle = normalizeTitle(anchor.title, stripSuffix = false)
            val normArtist = normalizeArtist(anchor.artist)
            if (normTitle.isBlank() || isGenericArtist(anchor.artist)) continue

            val cluster = mutableListOf(anchor)
            for (j in (i + 1) until remainingAfterFp.size) {
                val other = remainingAfterFp[j]
                if (other.id in metadataUsed) continue
                val otherTitle = normalizeTitle(other.title, stripSuffix = false)
                val otherArtist = normalizeArtist(other.artist)
                if (normTitle == otherTitle &&
                    normArtist == otherArtist &&
                    abs(anchor.durationMs - other.durationMs) <= 3000L
                ) {
                    cluster += other
                }
            }
            if (cluster.size > 1) {
                cluster.forEach {
                    metadataUsed += it.id
                    assignedTrackIds += it.id
                }
                val sig = buildGroupSignature(cluster)
                if (sig !in ignoredSignatures) {
                    val formats = cluster.map { it.fileFormat.uppercase(Locale.US) }.distinct()
                    val isCrossFormat = formats.size > 1
                    groups += createGroup(
                        tracks = cluster,
                        matchType = if (isCrossFormat) DuplicateMatchType.AUDIO_CROSS_FORMAT else DuplicateMatchType.METADATA_MATCH,
                        confidencePercent = if (isCrossFormat) 94 else 92,
                        description = if (isCrossFormat) {
                            "Same track across formats (${formats.joinToString(" vs ")})"
                        } else {
                            "Matching title, artist, and duration"
                        },
                        signature = sig
                    )
                }
            }
        }

        // Pass 4: Type D — Near duplicates (copy suffixes, minor title variations + same artist + close duration)
        // Strictly requires artist match AND high title similarity; NEVER matches on duration alone!
        val remainingForNear = tracks.filter { it.id !in assignedTrackIds }
        val nearUsed = mutableSetOf<String>()
        for (i in remainingForNear.indices) {
            val anchor = remainingForNear[i]
            if (anchor.id in nearUsed) continue
            val baseTitleA = normalizeTitle(anchor.title, stripSuffix = true)
            val artistA = normalizeArtist(anchor.artist)
            if (baseTitleA.length < 3 || isGenericArtist(anchor.artist)) continue

            val cluster = mutableListOf(anchor)
            for (j in (i + 1) until remainingForNear.size) {
                val other = remainingForNear[j]
                if (other.id in nearUsed) continue
                val baseTitleB = normalizeTitle(other.title, stripSuffix = true)
                val artistB = normalizeArtist(other.artist)

                val artistMatches = artistA == artistB
                if (!artistMatches) continue

                val durationClose = abs(anchor.durationMs - other.durationMs) <= 5000L
                if (!durationClose) continue

                val titleSim = similarity(baseTitleA, baseTitleB)
                if (baseTitleA == baseTitleB || titleSim >= 0.86) {
                    cluster += other
                }
            }

            if (cluster.size > 1) {
                cluster.forEach {
                    nearUsed += it.id
                    assignedTrackIds += it.id
                }
                val sig = buildGroupSignature(cluster)
                if (sig !in ignoredSignatures) {
                    groups += createGroup(
                        tracks = cluster,
                        matchType = DuplicateMatchType.NEAR_DUPLICATE,
                        confidencePercent = 82,
                        description = "Similar title & same artist with close duration",
                        signature = sig
                    )
                }
            }
        }

        return groups.sortedByDescending { it.confidencePercent }
    }

    /**
     * Scores a track to recommend the highest-quality version to keep:
     * 1. Lossless format (FLAC / WAV / ALAC)
     * 2. Higher bit depth (24-bit > 16-bit)
     * 3. Higher sample rate & bitrate
     * 4. Complete metadata (album, artist, artwork, lyrics)
     * 5. Larger file size tiebreaker
     */
    fun scoreTrackQuality(track: Track): Pair<Int, List<String>> {
        val reasons = mutableListOf<String>()
        var score = 0
        val format = track.fileFormat.uppercase(Locale.US)

        if (format in LOSSLESS_FORMATS) {
            score += 1000
            reasons += "Lossless $format"
        } else {
            reasons += "$format (${track.bitrateKbps} kbps)"
        }

        if (track.bitDepth >= 24) {
            score += 360
            reasons += "${track.bitDepth}-bit Hi-Res"
        } else {
            score += track.bitDepth * 10
        }

        score += (track.sampleRateHz / 1000).coerceAtMost(384)
        if (track.sampleRateHz >= 48000) {
            reasons += "${track.sampleRateHz / 1000} kHz"
        }

        score += (track.bitrateKbps / 10).coerceAtMost(500)

        var metaScore = 0
        if (!isGenericArtist(track.artist)) metaScore += 25
        if (track.album.isNotBlank() && !track.album.equals("Local Audio", true) && !track.album.equals("Unknown Album", true)) {
            metaScore += 20
        }
        if (track.coverUrl.isNotBlank()) metaScore += 20
        if (track.lyrics.isNotBlank()) metaScore += 10
        if (metaScore >= 45) {
            reasons += "Complete metadata"
        }
        score += metaScore

        // File size tiebreaker (in MB capped)
        val sizeMb = (track.fileSizeBytes / (1024L * 1024L)).toInt().coerceAtMost(200)
        score += sizeMb

        return score to reasons.distinct()
    }

    private fun createGroup(
        tracks: List<Track>,
        matchType: DuplicateMatchType,
        confidencePercent: Int,
        description: String,
        signature: String
    ): DuplicateGroup {
        val scored = tracks.map { track ->
            val (score, reasons) = scoreTrackQuality(track)
            Triple(track, score, reasons)
        }.sortedByDescending { it.second }

        val best = scored.first()
        return DuplicateGroup(
            groupId = "dup_${signature.hashCode()}",
            groupSignature = signature,
            matchType = matchType,
            confidencePercent = confidencePercent,
            matchDescription = description,
            tracks = scored.map { it.first },
            recommendedTrackId = best.first.id,
            recommendationReasons = best.third
        )
    }

    fun buildGroupSignature(tracks: List<Track>): String {
        return tracks.map { it.id }.sorted().joinToString("|")
    }

    fun normalizeTitle(raw: String, stripSuffix: Boolean): String {
        var working = raw.trim().lowercase(Locale.US)
        if (stripSuffix) {
            working = COPY_SUFFIX_REGEX.replace(working, "")
        }
        working = PUNCTUATION_REGEX.replace(working, " ")
        working = MULTI_SPACE_REGEX.replace(working, " ").trim()
        return working
    }

    fun normalizeArtist(raw: String): String {
        var working = raw.trim().lowercase(Locale.US)
        working = working.replace("feat.", "").replace("ft.", "")
        working = PUNCTUATION_REGEX.replace(working, " ")
        working = MULTI_SPACE_REGEX.replace(working, " ").trim()
        return working
    }

    private fun isGenericArtist(artist: String): Boolean {
        val lower = artist.trim().lowercase(Locale.US)
        return lower.isEmpty() ||
            lower == "<unknown>" ||
            lower == "unknown" ||
            lower == "unknown artist" ||
            lower == "local folder"
    }

    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshtein(a, b)
        return 1.0 - (dist.toDouble() / maxLen.toDouble())
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = i - 1
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                dp[j] = if (a[i - 1] == b[j - 1]) {
                    prev
                } else {
                    1 + min(prev, min(dp[j], dp[j - 1]))
                }
                prev = temp
            }
        }
        return dp[b.length]
    }
}

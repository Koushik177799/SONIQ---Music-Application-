package com.example.data.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.model.LyricWord
import com.example.data.model.LyricsLine
import java.io.File

object LocalLyricsParser {

    /**
     * Parse standard and enhanced LRC formatted lyrics.
     * Supports line-level timestamps: [mm:ss.xx] or [mm:ss.xxx]
     * Supports word-level karaoke timestamps: <mm:ss.xx> word
     */
    fun parseLrc(lrcContent: String): List<LyricsLine> {
        if (lrcContent.isBlank()) return emptyList()
        val lines = mutableListOf<LyricsLine>()
        val lineRegex = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})\](.*)""")
        val wordRegex = Regex("""<(\d{2}):(\d{2})\.(\d{2,3})>([^<]*)""")

        for (rawLine in lrcContent.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank() || trimmed.startsWith("[ti:") || trimmed.startsWith("[ar:") ||
                trimmed.startsWith("[al:") || trimmed.startsWith("[by:") || trimmed.startsWith("[offset:")
            ) {
                continue
            }

            val match = lineRegex.find(trimmed)
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val msPart = match.groupValues[3]
                val ms = if (msPart.length == 2) (msPart.toLongOrNull() ?: 0L) * 10 else msPart.toLongOrNull() ?: 0L
                val timestamp = (min * 60 + sec) * 1000 + ms
                val textWithWords = match.groupValues[4].trim()

                // Check for word-level timestamps inside the line
                val wordMatches = wordRegex.findAll(textWithWords).toList()
                val parsedWords = if (wordMatches.isNotEmpty()) {
                    wordMatches.mapIndexed { index, wm ->
                        val wMin = wm.groupValues[1].toLongOrNull() ?: 0L
                        val wSec = wm.groupValues[2].toLongOrNull() ?: 0L
                        val wMsPart = wm.groupValues[3]
                        val wMs = if (wMsPart.length == 2) (wMsPart.toLongOrNull() ?: 0L) * 10 else wMsPart.toLongOrNull() ?: 0L
                        val wTimestamp = (wMin * 60 + wSec) * 1000 + wMs
                        val wText = wm.groupValues[4].trim()

                        val nextWTimestamp = if (index + 1 < wordMatches.size) {
                            val nextWm = wordMatches[index + 1]
                            val nMin = nextWm.groupValues[1].toLongOrNull() ?: 0L
                            val nSec = nextWm.groupValues[2].toLongOrNull() ?: 0L
                            val nMsPart = nextWm.groupValues[3]
                            val nMs = if (nMsPart.length == 2) (nMsPart.toLongOrNull() ?: 0L) * 10 else nMsPart.toLongOrNull() ?: 0L
                            (nMin * 60 + nSec) * 1000 + nMs
                        } else {
                            wTimestamp + 500L
                        }

                        LyricWord(
                            word = wText,
                            startOffsetMs = (wTimestamp - timestamp).coerceAtLeast(0L),
                            durationMs = (nextWTimestamp - wTimestamp).coerceAtLeast(100L)
                        )
                    }
                } else {
                    null
                }

                val cleanText = if (wordMatches.isNotEmpty()) {
                    wordMatches.joinToString(" ") { it.groupValues[4].trim() }
                } else {
                    textWithWords
                }

                if (cleanText.isNotBlank()) {
                    lines.add(
                        LyricsLine(
                            timestampMs = timestamp,
                            text = cleanText,
                            words = parsedWords
                        )
                    )
                }
            } else if (trimmed.isNotBlank()) {
                // Non-timestamped plain line
                lines.add(LyricsLine(timestampMs = 0L, text = trimmed))
            }
        }

        return lines.sortedBy { it.timestampMs }
    }

    /**
     * Extracts embedded lyrics from the audio file metadata (ID3 / Vorbis).
     */
    fun extractEmbeddedLyrics(context: Context, audioUri: Uri, filePath: String?): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            if (filePath != null && File(filePath).exists()) {
                retriever.setDataSource(filePath)
            } else {
                retriever.setDataSource(context, audioUri)
            }
            // Android MediaMetadataRetriever supports METADATA_KEY_LYRICS (API 36 / internal key 36)
            // On older platforms, METADATA_KEY_COMPILATION / custom tags or empty
            val lyrics = try {
                retriever.extractMetadata(36)
            } catch (_: Exception) {
                null
            }
            lyrics?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    /**
     * Search for a companion .lrc file in the same directory as the local audio file.
     * E.g., /storage/emulated/0/Music/Song.mp3 -> /storage/emulated/0/Music/Song.lrc
     */
    fun findCompanionLrcFile(audioFilePath: String?): String? {
        if (audioFilePath == null) return null
        return try {
            val audioFile = File(audioFilePath)
            if (!audioFile.exists()) return null
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile ?: return null

            val lrcFile = File(parent, "$baseName.lrc")
            if (lrcFile.exists() && lrcFile.canRead()) {
                return lrcFile.readText()
            }

            // Case-insensitive check
            val altLrc = parent.listFiles { file ->
                file.isFile && file.extension.equals("lrc", ignoreCase = true) &&
                        file.nameWithoutExtension.equals(baseName, ignoreCase = true)
            }?.firstOrNull()

            altLrc?.readText()
        } catch (_: Exception) {
            null
        }
    }
}

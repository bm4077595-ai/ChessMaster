package com.chessmaster.ui.game

import android.app.Application
import com.chessmaster.engine.ChessEngine
import com.chessmaster.engine.EngineResult
import com.chessmaster.engine.Evaluation
import com.chessmaster.engine.SearchLimits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Runs the official Stockfish Android executable through the UCI protocol.
 * The engine is bundled for ARM64; callers may fall back to LocalChessAi on unsupported devices.
 */
internal class StockfishEngine(private val application: Application) : ChessEngine {
    private val engineMutex = Mutex()
    private var process: Process? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null

    override suspend fun start() = engineMutex.withLock { withContext(Dispatchers.IO) {
        if (process?.isAlive == true) return@withContext
        val executable = File(application.applicationInfo.nativeLibraryDir, "libstockfish.so")
        check(executable.isFile) { "Stockfish binary is not installed for this device." }
        check(executable.canExecute() || executable.setExecutable(true)) { "Stockfish binary is not executable." }

        val started = ProcessBuilder(executable.absolutePath)
            .directory(application.filesDir)
            .redirectErrorStream(true)
            .start()
        process = started
        reader = BufferedReader(InputStreamReader(started.inputStream))
        writer = BufferedWriter(OutputStreamWriter(started.outputStream))

        send("uci")
        readUntil("uciok")
        send("setoption name Threads value 2")
        send("setoption name Hash value 32")
        send("isready")
        readUntil("readyok")
    } }

    suspend fun setStrength(elo: Int) = engineMutex.withLock { withContext(Dispatchers.IO) {
        check(process?.isAlive == true) { "Stockfish has not started." }
        send("setoption name UCI_LimitStrength value true")
        send("setoption name UCI_Elo value ${elo.coerceIn(132, 2500)}")
        send("isready")
        readUntil("readyok")
    } }

    override suspend fun search(fen: String, limits: SearchLimits): EngineResult =
        engineMutex.withLock { withContext(Dispatchers.IO) { searchLocked(fen, limits) } }

    suspend fun searchAtStrength(fen: String, limits: SearchLimits, elo: Int): EngineResult =
        engineMutex.withLock { withContext(Dispatchers.IO) {
            check(process?.isAlive == true) { "Stockfish has not started." }
            send("setoption name UCI_LimitStrength value true")
            send("setoption name UCI_Elo value ${elo.coerceIn(132, 2500)}")
            send("isready")
            readUntil("readyok")
            searchLocked(fen, limits)
        } }

    private fun searchLocked(fen: String, limits: SearchLimits): EngineResult {
        check(process?.isAlive == true) { "Stockfish has not started." }
        send("position fen $fen")
        val depth = limits.depth
        val moveTimeMillis = limits.moveTimeMillis
        val go = when {
            depth != null -> "go depth ${depth.coerceIn(1, 30)}"
            moveTimeMillis != null -> "go movetime ${moveTimeMillis.coerceIn(50, 15000)}"
            else -> "go depth 10"
        }
        send(go)

        var evaluation: Evaluation? = null
        var bestMove = ""
        while (true) {
            val line = reader?.readLine() ?: throw IllegalStateException("Stockfish stopped unexpectedly.")
            if (line.startsWith("info ")) evaluation = parseEvaluation(line) ?: evaluation
            if (line.startsWith("bestmove ")) {
                bestMove = line.split(Regex("\\s+")).getOrNull(1).orEmpty()
                break
            }
        }
        return EngineResult(bestMove, evaluation)
    }

    override suspend fun stop() = engineMutex.withLock { withContext(Dispatchers.IO) {
        if (process?.isAlive == true) send("stop")
    } }

    override fun close() {
        runCatching {
            writer?.write("quit\n")
            writer?.flush()
        }
        runCatching { reader?.close() }
        runCatching { writer?.close() }
        process?.destroy()
        process = null
        reader = null
        writer = null
    }

    private fun send(command: String) {
        val out = writer ?: throw IllegalStateException("Stockfish input is unavailable.")
        out.write(command)
        out.newLine()
        out.flush()
    }

    private fun readUntil(expected: String) {
        while (true) {
            val line = reader?.readLine() ?: throw IllegalStateException("Stockfish did not respond with $expected.")
            if (line.trim() == expected) return
        }
    }

    private fun parseEvaluation(line: String): Evaluation? {
        val parts = line.trim().split(Regex("\\s+"))
        val scoreIndex = parts.indexOf("score")
        if (scoreIndex < 0 || scoreIndex + 2 >= parts.size) return null
        val value = parts[scoreIndex + 2].toIntOrNull() ?: return null
        return when (parts[scoreIndex + 1]) {
            "cp" -> Evaluation.Centipawns(value)
            "mate" -> Evaluation.MateIn(value)
            else -> null
        }
    }
}

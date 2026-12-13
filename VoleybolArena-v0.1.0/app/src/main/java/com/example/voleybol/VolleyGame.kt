package com.example.voleybol

import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class Team(val name: String, val r: Float, val g: Float, val b: Float)

val TEAMS = listOf(
    Team("Kırmızılar", 0.9f, 0.2f, 0.2f),
    Team("Maviler", 0.2f, 0.4f, 0.95f),
    Team("Sarılar", 0.98f, 0.82f, 0.15f),
    Team("Yeşiller", 0.2f, 0.7f, 0.3f),
    Team("Moradlar", 0.6f, 0.3f, 0.85f),
    Team("Turuncular", 1f, 0.5f, 0.1f)
)

const val COURT_HALF_W = 4.5f
const val COURT_HALF_L = 9f
const val NET_H = 2.43f
const val GRAVITY = 9.8f
const val BALL_R = 0.16f
const val WIN_SCORE = 15
private const val HUMAN_SPEED = 4.5f
private const val AI_SPEED = 3.8f
private const val SERVER_INDEX = 4

// side 0: sen (ekranın yakın tarafı, +z), side 1: rakip (-z)
class Player(val side: Int, val index: Int) {
    val homeX: Float = listOf(-3f, 0f, 3f, -3f, 0f, 3f)[index]
    private val sign = if (side == 0) 1f else -1f
    val homeZ: Float = (if (index < 3) 1.8f else 5.5f) * sign
    var x = homeX
    var z = homeZ
    var y = 0f
    var vy = 0f
    var cooldown = 0f

    fun reset() {
        x = homeX; z = homeZ; y = 0f; vy = 0f; cooldown = 0f
    }
}

class VolleyGame(val myTeam: Team, val oppTeam: Team) {

    val players: List<Player> = List(12) { Player(it / 6, it % 6) }

    var controlled: Player = players[SERVER_INDEX]
        private set

    var bx = 0f
    var by = 2.6f
    var bz = 0f
    private var bvx = 0f
    private var bvy = 0f
    private var bvz = 0f

    var serving = true
        private set
    var servingSide = 0
        private set
    private var serveTimer = 0f

    var scoreMe = 0
        private set
    var scoreOp = 0
        private set
    var gameOver = false
        private set
    var message = "Servis sizde: VUR / SERVİS'e basın."
        private set

    private var lastTouchSide = -1
    private var touchCount = 0

    // UI iş parçacığından yazılır, GL iş parçacığında okunur
    @Volatile var inX = 0f
    @Volatile var inY = 0f
    val reqHit = AtomicBoolean(false)
    val reqJump = AtomicBoolean(false)
    val reqSwitch = AtomicBoolean(false)

    fun server(side: Int): Player = players[side * 6 + SERVER_INDEX]

    fun update(dt: Float) {
        val hit = reqHit.getAndSet(false)
        val jump = reqJump.getAndSet(false)
        if (reqSwitch.getAndSet(false)) switchNearest()
        if (gameOver) return

        for (p in players) {
            p.cooldown = max(0f, p.cooldown - dt)
            if (p === controlled) {
                moveBy(p, inX * HUMAN_SPEED * dt, -inY * HUMAN_SPEED * dt)
                if (jump && p.y <= 0f) p.vy = 5.2f
            } else {
                aiMove(p, dt)
            }
            if (p.y > 0f || p.vy > 0f) {
                p.vy -= GRAVITY * dt
                p.y += p.vy * dt
                if (p.y <= 0f) {
                    p.y = 0f
                    p.vy = 0f
                }
            }
        }

        if (serving) {
            val s = server(servingSide)
            bx = s.x
            by = 2.6f + s.y
            bz = s.z
            if (servingSide == 0) {
                if (hit) serve(s, inX * 3.5f, -5f)
            } else {
                serveTimer += dt
                if (serveTimer > 1.2f) serve(s, Random.nextFloat() * 6f - 3f, 5f)
            }
        } else {
            ballPhysics(dt)
            if (!serving) hitPlayers(hit)
        }
    }

    private fun serve(s: Player, tx: Float, tz: Float) {
        serving = false
        lastTouchSide = s.side
        touchCount = 1
        s.cooldown = 0.5f
        message = ""
        launch(tx, tz, 1.5f)
    }

    private fun hitPlayers(hit: Boolean) {
        val order = listOf(controlled) + players.filter { it !== controlled }
        for (p in order) {
            if (p.cooldown > 0f || !canReach(p)) continue
            if (p === controlled) {
                if (!hit) continue
                doHit(p, inX * 3.5f, -5f)
            } else {
                val tz = -5f * (if (p.side == 0) 1f else -1f)
                doHit(p, Random.nextFloat() * 6f - 3f, tz)
            }
            return
        }
    }

    private fun doHit(p: Player, tx: Float, tz: Float) {
        if (lastTouchSide == p.side) {
            touchCount++
        } else {
            lastTouchSide = p.side
            touchCount = 1
        }
        if (touchCount > 3) {
            awardPoint(1 - p.side, "Üç dokunuş hatası!")
            return
        }
        val dist = hypot(tx - bx, tz - bz)
        launch(tx, tz, (dist / 8f).coerceIn(0.9f, 1.6f))
        players.forEach { if (it.side == p.side) it.cooldown = 0.4f }
    }

    // Topu (tx, tz) hedefine t saniyede ulaştıracak şekilde fırlatır, fileyi aşmasını sağlar
    private fun launch(tx: Float, tz: Float, t: Float) {
        bvx = (tx - bx) / t
        bvz = (tz - bz) / t
        var vy = (0.4f - by + 0.5f * GRAVITY * t * t) / t
        if (abs(bvz) > 0.01f) {
            val tc = -bz / bvz
            if (tc in 0f..t) {
                val yc = by + vy * tc - 0.5f * GRAVITY * tc * tc
                val need = NET_H + 0.3f
                if (yc < need) vy += (need - yc) / max(tc, 0.1f)
            }
        }
        bvy = vy
    }

    private fun ballPhysics(dt: Float) {
        bvy -= GRAVITY * dt
        bx += bvx * dt
        by += bvy * dt
        bz += bvz * dt

        // File temasi
        if (abs(bz) < 0.1f && by < NET_H) {
            bz = if (bz >= 0f) 0.12f else -0.12f
            bvz = -bvz * 0.3f
            bvy *= 0.5f
        }

        // Zemin temasi: sayı
        if (by <= BALL_R && bvy <= 0f) {
            by = BALL_R
            val inBounds = abs(bx) <= COURT_HALF_W && abs(bz) <= COURT_HALF_L
            val landSide = if (bz > 0f) 0 else 1
            if (inBounds) {
                awardPoint(1 - landSide, "Top sahaya değdi!")
            } else {
                awardPoint(1 - lastTouchSide.coerceAtLeast(0), "Top dışarı çıktı!")
            }
        }
    }

    private fun canReach(p: Player): Boolean {
        val s = if (p.side == 0) 1f else -1f
        if (bz * s < -0.4f) return false
        val dx = bx - p.x
        val dz = bz - p.z
        return dx * dx + dz * dz < 1.2f * 1.2f && by > 0.3f && by < 3.0f + p.y
    }

    private fun awardPoint(winner: Int, reason: String) {
        if (winner == 0) scoreMe++ else scoreOp++
        servingSide = winner
        serving = true
        serveTimer = 0f
        lastTouchSide = -1
        touchCount = 0
        bvx = 0f; bvy = 0f; bvz = 0f
        players.forEach { it.reset() }

        val who = if (winner == 0) "Sayı sizin!" else "Rakip sayı aldı."
        message = "$reason $who"

        if (max(scoreMe, scoreOp) >= WIN_SCORE && abs(scoreMe - scoreOp) >= 2) {
            gameOver = true
            message = if (scoreMe > scoreOp) {
                "Kazandınız! Menüye dönmek için geri tuşuna basın."
            } else {
                "Rakip kazandı. Menüye dönmek için geri tuşuna basın."
            }
        }
    }

    private fun switchNearest() {
        controlled = players.take(6).minBy { hypot(it.x - bx, it.z - bz) }
    }

    private fun aiMove(p: Player, dt: Float) {
        if (serving) {
            if (p === server(servingSide)) return
            moveToward(p, p.homeX, p.homeZ, dt)
            return
        }
        val s = if (p.side == 0) 1f else -1f
        if (bz * s < -1.0f) {
            moveToward(p, p.homeX, p.homeZ, dt)
            return
        }
        val predX = bx + bvx * 0.3f
        val predZ = bz + bvz * 0.3f
        val chaser = players
            .filter { it.side == p.side && it !== controlled }
            .minBy { hypot(it.x - predX, it.z - predZ) }
        if (chaser === p) {
            moveToward(p, predX, predZ, dt)
        } else {
            moveToward(p, p.homeX + (predX - p.homeX) * 0.35f, p.homeZ, dt)
        }
    }

    private fun moveToward(p: Player, tx: Float, tz: Float, dt: Float) {
        val dx = tx - p.x
        val dz = tz - p.z
        val d = hypot(dx, dz)
        if (d < 0.01f) return
        val step = min(d, AI_SPEED * dt) / d
        moveBy(p, dx * step, dz * step)
    }

    private fun moveBy(p: Player, dx: Float, dz: Float) {
        p.x = (p.x + dx).coerceIn(-COURT_HALF_W + 0.3f, COURT_HALF_W - 0.3f)
        p.z = if (p.side == 0) {
            (p.z + dz).coerceIn(0.5f, COURT_HALF_L - 0.2f)
        } else {
            (p.z + dz).coerceIn(-COURT_HALF_L + 0.2f, -0.5f)
        }
    }
}

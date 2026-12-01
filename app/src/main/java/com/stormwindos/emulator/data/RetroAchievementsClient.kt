package com.stormwindos.emulator.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.BuildConfig
import com.stormwindos.emulator.R
import com.stormwindos.emulator.StormWindosApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileInputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class RaUserProfile(
    val connected: Boolean = false,
    val username: String = "",
    val points: Int = 0,
    val softcorePoints: Int = 0,
    val rank: Int = 0,
    val motto: String = "",
    val avatarUrl: String = "",
    val unreadMessages: Int = 0,
    val error: String = "",
)

data class RaLoginResult(
    val success: Boolean,
    val profile: RaUserProfile = RaUserProfile(),
    val token: String = "",
    val error: String = "",
)

data class RaConnectionDiagnostics(
    val serverReachable: Boolean,
    val latencyMs: Long,
    val authenticated: Boolean,
    val username: String,
    val message: String,
)

data class RaAchievementBadge(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val badgeName: String = "",
    val memAddr: String = "",
    val flags: Int = 3,
    val type: String = "",
    val isUnofficial: Boolean = flags != 3,
    val unlockedCasual: Boolean = false,
    val unlocked: Boolean = unlockedCasual,
    val unlockedHardcore: Boolean = false,
) {
    val badgeUrl: String
        get() = if (badgeName.isNotBlank()) {
            val suffix = if (unlocked || unlockedCasual || unlockedHardcore) "" else "_lock"
            "https://media.retroachievements.org/Badge/${badgeName}${suffix}.png"
        } else ""
}

typealias RaAchievement = RaAchievementBadge

data class RaLeaderboardEntry(
    val rank: Int,
    val user: String,
    val scoreFormatted: String,
)

data class RaLeaderboard(
    val id: Int,
    val title: String,
    val description: String,
    val mem: String = "",
    val format: String = "",
    val lowerIsBetter: Boolean = false,
    val hidden: Boolean = false,
    val entries: List<RaLeaderboardEntry> = emptyList(),
)

data class RaGameSession(
    val gameId: Int,
    val gameTitle: String,
    val gameIconUrl: String,
    val boxArtUrl: String = "",
    val richPresencePatch: String = "",
    val gameHash: String = "",
    val achievements: List<RaAchievementBadge> = emptyList(),
    val leaderboards: List<RaLeaderboard> = emptyList(),
) {
    val totalCount: Int get() = achievements.size
    val unlockedCount: Int get() = achievements.count { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
    val hardcoreUnlockedCount: Int get() = achievements.count { it.unlockedHardcore }
    val casualOnlyCount: Int get() = achievements.count { (it.unlocked || it.unlockedCasual) && !it.unlockedHardcore }
    val softcoreOnlyCount: Int get() = casualOnlyCount
    val missableCount: Int get() = achievements.count { it.type.equals("missable", ignoreCase = true) }
    val totalPoints: Int get() = achievements.sumOf { it.points }
    val earnedPoints: Int get() = achievements.filter { it.unlocked || it.unlockedCasual || it.unlockedHardcore }.sumOf { it.points }
    val hardcoreEarnedPoints: Int get() = achievements.filter { it.unlockedHardcore }.sumOf { it.points }
    val completionPercent: Int get() = if (totalCount == 0) 0 else ((unlockedCount * 100) / totalCount)
    val hardcorePercent: Int get() = if (totalCount == 0) 0 else ((hardcoreUnlockedCount * 100) / totalCount)
    val webUrl: String get() = "https://retroachievements.org/game/$gameId"
}

/**
 * SharedPreferences backing for RetroAchievements settings, synchronized with
 * WindosPrefs' default SharedPreferences store.
 */
object RaPrefs {
    private val prefs: SharedPreferences by lazy {
        PreferenceManager.getDefaultSharedPreferences(StormWindosApplication.instance)
    }

    val raHardcoreState by lazy { mutableStateOf(prefs.getBoolean("ra_hardcore", false)) }

    fun isRaEnabled(): Boolean = prefs.getBoolean("ra_enabled", false)
    fun setRaEnabled(v: Boolean) { prefs.edit().putBoolean("ra_enabled", v).apply() }

    fun getRaUsername(): String = prefs.getString("ra_username", "") ?: ""
    fun getRaToken(): String = prefs.getString("ra_token", "") ?: ""
    fun setRaCredentials(user: String, token: String) {
        prefs.edit().putString("ra_username", user).putString("ra_token", token).apply()
    }

    fun clearRaAccount() {
        prefs.edit()
            .remove("ra_username")
            .remove("ra_token")
            .remove("ra_points")
            .remove("ra_softcore_points")
            .remove("ra_rank")
            .remove("ra_motto")
            .apply()
    }

    fun isRaHardcore(): Boolean = raHardcoreState.value
    fun setRaHardcore(v: Boolean) {
        raHardcoreState.value = v
        prefs.edit().putBoolean("ra_hardcore", v).apply()
    }

    fun isRaRichPresence(): Boolean = prefs.getBoolean("ra_rich_presence", true)
    fun setRaRichPresence(v: Boolean) { prefs.edit().putBoolean("ra_rich_presence", v).apply() }

    fun isRaEncore(): Boolean = prefs.getBoolean("ra_encore", false)
    fun setRaEncore(v: Boolean) { prefs.edit().putBoolean("ra_encore", v).apply() }

    fun isRaUnofficial(): Boolean = prefs.getBoolean("ra_unofficial", false)
    fun setRaUnofficial(v: Boolean) { prefs.edit().putBoolean("ra_unofficial", v).apply() }

    fun isRaOfflineSoftcore(): Boolean = prefs.getBoolean("ra_offline_softcore", true)
    fun setRaOfflineSoftcore(v: Boolean) { prefs.edit().putBoolean("ra_offline_softcore", v).apply() }

    fun isRaChallengeIndicators(): Boolean = prefs.getBoolean("ra_challenge_ind", true)
    fun setRaChallengeIndicators(v: Boolean) { prefs.edit().putBoolean("ra_challenge_ind", v).apply() }

    fun isRaProgressIndicators(): Boolean = prefs.getBoolean("ra_progress_ind", true)
    fun setRaProgressIndicators(v: Boolean) { prefs.edit().putBoolean("ra_progress_ind", v).apply() }

    fun isRaLeaderboardIndicators(): Boolean = prefs.getBoolean("ra_leaderboard_ind", true)
    fun setRaLeaderboardIndicators(v: Boolean) { prefs.edit().putBoolean("ra_leaderboard_ind", v).apply() }

    fun isRaNotifications(): Boolean = prefs.getBoolean("ra_notifications", true)
    fun setRaNotifications(v: Boolean) { prefs.edit().putBoolean("ra_notifications", v).apply() }

    fun getRaNotifPosition(): String = prefs.getString("ra_notif_position", "top") ?: "top"
    fun setRaNotifPosition(v: String) { prefs.edit().putString("ra_notif_position", v).apply() }

    fun getRaNotifStyle(): String = prefs.getString("ra_notif_style", "detailed") ?: "detailed"
    fun setRaNotifStyle(v: String) { prefs.edit().putString("ra_notif_style", v).apply() }

    fun getRaNotifSound(): String = prefs.getString("ra_notif_sound", "chime") ?: "chime"
    fun setRaNotifSound(v: String) { prefs.edit().putString("ra_notif_sound", v).apply() }

    fun isLeaderboardPopupsEnabled(): Boolean = prefs.getBoolean("ra_lb_popups", true)
    fun setLeaderboardPopupsEnabled(v: Boolean) { prefs.edit().putBoolean("ra_lb_popups", v).apply() }

    fun getRaPoints(): Int = prefs.getInt("ra_points", 0)
    fun getRaSoftcorePoints(): Int = prefs.getInt("ra_softcore_points", 0)
    fun getRaRank(): Int = prefs.getInt("ra_rank", 0)
    fun getRaMotto(): String = prefs.getString("ra_motto", "") ?: ""
    fun setRaProfileStats(points: Int, softcorePoints: Int, rank: Int, motto: String) {
        prefs.edit()
            .putInt("ra_points", points)
            .putInt("ra_softcore_points", softcorePoints)
            .putInt("ra_rank", rank)
            .putString("ra_motto", motto)
            .apply()
    }

    fun getRaPendingQueueJson(): String = prefs.getString("ra_pending_queue", "[]") ?: "[]"
    fun saveRaPendingQueueJson(raw: String) { prefs.edit().putString("ra_pending_queue", raw).apply() }
    fun getRaPendingQueueCount(): Int =
        runCatching { JSONArray(getRaPendingQueueJson()).length() }.getOrDefault(0)

    fun getCachedRaGameIds(): MutableMap<String, Int> {
        val raw = prefs.getString("ra_game_id_cache", null) ?: return mutableMapOf()
        val out = mutableMapOf<String, Int>()
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.optInt(k, 0)
            }
        }
        return out
    }

    fun saveCachedRaGameIds(map: Map<String, Int>) {
        val obj = JSONObject()
        for ((k, v) in map) obj.put(k, v)
        prefs.edit().putString("ra_game_id_cache", obj.toString()).apply()
    }
}

object RetroAchievementsClient {
    private const val CONNECT_URL = "https://retroachievements.org/dorequest.php"
    private val FORM_MEDIA_TYPE = "application/x-www-form-urlencoded; charset=utf-8".toMediaType()

    @Volatile
    var currentCoreName: String? = null

    private val gameIdCache = ConcurrentHashMap<String, Int>()
    private val boxArtCache = ConcurrentHashMap<String, String>()
    private val queueLock = Any()

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .build()
    }

    /**
     * RetroAchievements Section C compliant 3-segment User-Agent:
     * STORM-WINDOS/<version> (Android <release>) <core>/<coreVersion>
     */
    fun buildUserAgent(activeCoreName: String? = currentCoreName): String {
        val cleanVersion = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V").ifBlank { "1.0.0" }
        val coreSegment = if (
            activeCoreName?.contains("bluemsx", ignoreCase = true) == true ||
            activeCoreName?.contains("msx", ignoreCase = true) == true
        ) {
            "bluemsx-storm/1.0.0"
        } else {
            "dosbox-pure-storm/1.0.0"
        }
        return "STORM-WINDOS/$cleanVersion (Android ${Build.VERSION.RELEASE}) $coreSegment"
    }

    fun coreNameForPlatform(platform: Int): String = when (platform) {
        NativeCore.PLATFORM_MSX,
        NativeCore.PLATFORM_MSX2,
        NativeCore.PLATFORM_MSX2_PLUS,
        NativeCore.PLATFORM_MSX_TURBO_R,
        -> "bluemsx-storm/1.0.0"
        else -> "dosbox-pure-storm/1.0.0"
    }

    fun computeRaHash(file: File): String {
        if (!file.isFile) return ""
        return runCatching {
            val md = MessageDigest.getInstance("MD5")
            val buf = ByteArray(64 * 1024)
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    md.update(buf, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    fun isLoggedIn(): Boolean =
        RaPrefs.isRaEnabled() && RaPrefs.getRaUsername().isNotBlank() && RaPrefs.getRaToken().isNotBlank()

    fun isHardcore(): Boolean = RaPrefs.isRaHardcore()

    fun isLeaderboardPopupsEnabled(): Boolean = RaPrefs.isLeaderboardPopupsEnabled()

    fun setLeaderboardPopupsEnabled(enabled: Boolean) {
        RaPrefs.setLeaderboardPopupsEnabled(enabled)
    }

    private data class HttpPostOutcome(
        val reachable: Boolean,
        val httpCode: Int,
        val json: JSONObject?,
    )

    private fun encodeFormParams(vararg pairs: Pair<String, String>): String =
        pairs.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }

    private fun buildLoginRequest(user: String, password: String, token: String): Array<String> {
        val body = if (password.isNotEmpty()) {
            encodeFormParams("r" to "login2", "u" to user, "p" to password)
        } else {
            encodeFormParams("r" to "login2", "u" to user, "t" to token)
        }
        return arrayOf(CONNECT_URL, body)
    }

    private fun buildStartSessionRequest(
        user: String,
        token: String,
        gameId: Int,
        gameHash: String,
        hardcore: Boolean,
    ): Array<String> = arrayOf(
        CONNECT_URL,
        encodeFormParams(
            "r" to "startsession",
            "u" to user,
            "t" to token,
            "g" to gameId.toString(),
            "m" to gameHash,
            "h" to if (hardcore) "1" else "0",
        ),
    )

    private fun buildPingRequest(
        user: String,
        token: String,
        gameId: Int,
        richPresence: String,
        gameHash: String,
        hardcore: Boolean,
    ): Array<String> = arrayOf(
        CONNECT_URL,
        encodeFormParams(
            "r" to "ping",
            "u" to user,
            "t" to token,
            "g" to gameId.toString(),
            "m" to richPresence,
            "x" to gameHash,
            "h" to if (hardcore) "1" else "0",
        ),
    )

    private fun buildAwardRequest(
        user: String,
        token: String,
        achId: Int,
        hardcore: Boolean,
        gameHash: String,
    ): Array<String> = arrayOf(
        CONNECT_URL,
        encodeFormParams(
            "r" to "awardachievement",
            "u" to user,
            "t" to token,
            "a" to achId.toString(),
            "h" to if (hardcore) "1" else "0",
            "m" to gameHash,
        ),
    )

    private fun buildLboardRequest(
        user: String,
        token: String,
        lboardId: Int,
        score: Int,
        gameHash: String,
    ): Array<String> = arrayOf(
        CONNECT_URL,
        encodeFormParams(
            "r" to "submitlbentry",
            "u" to user,
            "t" to token,
            "i" to lboardId.toString(),
            "s" to score.toString(),
            "m" to gameHash,
        ),
    )

    private fun executeConnectPost(reqPair: Array<String>?, activeCoreName: String? = currentCoreName): HttpPostOutcome {
        if (reqPair == null || reqPair.size < 2) return HttpPostOutcome(false, 0, null)
        val url = reqPair[0].ifBlank { CONNECT_URL }
        val postData = reqPair[1]
        val req = Request.Builder()
            .url(url)
            .post(postData.toRequestBody(FORM_MEDIA_TYPE))
            .header("User-Agent", buildUserAgent(activeCoreName))
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string() ?: "{}"
                val parsed = runCatching { JSONObject(text) }.getOrNull()
                HttpPostOutcome(resp.isSuccessful, resp.code, parsed)
            }
        }.getOrElse {
            HttpPostOutcome(false, 0, null)
        }
    }

    private fun enqueuePendingItem(
        kind: String,
        id: Int,
        hardcore: Boolean,
        score: Int,
        hash: String,
    ) {
        synchronized(queueLock) {
            val arr = runCatching { JSONArray(RaPrefs.getRaPendingQueueJson()) }.getOrDefault(JSONArray())
            for (i in 0 until arr.length()) {
                val existing = arr.optJSONObject(i) ?: continue
                if (existing.optString("kind") == kind &&
                    existing.optInt("id") == id &&
                    existing.optBoolean("hardcore") == hardcore &&
                    existing.optInt("score") == score
                ) {
                    return
                }
            }
            arr.put(
                JSONObject().apply {
                    put("kind", kind)
                    put("id", id)
                    put("hardcore", hardcore)
                    put("score", score)
                    put("hash", hash)
                    put("timestamp", System.currentTimeMillis())
                },
            )
            RaPrefs.saveRaPendingQueueJson(arr.toString())
        }
    }

    suspend fun verifyRomHasAchievements(raHash: String): Boolean = withContext(Dispatchers.IO) {
        val clean = raHash.trim().lowercase()
        if (clean.length != 32) return@withContext false
        val persisted = RaPrefs.getCachedRaGameIds()
        persisted[clean]?.let { return@withContext it > 0 }
        val id = resolveGameId(clean)
        persisted[clean] = id
        RaPrefs.saveCachedRaGameIds(persisted)
        id > 0
    }

    fun getCachedProfile(): RaUserProfile {
        val u = RaPrefs.getRaUsername()
        val t = RaPrefs.getRaToken()
        if (u.isBlank() || t.isBlank()) return RaUserProfile(connected = false)
        return RaUserProfile(
            connected = true,
            username = u,
            points = RaPrefs.getRaPoints(),
            softcorePoints = RaPrefs.getRaSoftcorePoints(),
            rank = RaPrefs.getRaRank(),
            motto = RaPrefs.getRaMotto(),
            avatarUrl = "https://media.retroachievements.org/UserPic/${URLEncoder.encode(u, "UTF-8")}.png",
        )
    }

    suspend fun login(username: String, password: String): RaLoginResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || password.isBlank()) {
            return@withContext RaLoginResult(false, error = StormWindosApplication.appString(R.string.err_ra_creds_required))
        }
        val reqPair = buildLoginRequest(cleanUser, password, "")
        val outcome = executeConnectPost(reqPair)
        val obj = outcome.json
        if (obj == null) {
            return@withContext RaLoginResult(
                false,
                error = if (outcome.httpCode > 0) {
                    StormWindosApplication.appString(R.string.err_http_fmt, outcome.httpCode)
                } else {
                    StormWindosApplication.appString(R.string.err_ra_network)
                },
            )
        }
        if (obj.optBoolean("Success", false)) {
            val user = obj.optString("User", cleanUser)
            val token = obj.optString("Token", "")
            val score = obj.optInt("Score", 0)
            val softScore = obj.optInt("SoftcoreScore", 0)
            val messages = obj.optInt("Messages", 0)
            RaPrefs.setRaCredentials(user, token)
            RaPrefs.setRaProfileStats(score, softScore, RaPrefs.getRaRank(), RaPrefs.getRaMotto())
            flushPendingQueue()
            val profile = RaUserProfile(
                connected = true,
                username = user,
                points = score,
                softcorePoints = softScore,
                rank = RaPrefs.getRaRank(),
                motto = RaPrefs.getRaMotto(),
                avatarUrl = "https://media.retroachievements.org/UserPic/${URLEncoder.encode(user, "UTF-8")}.png",
                unreadMessages = messages,
            )
            RaLoginResult(true, profile = profile, token = token)
        } else {
            val err = obj.optString("Error", "Invalid credentials")
            RaLoginResult(false, error = err)
        }
    }

    suspend fun refreshProfileWithToken(): RaUserProfile = withContext(Dispatchers.IO) {
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        if (user.isBlank() || token.isBlank()) return@withContext RaUserProfile(connected = false)

        val outcome = executeConnectPost(buildLoginRequest(user, "", token))
        val obj = outcome.json ?: return@withContext getCachedProfile().copy(
            error = StormWindosApplication.appString(R.string.err_ra_offline)
        )
        if (obj.optBoolean("Success", false)) {
            val realUser = obj.optString("User", user)
            val score = obj.optInt("Score", RaPrefs.getRaPoints())
            val softScore = obj.optInt("SoftcoreScore", RaPrefs.getRaSoftcorePoints())
            val messages = obj.optInt("Messages", 0)
            RaPrefs.setRaProfileStats(score, softScore, RaPrefs.getRaRank(), RaPrefs.getRaMotto())
            RaUserProfile(
                connected = true,
                username = realUser,
                points = score,
                softcorePoints = softScore,
                rank = RaPrefs.getRaRank(),
                motto = RaPrefs.getRaMotto(),
                avatarUrl = "https://media.retroachievements.org/UserPic/${URLEncoder.encode(realUser, "UTF-8")}.png",
                unreadMessages = messages,
            )
        } else {
            getCachedProfile().copy(error = obj.optString("Error", "Session expired"))
        }
    }

    suspend fun testConnection(): RaConnectionDiagnostics = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        runCatching {
            val req = if (user.isNotBlank() && token.isNotBlank()) {
                val reqPair = buildLoginRequest(user, "", token)
                val url = reqPair[0].ifBlank { CONNECT_URL }
                val postData = reqPair[1]
                Request.Builder()
                    .url(url)
                    .post(postData.toRequestBody(FORM_MEDIA_TYPE))
                    .header("User-Agent", buildUserAgent())
                    .build()
            } else {
                Request.Builder()
                    .url("$CONNECT_URL?r=latestclient&e=0")
                    .header("User-Agent", buildUserAgent())
                    .build()
            }
            client.newCall(req).execute().use { resp ->
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val bodyStr = resp.body?.string() ?: "{}"
                val obj = runCatching { JSONObject(bodyStr) }.getOrDefault(JSONObject())
                val ok = resp.isSuccessful
                val authed = user.isNotBlank() && token.isNotBlank() && obj.optBoolean("Success", false)
                val msg = when {
                    !ok -> StormWindosApplication.appString(R.string.err_http_fmt, resp.code)
                    authed -> StormWindosApplication.appString(R.string.err_ra_auth_ok_fmt, user, elapsed)
                    user.isNotBlank() -> obj.optString("Error", StormWindosApplication.appString(R.string.err_ra_conn_failed))
                    else -> StormWindosApplication.appString(R.string.err_ra_reachable_not_signed_fmt, elapsed)
                }
                RaConnectionDiagnostics(ok, elapsed, authed, user, msg)
            }
        }.getOrElse { ex ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            RaConnectionDiagnostics(
                false,
                elapsed,
                false,
                user,
                ex.message ?: StormWindosApplication.appString(R.string.err_ra_conn_failed),
            )
        }
    }

    suspend fun startSession(gameId: Int, gameHash: String, hardcore: Boolean): Boolean = withContext(Dispatchers.IO) {
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || gameId <= 0) return@withContext false
        val reqPair = buildStartSessionRequest(user, token, gameId, gameHash, hardcore)
        val outcome = executeConnectPost(reqPair)
        val ok = outcome.reachable && (outcome.json?.optBoolean("Success", false) == true)
        if (ok) {
            flushPendingQueue()
        }
        ok
    }

    suspend fun sendPing(
        gameId: Int,
        gameHash: String,
        richPresence: String,
        hardcore: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || gameId <= 0) return@withContext false
        val reqPair = buildPingRequest(user, token, gameId, richPresence, gameHash, hardcore)
        val outcome = executeConnectPost(reqPair)
        val ok = outcome.reachable && (outcome.json?.optBoolean("Success", false) == true)
        if (ok) {
            flushPendingQueue()
        }
        ok
    }

    private fun pendingItemFingerprint(item: JSONObject): String =
        "${item.optString("kind", "achievement")}|${item.optInt("id", 0)}|${item.optBoolean("hardcore", false)}|${item.optInt("score", 0)}|${item.optString("hash", "")}|${item.optLong("timestamp", 0L)}"

    suspend fun awardAchievement(achId: Int, hardcore: Boolean, gameHash: String): Boolean =
        withContext(Dispatchers.IO) {
            val user = RaPrefs.getRaUsername()
            val token = RaPrefs.getRaToken()
            if (user.isBlank() || token.isBlank() || achId <= 0) return@withContext false

            val reqPair = buildAwardRequest(user, token, achId, hardcore, gameHash)
            val outcome = executeConnectPost(reqPair)
            val json = outcome.json
            if (outcome.reachable && json != null) {
                if (json.optBoolean("Success", false)) {
                    val newScore = json.optInt("Score", -1)
                    val newSoftScore = json.optInt("SoftcoreScore", -1)
                    if (newScore >= 0 || newSoftScore >= 0) {
                        RaPrefs.setRaProfileStats(
                            if (newScore >= 0) newScore else RaPrefs.getRaPoints(),
                            if (newSoftScore >= 0) newSoftScore else RaPrefs.getRaSoftcorePoints(),
                            RaPrefs.getRaRank(),
                            RaPrefs.getRaMotto(),
                        )
                    }
                    return@withContext true
                }
                val errMsg = if (!json.isNull("Error")) json.optString("Error", "") else ""
                if (outcome.httpCode in 200..499 && outcome.httpCode != 429 && errMsg.isNotBlank()) {
                    return@withContext false
                }
            }

            enqueuePendingItem("achievement", achId, hardcore, 0, gameHash)
            false
        }

    suspend fun submitLeaderboard(
        lboardId: Int,
        score: Int,
        gameHash: String,
        hardcore: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hardcore) return@withContext false
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || lboardId <= 0) return@withContext false

        val reqPair = buildLboardRequest(user, token, lboardId, score, gameHash)
        val outcome = executeConnectPost(reqPair)
        val json = outcome.json
        if (outcome.reachable && json != null) {
            if (json.optBoolean("Success", false)) {
                return@withContext true
            }
            val errMsg = if (!json.isNull("Error")) json.optString("Error", "") else ""
            if (outcome.httpCode in 200..499 && outcome.httpCode != 429 && errMsg.isNotBlank()) {
                return@withContext false
            }
        }

        enqueuePendingItem("leaderboard", lboardId, true, score, gameHash)
        false
    }

    suspend fun flushPendingQueue(): Int = withContext(Dispatchers.IO) {
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        if (user.isBlank() || token.isBlank()) return@withContext 0

        val snapshotItems: List<JSONObject> = synchronized(queueLock) {
            val arr = runCatching { JSONArray(RaPrefs.getRaPendingQueueJson()) }.getOrDefault(JSONArray())
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }
        if (snapshotItems.isEmpty()) return@withContext 0

        val completedFingerprints = HashSet<String>()
        var flushed = 0
        for (item in snapshotItems) {
            val fp = pendingItemFingerprint(item)
            val kind = item.optString("kind", "achievement")
            val id = item.optInt("id", 0)
            val hardcore = item.optBoolean("hardcore", false)
            val score = item.optInt("score", 0)
            val hash = item.optString("hash", "")
            if (id <= 0 || (kind == "leaderboard" && !hardcore)) {
                completedFingerprints.add(fp)
                continue
            }

            val reqPair = when (kind) {
                "leaderboard" -> buildLboardRequest(user, token, id, score, hash)
                else -> buildAwardRequest(user, token, id, hardcore, hash)
            }

            val outcome = executeConnectPost(reqPair)
            val json = outcome.json
            val isSuccess = outcome.reachable && json != null && json.optBoolean("Success", false)
            val errMsg = json?.takeIf { !it.isNull("Error") }?.optString("Error", "").orEmpty()
            val isAlreadyUnlocked = outcome.reachable && json != null &&
                errMsg.contains("already unlocked", ignoreCase = true)
            if (isSuccess || isAlreadyUnlocked) {
                completedFingerprints.add(fp)
                if (isSuccess) flushed++
            }
        }

        if (completedFingerprints.isNotEmpty()) {
            synchronized(queueLock) {
                val currentArr = runCatching { JSONArray(RaPrefs.getRaPendingQueueJson()) }.getOrDefault(JSONArray())
                val remaining = JSONArray()
                for (i in 0 until currentArr.length()) {
                    val curItem = currentArr.optJSONObject(i) ?: continue
                    if (!completedFingerprints.contains(pendingItemFingerprint(curItem))) {
                        remaining.put(curItem)
                    }
                }
                RaPrefs.saveRaPendingQueueJson(remaining.toString())
            }
        }
        flushed
    }

    suspend fun syncPendingSubmissions(): Int = flushPendingQueue()

    suspend fun resolveGameBoxArtUrl(@Suppress("UNUSED_PARAMETER") context: Context, raHash: String): String? =
        withContext(Dispatchers.IO) {
            if (raHash.isBlank()) return@withContext null
            boxArtCache[raHash]?.let { return@withContext it.ifBlank { null } }

            val user = RaPrefs.getRaUsername()
            val token = RaPrefs.getRaToken()
            val gameId = resolveGameId(raHash)
            if (gameId <= 0) {
                boxArtCache[raHash] = ""
                return@withContext null
            }

            if (user.isNotBlank() && token.isNotBlank()) {
                val body = FormBody.Builder()
                    .add("r", "patch")
                    .add("u", user)
                    .add("t", token)
                    .add("g", gameId.toString())
                    .build()
                val req = Request.Builder()
                    .url(CONNECT_URL)
                    .post(body)
                    .header("User-Agent", buildUserAgent())
                    .build()
                val url = runCatching {
                    client.newCall(req).execute().use { resp ->
                        val patch = JSONObject(resp.body?.string() ?: "{}").optJSONObject("PatchData")
                        patch?.optString("ImageBoxArtURL", "")?.ifBlank {
                            patch.optString("ImageIconURL", "")
                        }?.ifBlank {
                            val rel = patch.optString("ImageIcon", "")
                            if (rel.isNotBlank()) "https://media.retroachievements.org$rel" else ""
                        }
                    }
                }.getOrNull()
                if (!url.isNullOrBlank()) {
                    boxArtCache[raHash] = url
                    return@withContext url
                }
            }
            boxArtCache[raHash] = ""
            null
        }

    private fun resolveGameId(raHash: String): Int {
        gameIdCache[raHash]?.let { return it }
        val body = FormBody.Builder()
            .add("r", "gameid")
            .add("m", raHash)
            .build()
        val req = Request.Builder()
            .url(CONNECT_URL)
            .post(body)
            .header("User-Agent", buildUserAgent())
            .build()
        val id = runCatching {
            client.newCall(req).execute().use { resp ->
                JSONObject(resp.body?.string() ?: "{}").optInt("GameID", 0)
            }
        }.getOrDefault(0)
        if (id > 0) gameIdCache[raHash] = id
        return id
    }

    suspend fun lookupGameSession(raHash: String): RaGameSession? = withContext(Dispatchers.IO) {
        val user = RaPrefs.getRaUsername()
        val token = RaPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || raHash.isBlank()) return@withContext null

        val gameId = resolveGameId(raHash)
        if (gameId <= 0) return@withContext null

        val casualUnlocks = fetchUnlockIds(user, token, gameId, hardcore = false)
        val hardUnlocks = fetchUnlockIds(user, token, gameId, hardcore = true)

        val patchBody = FormBody.Builder()
            .add("r", "patch")
            .add("u", user)
            .add("t", token)
            .add("g", gameId.toString())
            .build()
        val patchReq = Request.Builder()
            .url(CONNECT_URL)
            .post(patchBody)
            .header("User-Agent", buildUserAgent())
            .build()

        runCatching {
            client.newCall(patchReq).execute().use { resp ->
                val root = JSONObject(resp.body?.string() ?: "{}")
                if (!root.optBoolean("Success", false)) return@use null
                val patchData = root.optJSONObject("PatchData") ?: return@use null
                val title = patchData.optString("Title", "RetroAchievements #$gameId")
                val iconUrl = patchData.optString("ImageIconURL", "").ifBlank {
                    val iconName = patchData.optString("ImageIcon", "")
                    if (iconName.isNotBlank()) "https://media.retroachievements.org$iconName" else ""
                }
                val boxArtUrl = patchData.optString("ImageBoxArtURL", "").ifBlank { iconUrl }
                val rp = patchData.optString("RichPresencePatch", "")
                val arr = patchData.optJSONArray("Achievements")
                val includeUnofficial = RaPrefs.isRaUnofficial()
                val list = mutableListOf<RaAchievementBadge>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val a = arr.optJSONObject(i) ?: continue
                        val flags = a.optInt("Flags", 3)
                        val unofficial = flags != 3
                        if (unofficial && !includeUnofficial) continue
                        val id = a.optInt("ID", 0)
                        val isHard = hardUnlocks.contains(id)
                        val isCasual = isHard || casualUnlocks.contains(id)
                        list.add(
                            RaAchievementBadge(
                                id = id,
                                title = a.optString("Title", ""),
                                description = a.optString("Description", ""),
                                points = a.optInt("Points", 0),
                                badgeName = a.optString("BadgeName", ""),
                                memAddr = a.optString("MemAddr", ""),
                                flags = flags,
                                type = a.optString("Type", ""),
                                isUnofficial = unofficial,
                                unlockedCasual = isCasual,
                                unlocked = isCasual,
                                unlockedHardcore = isHard,
                            ),
                        )
                    }
                }

                val lbs = mutableListOf<RaLeaderboard>()
                val lbArr = patchData.optJSONArray("Leaderboards")
                if (lbArr != null) {
                    for (i in 0 until lbArr.length()) {
                        val lb = lbArr.optJSONObject(i) ?: continue
                        lbs.add(
                            RaLeaderboard(
                                id = lb.optInt("ID", 0),
                                title = lb.optString("Title", ""),
                                description = lb.optString("Description", ""),
                                mem = lb.optString("Mem", ""),
                                format = lb.optString("Format", ""),
                                lowerIsBetter = lb.optInt("LowerIsBetter", 0) != 0 || lb.optBoolean("LowerIsBetter", false),
                                hidden = lb.optInt("Hidden", 0) != 0 || lb.optBoolean("Hidden", false),
                            ),
                        )
                    }
                }
                RaGameSession(
                    gameId = gameId,
                    gameTitle = title,
                    gameIconUrl = iconUrl,
                    boxArtUrl = boxArtUrl,
                    richPresencePatch = rp,
                    gameHash = raHash,
                    achievements = list,
                    leaderboards = lbs,
                )
            }
        }.getOrNull()
    }

    suspend fun fetchLeaderboardEntries(leaderboardId: Int, limit: Int = 15): List<RaLeaderboardEntry> =
        withContext(Dispatchers.IO) {
            val body = FormBody.Builder()
                .add("r", "lbinfo")
                .add("i", leaderboardId.toString())
                .add("c", limit.toString())
                .build()
            val req = Request.Builder()
                .url(CONNECT_URL)
                .post(body)
                .header("User-Agent", buildUserAgent())
                .build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    val root = JSONObject(resp.body?.string() ?: "{}")
                    val lbData = root.optJSONObject("LeaderboardData") ?: return@use emptyList()
                    val entries = lbData.optJSONArray("Entries") ?: return@use emptyList()
                    val out = mutableListOf<RaLeaderboardEntry>()
                    for (i in 0 until entries.length()) {
                        val e = entries.optJSONObject(i) ?: continue
                        out.add(
                            RaLeaderboardEntry(
                                rank = e.optInt("Rank", i + 1),
                                user = e.optString("User", ""),
                                scoreFormatted = e.optString("FormattedScore", e.optString("Score", "")),
                            ),
                        )
                    }
                    out
                }
            }.getOrDefault(emptyList())
        }

    private fun fetchUnlockIds(user: String, token: String, gameId: Int, hardcore: Boolean): Set<Int> {
        val h = if (hardcore) "1" else "0"
        val body = FormBody.Builder()
            .add("r", "unlocks")
            .add("u", user)
            .add("t", token)
            .add("g", gameId.toString())
            .add("h", h)
            .build()
        val req = Request.Builder()
            .url(CONNECT_URL)
            .post(body)
            .header("User-Agent", buildUserAgent())
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val obj = JSONObject(resp.body?.string() ?: "{}")
                val arr = obj.optJSONArray("UserUnlocks") ?: return@use emptySet()
                val out = HashSet<Int>(arr.length())
                for (i in 0 until arr.length()) out.add(arr.optInt(i))
                out
            }
        }.getOrDefault(emptySet())
    }
}

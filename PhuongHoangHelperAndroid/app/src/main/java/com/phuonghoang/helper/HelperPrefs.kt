package com.phuonghoang.helper

import android.content.Context
import android.content.SharedPreferences

object HelperPrefs {
    private const val PREF_NAME = "ph_helper_prefs_v1"

    const val DEFAULT_TARGET_PACKAGE = "com.phuonghoang.phoenixreborn"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    var targetPackage: String = DEFAULT_TARGET_PACKAGE
    var targetYear: Int = 1
    var targetMonth: Int = 6
    var hpThreshold: Int = 40
    var delayMs: Long = 220L
    var balance7Stats: Boolean = true
    var fastMonthOnly: Boolean = false
    var giveUpMode: Boolean = false
    var autoPaint: Boolean = true
    var autoSkipChests: Boolean = true
    var autoCaro: Boolean = true
    var autoFashionDress: Boolean = true
    var autoFashionSkip: Boolean = true
    var autoFish: Boolean = true
    var alertFishing: Boolean = true
    var alertRouteEvents: Boolean = true
    var autoSkipNoRate: Boolean = true
    var soundAlert: Boolean = true
    var monthPinX: Float = -1f
    var monthPinY: Float = -1f

    fun hasMonthPin(): Boolean = monthPinX >= 0f && monthPinY >= 0f

    fun load(ctx: Context) {
        val p = sp(ctx)
        targetPackage = p.getString("targetPackage", DEFAULT_TARGET_PACKAGE) ?: DEFAULT_TARGET_PACKAGE
        targetYear = p.getInt("targetYear", 1)
        targetMonth = p.getInt("targetMonth", 6)
        hpThreshold = p.getInt("hpThreshold", 40)
        delayMs = p.getLong("delayMsV2", 220L).coerceIn(150L, 2000L)
        balance7Stats = p.getBoolean("balance7Stats", true)
        fastMonthOnly = p.getBoolean("fastMonthOnly", false)
        giveUpMode = p.getBoolean("giveUpMode", false)
        autoPaint = p.getBoolean("autoPaint", true)
        autoSkipChests = p.getBoolean("autoSkipChests", true)
        autoCaro = p.getBoolean("autoCaro", true)
        autoFashionDress = p.getBoolean("autoFashionDress", true)
        autoFashionSkip = p.getBoolean("autoFashionSkip", true)
        autoFish = p.getBoolean("autoFish", true)
        alertFishing = p.getBoolean("alertFishing", true)
        alertRouteEvents = p.getBoolean("alertRouteEvents", true)
        autoSkipNoRate = p.getBoolean("autoSkipNoRate", true)
        soundAlert = p.getBoolean("soundAlert", true)
        monthPinX = p.getFloat("monthPinX", -1f)
        monthPinY = p.getFloat("monthPinY", -1f)
    }

    fun save(ctx: Context) {
        sp(ctx).edit()
            .putString("targetPackage", targetPackage.trim())
            .putInt("targetYear", targetYear)
            .putInt("targetMonth", targetMonth)
            .putInt("hpThreshold", hpThreshold)
            .putLong("delayMsV2", delayMs)
            .putBoolean("balance7Stats", balance7Stats)
            .putBoolean("fastMonthOnly", fastMonthOnly)
            .putBoolean("giveUpMode", giveUpMode)
            .putBoolean("autoPaint", autoPaint)
            .putBoolean("autoSkipChests", autoSkipChests)
            .putBoolean("autoCaro", autoCaro)
            .putBoolean("autoFashionDress", autoFashionDress)
            .putBoolean("autoFashionSkip", autoFashionSkip)
            .putBoolean("autoFish", autoFish)
            .putBoolean("alertFishing", alertFishing)
            .putBoolean("alertRouteEvents", alertRouteEvents)
            .putBoolean("autoSkipNoRate", autoSkipNoRate)
            .putBoolean("soundAlert", soundAlert)
            .putFloat("monthPinX", monthPinX)
            .putFloat("monthPinY", monthPinY)
            .apply()
    }
}

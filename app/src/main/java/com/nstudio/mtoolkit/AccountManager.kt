package com.nstudio.mtoolkit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class FbAccount(
    val uid: String,
    val cookie: String,
    val label: String
)

object AccountManager {
    private const val PREFS = WebViewActivity.PREFS_NAME
    private const val KEY_ACCOUNTS = "fb_accounts_json"
    private const val KEY_ACTIVE_COOKIE = WebViewActivity.KEY_COOKIE

    fun getAccounts(context: Context): List<FbAccount> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACCOUNTS, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<FbAccount>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                FbAccount(
                    uid = obj.optString("uid"),
                    cookie = obj.optString("cookie"),
                    label = obj.optString("label")
                )
            )
        }
        return list
    }

    fun saveAccount(context: Context, cookie: String, label: String = "") {
        val uid = FbApiClient.extractUserId(cookie) ?: return
        val current = getAccounts(context).filterNot { it.uid == uid }.toMutableList()
        val displayLabel = label.ifBlank { "FB #$uid" }
        current.add(0, FbAccount(uid = uid, cookie = cookie, label = displayLabel))
        persist(context, current)
        setActiveCookie(context, cookie)
    }

    fun removeAccount(context: Context, uid: String) {
        val updated = getAccounts(context).filterNot { it.uid == uid }
        persist(context, updated)
    }

    fun setActiveCookie(context: Context, cookie: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_COOKIE, cookie)
            .apply()
    }

    private fun persist(context: Context, accounts: List<FbAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(JSONObject().apply {
                put("uid", acc.uid)
                put("cookie", acc.cookie)
                put("label", acc.label)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCOUNTS, arr.toString())
            .apply()
    }
}

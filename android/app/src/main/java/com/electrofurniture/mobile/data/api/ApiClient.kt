package com.electrofurniture.mobile.data.api

import android.content.Context
import android.content.SharedPreferences
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID
import java.util.concurrent.TimeUnit

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("electro_mobile_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_STORE_ID = "store_id"
        private const val KEY_STORE_NAME = "store_name"
        private const val KEY_IS_PAIRED = "is_paired"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_PHONE = "phone"
        private const val KEY_ROLES = "roles_set"
        private const val KEY_PERMISSIONS = "permissions_set"
        private const val KEY_MODULES = "modules_set"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_DEFAULT_WAREHOUSE = "default_warehouse_id"
        private const val KEY_LAST_SYNC_TIME = "last_sync_timestamp"

        const val DEFAULT_SERVER_URL = "https://api-electromeuble.elgoleadevl.com/"
    }

    var serverUrl: String
        get() = prefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL) ?: DEFAULT_SERVER_URL
        set(value) {
            val formatted = if (value.endsWith("/")) value else "$value/"
            prefs.edit().putString(KEY_SERVER_URL, formatted).apply()
            ApiClient.resetClient()
        }

    var isPaired: Boolean
        get() = prefs.getBoolean(KEY_IS_PAIRED, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_PAIRED, value).apply()

    var storeId: String
        get() = prefs.getString(KEY_STORE_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_STORE_ID, value).apply()

    var storeName: String
        get() = prefs.getString(KEY_STORE_NAME, "المتجر الرئيسي") ?: "المتجر الرئيسي"
        set(value) = prefs.edit().putString(KEY_STORE_NAME, value).apply()

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply()

    var userId: String?
        get() = prefs.getString(KEY_USER_ID, null)
        set(value) = prefs.edit().putString(KEY_USER_ID, value).apply()

    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)
        set(value) = prefs.edit().putString(KEY_USERNAME, value).apply()

    var fullName: String?
        get() = prefs.getString(KEY_FULL_NAME, null)
        set(value) = prefs.edit().putString(KEY_FULL_NAME, value).apply()

    var phone: String?
        get() = prefs.getString(KEY_PHONE, null)
        set(value) = prefs.edit().putString(KEY_PHONE, value).apply()

    var roles: Set<String>
        get() = prefs.getStringSet(KEY_ROLES, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_ROLES, value).apply()

    var permissions: Set<String>
        get() = prefs.getStringSet(KEY_PERMISSIONS, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_PERMISSIONS, value).apply()

    var enabledModules: Set<String>
        get() = prefs.getStringSet(KEY_MODULES, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_MODULES, value).apply()

    var defaultWarehouseId: String
        get() = prefs.getString(KEY_DEFAULT_WAREHOUSE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DEFAULT_WAREHOUSE, value).apply()

    var lastSyncTimestamp: String?
        get() = prefs.getString(KEY_LAST_SYNC_TIME, null)
        set(value) = prefs.edit().putString(KEY_LAST_SYNC_TIME, value).apply()

    val deviceId: String
        get() {
            var id = prefs.getString(KEY_DEVICE_ID, null)
            if (id == null) {
                id = UUID.randomUUID().toString()
                prefs.edit().putString(KEY_DEVICE_ID, id).apply()
            }
            return id
        }

    val isOwner: Boolean
        get() = roles.contains("OWNER") || roles.contains("ROLE_OWNER")

    fun hasPermission(perm: String): Boolean {
        return isOwner || permissions.contains(perm)
    }

    fun isModuleEnabled(module: String): Boolean {
        return isOwner || enabledModules.contains(module)
    }

    val isLoggedIn: Boolean
        get() = !token.isNullOrBlank()

    fun savePairing(serverUrl: String, storeId: String, storeName: String?) {
        this.serverUrl = serverUrl
        this.storeId = storeId
        if (!storeName.isNullOrBlank()) {
            this.storeName = storeName
        }
        this.isPaired = true
    }

    fun unpair() {
        logout()
        prefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_STORE_ID)
            .remove(KEY_STORE_NAME)
            .putBoolean(KEY_IS_PAIRED, false)
            .apply()
        ApiClient.resetClient()
    }

    fun logout() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_FULL_NAME)
            .remove(KEY_PHONE)
            .remove(KEY_ROLES)
            .remove(KEY_PERMISSIONS)
            .remove(KEY_MODULES)
            .apply()
    }
}

object ApiClient {
    private var retrofit: Retrofit? = null
    private var currentBaseUrl: String? = null

    fun getService(context: Context): ApiService {
        val sessionManager = SessionManager(context)
        val baseUrl = sessionManager.serverUrl

        if (retrofit == null || currentBaseUrl != baseUrl) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val authInterceptor = Interceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                sessionManager.token?.let { token ->
                    requestBuilder.addHeader("Authorization", "Bearer $token")
                }
                chain.proceed(requestBuilder.build())
            }

            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(loggingInterceptor)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()

            retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            currentBaseUrl = baseUrl
        }

        return retrofit!!.create(ApiService::class.java)
    }

    fun resetClient() {
        retrofit = null
        currentBaseUrl = null
    }
}

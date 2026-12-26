package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.data.remote.RemoteConfigParser
import java.util.Locale

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

enum class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean
) {
    ENGLISH("en", "English", "English", false),
    HINDI("hi", "Hindi", "हिन्दी", false),
    BENGALI("bn", "Bengali", "বাংলা", false),
    URDU("ur", "Urdu", "اردو", true),
    ARABIC("ar", "Arabic", "العربية", true);

    companion object {
        fun fromCode(code: String): SupportedLanguage =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: ENGLISH
    }
}

object LocaleHelper {
    fun wrapContext(base: Context, languageCode: String): Context {
        val lang = SupportedLanguage.fromCode(languageCode)
        val locale = Locale.forLanguageTag(lang.code)
        Locale.setDefault(locale)
        val config = android.content.res.Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun wrapActivityContext(activity: Context, languageCode: String): Context {
        val localized = wrapContext(activity, languageCode)
        return object : ContextWrapper(activity) {
            override fun getResources() = localized.resources
            override fun getAssets() = localized.assets
        }
    }

    fun isRtlLanguage(languageCode: String): Boolean =
        SupportedLanguage.fromCode(languageCode).isRtl
}

sealed class LinkOpenResult {
    data object Opened : LinkOpenResult()
    data object NotConfigured : LinkOpenResult()
    data object InvalidUrl : LinkOpenResult()
    data class NoHandler(val url: String) : LinkOpenResult()
}

object ExternalLinkHelper {
    fun openHttpsLink(context: Context, rawUrl: String): LinkOpenResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return LinkOpenResult.NotConfigured
        val safeUrl = RemoteConfigParser.sanitizeHttpsUrl(trimmed)
        if (safeUrl.isEmpty()) return LinkOpenResult.InvalidUrl

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            LinkOpenResult.Opened
        }.getOrElse {
            LinkOpenResult.NoHandler(safeUrl)
        }
    }

    fun openEmail(context: Context, email: String, subject: String): LinkOpenResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) return LinkOpenResult.NotConfigured
        val uri = Uri.parse("mailto:$cleanEmail?subject=${Uri.encode(subject)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            LinkOpenResult.Opened
        }.getOrElse {
            LinkOpenResult.NoHandler(cleanEmail)
        }
    }

    fun deviceAbiList(): List<String> = Build.SUPPORTED_ABIS.toList()
    fun primaryAbi(): String = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "unknown" }
}

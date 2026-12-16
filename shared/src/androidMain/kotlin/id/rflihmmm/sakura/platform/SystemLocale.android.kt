package id.rflihmmm.sakura.platform

import java.util.Locale

actual fun getSystemLanguageCode(): String = Locale.getDefault().language

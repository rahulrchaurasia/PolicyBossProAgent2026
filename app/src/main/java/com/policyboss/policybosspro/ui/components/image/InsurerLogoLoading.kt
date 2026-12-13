package com.policyboss.policybosspro.ui.components.image

import coil3.Extras
import coil3.SingletonImageLoader
import coil3.getExtra
import coil3.intercept.Interceptor
import coil3.network.HttpException
import coil3.request.ErrorResult
import coil3.request.ImageResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private const val INSURER_LOGO_BASE_URL =
    "https://origin-cdnh.policyboss.com/website/UI22/images/insurer_logo/"

/** `Insurer_Logo_Name` of the quote API (e.g. `chola.png`) as a webp logo URL; null when blank. */
fun insurerWebpLogoUrl(logoName: String?): String? {
    val baseName = logoName?.trim()?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: return null
    return INSURER_LOGO_BASE_URL + baseName.replace(" ", "%20") + ".webp"
}

/** URL to load when the main logo of an image request fails. */
internal val BackupLogoUrlKey = Extras.Key<String?>(default = null)

/**
 * Loads the backup logo of a request when its main logo fails, on every screen and in PDFs.
 * A logo found missing (404) is not requested again until the app restarts.
 */
class LogoBackupInterceptor : Interceptor {

    private val missingUrls: MutableSet<String> = ConcurrentHashMap.newKeySet()

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val url = chain.request.data as? String ?: return chain.proceed()
        val backupUrl = chain.request.getExtra(BackupLogoUrlKey)?.takeIf { it != url }

        if (backupUrl != null && url in missingUrls) return load(chain, backupUrl)
        val result = load(chain, url)
        return if (result is ErrorResult && backupUrl != null) load(chain, backupUrl) else result
    }

    private suspend fun load(chain: Interceptor.Chain, url: String): ImageResult {
        val request = chain.request
        val result = if (request.data == url) {
            chain.proceed()
        } else {
            chain.withRequest(request.newBuilder().data(url).build()).proceed()
        }
        if (result is ErrorResult) {
            if ((result.throwable as? HttpException)?.response?.code == 404) missingUrls += url
            // Coil also caches error responses (e.g. a 404 page) and would keep failing from them
            withContext(Dispatchers.IO) {
                SingletonImageLoader.get(request.context).diskCache?.remove(url)
            }
        }
        return result
    }
}

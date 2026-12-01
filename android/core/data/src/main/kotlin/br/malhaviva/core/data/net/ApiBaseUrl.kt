package br.malhaviva.core.data.net

import android.content.Context
import java.net.URI

/**
 * Valida e normaliza o endereco do servidor: so https (http apenas se [allowHttp], builds de debug),
 * com host, sem query/fragmento e sem barra final. Devolve null se invalido.
 */
fun normalizeBaseUrl(
    input: String,
    allowHttp: Boolean,
): String? {
    val url = input.trim().trimEnd('/')
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val schemeOk = uri.scheme.equals("https", true) || (allowHttp && uri.scheme.equals("http", true))
    val ok = schemeOk && !uri.host.isNullOrEmpty() && uri.query == null && uri.fragment == null
    return url.takeIf { ok }
}

/** De onde vem o endereco em uso: salvo na mao, descoberto no Gist ou embutido no build. */
enum class UrlOrigin { SALVA, GIST, EMBUTIDA }

/** Fonte do endereco da API; separada para a descoberta dinamica ser testavel sem Android. */
interface BaseUrlSource {
    fun current(): String

    fun origin(): UrlOrigin

    fun save(
        input: String,
        origin: UrlOrigin = UrlOrigin.SALVA,
    ): Boolean
}

/**
 * Endereco efetivo da API: o valor salvo pelo usuario (nao secreto) ou o [default] do build. Os clientes
 * de rede chamam [current] a cada requisicao, entao uma mudanca vale sem reiniciar o app.
 */
class ApiBaseUrlStore(
    context: Context,
    private val default: String,
    private val allowHttp: Boolean,
) : BaseUrlSource {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun current(): String = prefs.getString(KEY, null)?.let { normalizeBaseUrl(it, allowHttp) } ?: default

    /** EMBUTIDA quando nao ha endereco salvo valido; senao, quem salvou (SALVA por padrao, GIST pela descoberta). */
    override fun origin(): UrlOrigin {
        val saved = prefs.getString(KEY, null)?.let { normalizeBaseUrl(it, allowHttp) }
        val stored = prefs.getString(KEY_ORIGIN, null)
        return when {
            saved == null -> UrlOrigin.EMBUTIDA
            stored == UrlOrigin.GIST.name -> UrlOrigin.GIST
            else -> UrlOrigin.SALVA
        }
    }

    /** Salva se valido; devolve false (sem alterar nada) se invalido. */
    override fun save(
        input: String,
        origin: UrlOrigin,
    ): Boolean {
        val url = normalizeBaseUrl(input, allowHttp) ?: return false
        prefs
            .edit()
            .putString(KEY, url)
            .putString(KEY_ORIGIN, origin.name)
            .apply()
        return true
    }

    fun reset() {
        prefs
            .edit()
            .remove(KEY)
            .remove(KEY_ORIGIN)
            .apply()
    }

    private companion object {
        const val PREFS = "malhaviva_server"
        const val KEY = "api_base_url"
        const val KEY_ORIGIN = "api_base_url_origin"
    }
}

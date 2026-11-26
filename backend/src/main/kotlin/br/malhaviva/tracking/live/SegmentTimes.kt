package br.malhaviva.tracking.live

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

@Serializable
private data class SegmentTimesFile(
    val versao: Int = 0,
    val trechos: List<TrechoJson> = emptyList(),
    val estacoes: List<EstacaoJson> = emptyList(),
)

@Serializable
private data class TrechoJson(
    val direcao: String,
    val de: String,
    val para: String,
    @SerialName("mediana_s") val medianaS: Double,
)

@Serializable
private data class EstacaoJson(
    val estacao: String,
    @SerialName("parado_s") val paradoS: Double,
)

/**
 * Tempos historicos medianos: viagem entre estacoes consecutivas (por sentido) e tempo parado por estacao, em
 * segundos. Tabela vazia = sem dado historico (o ETA cai na velocidade constante).
 */
class SegmentTimes private constructor(
    private val trips: Map<Triple<Direction, String, String>, Double>,
    private val dwells: Map<String, Double>,
) {
    fun isEmpty(): Boolean = trips.isEmpty()

    fun tripS(
        direction: Direction,
        from: String,
        to: String,
    ): Double? = trips[Triple(direction, from, to)]

    /** Tempo parado mediano da estacao; sem dado, 0. */
    fun dwellS(stationId: String): Double = dwells[stationId] ?: 0.0

    companion object {
        const val ENV = "MALHAVIVA_SEGMENT_TIMES"
        val EMPTY = SegmentTimes(emptyMap(), emptyMap())

        private val log = LoggerFactory.getLogger(SegmentTimes::class.java)
        private val json = Json { ignoreUnknownKeys = true }

        /** JSON invalido lanca [IllegalArgumentException]; direcao desconhecida ou tempo <= 0 sao ignorados. */
        fun parse(text: String): SegmentTimes {
            val file = json.decodeFromString<SegmentTimesFile>(text)
            val trips =
                file.trechos
                    .filter { it.medianaS > 0 }
                    .mapNotNull { t ->
                        val d = Direction.entries.firstOrNull { it.name == t.direcao } ?: return@mapNotNull null
                        Triple(d, t.de, t.para) to t.medianaS
                    }.toMap()
            val dwells = file.estacoes.filter { it.paradoS >= 0 }.associate { it.estacao to it.paradoS }
            return SegmentTimes(trips, dwells)
        }

        /** Variavel ausente, arquivo ilegivel ou JSON invalido: tabela vazia e aviso; nunca lanca. */
        fun fromEnv(
            env: (String) -> String? = System::getenv,
            read: (Path) -> String = Files::readString,
        ): SegmentTimes {
            val path = env(ENV)?.takeIf { it.isNotBlank() } ?: return EMPTY
            return try {
                parse(read(Path.of(path)))
            } catch (e: IOException) {
                log.warn("{}: nao foi possivel ler {} ({}); ETA sem tempos historicos", ENV, path, e.message)
                EMPTY
            } catch (e: IllegalArgumentException) {
                log.warn("{}: arquivo {} invalido ({}); ETA sem tempos historicos", ENV, path, e.message)
                EMPTY
            }
        }
    }
}

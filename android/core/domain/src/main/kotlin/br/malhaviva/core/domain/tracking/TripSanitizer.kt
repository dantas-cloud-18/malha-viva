package br.malhaviva.core.domain.tracking

import br.malhaviva.core.domain.checkin.Reading
import kotlin.math.abs

object PrivacyPolicy {
    /** Metros cortados no inicio da viagem (protege o ponto de partida: casa, trabalho). */
    const val TRIM_M = 300.0

    /**
     * Metros retidos no fim, que durante a viagem sao o atraso do tempo real. Menor que [TRIM_M] por decisao de
     * 10/12/2026: com 300 m a posicao chegava de 15 s a 2 min atrasada.
     */
    const val END_TRIM_M = 100.0

    /** Pontos a ate este raio de uma estacao (local publico) ficam fora do corte (trem parado nao some 300 m atras). */
    const val STATION_EXEMPT_M = 250.0
}

/**
 * Antes de enviar: descarta pontos fora do corredor e corta o inicio e o fim da viagem.
 * Viagem curta demais devolve lista vazia (nada e enviado).
 */
fun sanitizeTrip(
    readings: List<Reading>,
    route: Route,
    trimM: Double = PrivacyPolicy.TRIM_M,
    endTrimM: Double = PrivacyPolicy.END_TRIM_M,
): List<Reading> {
    // cada ponto procura o km perto do anterior; o ultimo km bom e a memoria (leitura fora do corredor nao a move)
    var lastAlong: Double? = null
    val inCorridor = mutableListOf<Pair<Reading, Projection>>()
    for (r in readings) {
        val proj = route.project(r.point, lastAlong)
        if (isLateralUsable(proj.lateralM, r.accuracyM)) {
            lastAlong = proj.alongM
            inCorridor += r to proj
        }
    }
    if (inCorridor.isEmpty()) return emptyList()
    val start = inCorridor.first().second.alongM
    val end = inCorridor.last().second.alongM
    return inCorridor
        .filter { (r, p) ->
            (abs(p.alongM - start) >= trimM && abs(p.alongM - end) >= endTrimM) ||
                route.isNearStation(r.point, PrivacyPolicy.STATION_EXEMPT_M)
        }.map { it.first }
}

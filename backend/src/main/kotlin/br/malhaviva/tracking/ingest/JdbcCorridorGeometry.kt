package br.malhaviva.tracking.ingest

import java.sql.Connection
import java.sql.ResultSet
import javax.sql.DataSource

private const val RETRY_MS = 30_000L

private const val POINTS_SQL = """
    SELECT s.segment_id, s.km_start, s.km_end, ST_Y(p.geom) AS lat, ST_X(p.geom) AS lon
    FROM track_segments s CROSS JOIN LATERAL ST_DumpPoints(s.line) p
    WHERE s.corridor_id = ?
    ORDER BY s.km_start, (p.path)[1]
"""

/**
 * Carrega o tracado de track_segments (V1) na primeira chamada. Assume km crescente do Central
 * para Santa Cruz. O along devolvido fica na escala do `km` das estacoes, interpolado entre `km_start` e `km_end`
 * do trecho que contem a projecao (ver [PolylineCorridor]). Tabela vazia: tenta de novo no maximo a cada 30 s e
 * ate la tudo e fora do corredor.
 */
class JdbcCorridorGeometry(
    private val dataSource: DataSource,
    private val corridorId: String = "RAMAL_SANTA_CRUZ",
    private val clock: () -> Long = System::currentTimeMillis,
) : CorridorGeometry {
    @Volatile
    private var state: Pair<Long, PolylineCorridor?> = 0L to null

    override fun alongTrack(
        lat: Double,
        lon: Double,
    ): Pair<Double, Double>? = current()?.alongTrack(lat, lon)

    private fun current(): PolylineCorridor? {
        val (attemptedAt, line) = state
        val now = clock()
        return if (line != null || now - attemptedAt < RETRY_MS) line else load().also { state = now to it }
    }

    private fun load(): PolylineCorridor? = dataSource.connection.use { c -> queryTrack(c) }

    private fun queryTrack(c: Connection): PolylineCorridor? {
        val rows =
            c.prepareStatement(POINTS_SQL).use { st ->
                st.setString(1, corridorId)
                st.executeQuery().use { rs -> generateSequence { if (rs.next()) TrackRow.of(rs) else null }.toList() }
            }
        val spans =
            rows.indices
                .filter { i -> i == 0 || rows[i].segmentId != rows[i - 1].segmentId }
                .map { i -> KmSpan(i, rows[i].kmStart, rows[i].kmEnd) }
        return if (rows.size >= 2) PolylineCorridor(rows.map { it.lat to it.lon }, spans) else null
    }

    private data class TrackRow(
        val segmentId: String,
        val kmStart: Double,
        val kmEnd: Double,
        val lat: Double,
        val lon: Double,
    ) {
        companion object {
            fun of(rs: ResultSet) =
                TrackRow(
                    rs.getString("segment_id"),
                    rs.getDouble("km_start"),
                    rs.getDouble("km_end"),
                    rs.getDouble("lat"),
                    rs.getDouble("lon"),
                )
        }
    }
}

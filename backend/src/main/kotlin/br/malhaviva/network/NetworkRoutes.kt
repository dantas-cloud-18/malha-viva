package br.malhaviva.network

import br.malhaviva.Problem
import io.ktor.http.CacheControl
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.cacheControl
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.util.concurrent.ConcurrentHashMap
import javax.sql.DataSource

private const val CACHE_SECONDS = 3600

private const val CORRIDORS_SQL = """
    SELECT c.corridor_id, c.name, count(*) AS station_count
    FROM corridors c JOIN corridor_stations cs ON cs.corridor_id = c.corridor_id
    GROUP BY c.corridor_id, c.name ORDER BY c.corridor_id
"""

// Estacao fisica (stations) x ramal (corridor_stations, V16): ordem, km e plataforma sao os do ramal pedido.
private const val STATIONS_SQL = """
    SELECT cs.station_id, s.name, cs.seq_order, cs.km::float8 AS km, ST_AsGeoJSON(cs.platform) AS platform
    FROM corridor_stations cs JOIN stations s ON s.station_id = cs.station_id
    WHERE cs.corridor_id = ? ORDER BY cs.seq_order
"""

private const val SEGMENTS_SQL = """
    SELECT segment_id, from_station_id, to_station_id, ST_AsGeoJSON(line) AS line
    FROM track_segments WHERE corridor_id = ? ORDER BY km_start
"""

@Serializable
data class NetworkStation(
    @SerialName("station_id")
    val stationId: String,
    val name: String,
    @SerialName("seq_order")
    val seqOrder: Int,
    val km: Double,
    val platform: JsonElement,
)

@Serializable
data class NetworkSegment(
    @SerialName("segment_id")
    val segmentId: String,
    @SerialName("from_station_id")
    val fromStationId: String,
    @SerialName("to_station_id")
    val toStationId: String,
    val line: JsonElement,
)

@Serializable
data class CorridorSummary(
    val corridor: String,
    val name: String,
    @SerialName("station_count")
    val stationCount: Int,
    val tracking: Boolean,
)

@Serializable
data class CorridorList(
    val corridors: List<CorridorSummary>,
)

@Serializable
data class CorridorNetwork(
    val corridor: String,
    val stations: List<NetworkStation>,
    val segments: List<NetworkSegment>,
)

/** Ramal semeado no banco: ID, nome e quantidade de estacoes. */
data class CorridorRef(
    val corridor: String,
    val name: String,
    val stationCount: Int,
)

/**
 * Malha estatica (muda so por migracao): carregada do banco uma vez por corredor e guardada em memoria.
 * So consulta corredores que existem na lista, para que IDs arbitrarios da URL nao virem consultas ao banco.
 */
class NetworkRepository(
    private val dataSource: DataSource,
) {
    private val cache = ConcurrentHashMap<String, CorridorNetwork>()

    @Volatile
    private var corridorRefs: List<CorridorRef> = emptyList()

    /** Ramais em ordem de ID; vazio enquanto a malha nao existir (nao fica guardado, tenta de novo). */
    fun corridors(): List<CorridorRef> = corridorRefs.ifEmpty { loadCorridors().also { corridorRefs = it } }

    fun find(corridor: String): CorridorNetwork? =
        cache[corridor]
            ?: corridor
                .takeIf { id -> corridors().any { it.corridor == id } }
                ?.let(::load)
                ?.also { cache[corridor] = it }

    private fun loadCorridors(): List<CorridorRef> =
        dataSource.connection.use { c ->
            c.prepareStatement(CORRIDORS_SQL).use { st ->
                st.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            add(
                                CorridorRef(
                                    rs.getString("corridor_id"),
                                    rs.getString("name"),
                                    rs.getInt("station_count"),
                                ),
                            )
                        }
                    }
                }
            }
        }

    private fun load(corridor: String): CorridorNetwork? =
        dataSource.connection.use { c ->
            val stations =
                c.query(STATIONS_SQL, corridor) { rs ->
                    NetworkStation(
                        rs.getString("station_id"),
                        rs.getString("name"),
                        rs.getInt("seq_order"),
                        rs.getDouble("km"),
                        Json.parseToJsonElement(rs.getString("platform")),
                    )
                }
            val segments =
                c.query(SEGMENTS_SQL, corridor) { rs ->
                    NetworkSegment(
                        rs.getString("segment_id"),
                        rs.getString("from_station_id"),
                        rs.getString("to_station_id"),
                        Json.parseToJsonElement(rs.getString("line")),
                    )
                }
            if (stations.isEmpty()) null else CorridorNetwork(corridor, stations, segments)
        }

    private fun <T> java.sql.Connection.query(
        sql: String,
        corridor: String,
        map: (java.sql.ResultSet) -> T,
    ): List<T> =
        prepareStatement(sql).use { st ->
            st.setString(1, corridor)
            st.executeQuery().use { rs -> buildList { while (rs.next()) add(map(rs)) } }
        }
}

/**
 * `GET /v1/network/corridors`: todos os ramais, com `tracking` para os de [trackedCorridors].
 * `GET /v1/network/corridors/{corridor}`: estacoes na ordem do ramal (seq_order 1 = ponta de conexao) e trechos
 * em GeoJSON.
 */
fun Route.networkRoutes(
    repository: NetworkRepository,
    trackedCorridors: Set<String>,
) {
    get("/network/corridors") {
        val corridors =
            repository.corridors().map {
                CorridorSummary(
                    it.corridor,
                    it.name,
                    it.stationCount,
                    it.corridor in trackedCorridors,
                )
            }
        call.response.cacheControl(CacheControl.MaxAge(maxAgeSeconds = CACHE_SECONDS))
        call.respond(CorridorList(corridors))
    }
    get("/network/corridors/{corridor}") {
        val network = call.parameters["corridor"]?.let(repository::find)
        if (network == null) {
            val status = HttpStatusCode.NotFound
            call.respond(status, Problem("about:blank", "Corridor not found", status.value))
        } else {
            call.response.cacheControl(CacheControl.MaxAge(maxAgeSeconds = CACHE_SECONDS))
            call.respond(network)
        }
    }
}

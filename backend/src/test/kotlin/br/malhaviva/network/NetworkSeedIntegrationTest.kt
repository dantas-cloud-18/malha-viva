package br.malhaviva.network

import br.malhaviva.module
import br.malhaviva.platform.Database
import br.malhaviva.platform.DatabaseConfig
import br.malhaviva.tracking.ingest.JdbcCorridorGeometry
import br.malhaviva.tracking.ingest.PolylineCorridor
import com.zaxxer.hikari.HikariDataSource
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val STATION_COUNT = 23
private const val MAX_STATION_OFFSET_M = 50.0
private const val SEGMENT_JOIN_TOLERANCE = 1e-9
private const val METERS_PER_KM_TEST = 1_000.0

/** Ramais da V11 + V16 e quantidade de estacoes (mapa oficial da SuperVia, conferido no OSM). */
private val EXPECTED_CORRIDORS =
    mapOf(
        "RAMAL_BELFORD_ROXO" to 19,
        "RAMAL_DEODORO" to 19,
        "RAMAL_GUAPIMIRIM" to 15,
        "RAMAL_JAPERI" to 20,
        "RAMAL_PARACAMBI" to 3,
        "RAMAL_SANTA_CRUZ" to 23,
        "RAMAL_SARACURUNA" to 20,
        "RAMAL_VILA_INHOMIRIM" to 8,
    )

/** Estacoes fisicas presentes em mais de um ramal, com o mesmo station_id. */
private val SHARED_STATIONS =
    setOf(
        "central-do-brasil",
        "sao-cristovao",
        "maracana",
        "silva-freire",
        "olimpica-engenho-de-dentro",
        "madureira",
        "deodoro",
        "triagem",
        "japeri",
        "saracuruna",
    )

/** Rede semeada pela V11 (OSM) num PostGIS 17 recem-migrado: contrato, ordem, along crescente e projecao. */
class NetworkSeedIntegrationTest {
    private val image = DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres")
    private val container = PostgreSQLContainer(image)
    private lateinit var dataSource: HikariDataSource

    @BeforeTest
    fun setUp() {
        container.start()
        dataSource = Database.connect(DatabaseConfig(container.jdbcUrl, container.username, container.password))
    }

    @AfterTest
    fun tearDown() {
        dataSource.close()
        container.stop()
    }

    private fun JsonObject.points(key: String): List<Pair<Double, Double>> =
        getValue(key)
            .jsonObject
            .getValue("coordinates")
            .jsonArray
            .let(::lonLatToLatLon)

    private fun lonLatToLatLon(coordinates: JsonArray): List<Pair<Double, Double>> =
        coordinates.map { p ->
            p.jsonArray[1].jsonPrimitive.doubleOrNull!! to
                p.jsonArray[0].jsonPrimitive.doubleOrNull!!
        }

    /** Centro do anel externo do poligono, sem o ponto de fechamento (igual ao CorridorParser do app). */
    private fun JsonObject.platformCentre(): Pair<Double, Double> {
        val ring =
            getValue("platform")
                .jsonObject
                .getValue("coordinates")
                .jsonArray[0]
                .jsonArray
                .let(::lonLatToLatLon)
        val open = ring.dropLast(1)
        return open.sumOf { it.first } / open.size to open.sumOf { it.second } / open.size
    }

    @Test
    fun `corridor endpoint returns the seeded stations in order and the track projects onto them`() =
        testApplication {
            application { module(dataSource) }
            val response = client.get("/v1/network/corridors/RAMAL_SANTA_CRUZ")
            assertEquals(HttpStatusCode.OK, response.status)
            val body = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            assertEquals("RAMAL_SANTA_CRUZ", body.getValue("corridor").jsonPrimitive.content)

            val stations = body.getValue("stations").jsonArray.map { it.jsonObject }
            assertEquals(STATION_COUNT, stations.size)
            assertEquals((1..STATION_COUNT).toList(), stations.map { it.getValue("seq_order").jsonPrimitive.int })
            assertEquals(
                "Central do Brasil",
                stations
                    .first()
                    .getValue("name")
                    .jsonPrimitive.content,
            )
            assertEquals(
                "Santa Cruz",
                stations
                    .last()
                    .getValue("name")
                    .jsonPrimitive.content,
            )
            val km = stations.map { it.getValue("km").jsonPrimitive.doubleOrNull!! }
            assertEquals(0.0, km.first())
            assertTrue(km.zipWithNext().all { (a, b) -> b > a }, "km estritamente crescente: $km")

            val segments = body.getValue("segments").jsonArray.map { it.jsonObject }
            assertEquals(STATION_COUNT - 1, segments.size)
            val ids = stations.map { it.getValue("station_id").jsonPrimitive.content }
            segments.forEachIndexed { i, s ->
                assertEquals(ids[i], s.getValue("from_station_id").jsonPrimitive.content)
                assertEquals(ids[i + 1], s.getValue("to_station_id").jsonPrimitive.content)
            }
            val lines = segments.map { it.points("line") }
            lines.zipWithNext().forEach { (a, b) ->
                assertTrue(
                    kotlin.math.abs(a.last().first - b.first().first) < SEGMENT_JOIN_TOLERANCE &&
                        kotlin.math.abs(a.last().second - b.first().second) < SEGMENT_JOIN_TOLERANCE,
                    "trechos contiguos",
                )
            }

            // along_m do tracado inteiro (Central -> Santa Cruz) e projecao do centro de cada plataforma
            val track = PolylineCorridor(lines.flatten())
            val projected = stations.map { track.alongTrack(it.platformCentre().first, it.platformCentre().second) }
            assertTrue(projected.all { it.second < MAX_STATION_OFFSET_M }, "estacao a mais de 50 m: $projected")
            assertTrue(projected.zipWithNext().all { (a, b) -> b.first > a.first }, "along_m monotonico: $projected")
            assertTrue(projected.first().first < MAX_STATION_OFFSET_M, "primeira estacao em along ~0")

            val missing = client.get("/v1/network/corridors/OUTRO")
            assertEquals(HttpStatusCode.NotFound, missing.status)
        }

    @Test
    fun `database geometry of the seeded corridor measures stations within 50 m and in increasing along`() {
        Database.migrate(dataSource)
        val geometry = JdbcCorridorGeometry(dataSource, "RAMAL_SANTA_CRUZ")
        val centres = mutableListOf<Pair<Double, Double>>()
        dataSource.connection.use { c ->
            c.createStatement().use { st ->
                st
                    .executeQuery(
                        "SELECT ST_Y(ST_Centroid(platform)) AS lat, ST_X(ST_Centroid(platform)) AS lon " +
                            "FROM stations WHERE corridor_id = 'RAMAL_SANTA_CRUZ' ORDER BY seq_order",
                    ).use { rs -> while (rs.next()) centres += rs.getDouble("lat") to rs.getDouble("lon") }
            }
        }
        assertEquals(STATION_COUNT, centres.size)
        val projected = centres.map { assertNotNull(geometry.alongTrack(it.first, it.second)) }
        assertTrue(projected.all { it.second < MAX_STATION_OFFSET_M }, "lateral > 50 m: $projected")
        assertTrue(projected.zipWithNext().all { (a, b) -> b.first > a.first }, "along crescente: $projected")
        assertTrue(centres.none { geometry.offCorridor(it.first, it.second) })
    }

    @Test
    fun `database geometry measures each station centre on the same scale as its km`() {
        Database.migrate(dataSource)
        val geometry = JdbcCorridorGeometry(dataSource, "RAMAL_SANTA_CRUZ")
        val stations = mutableListOf<Triple<String, Pair<Double, Double>, Double>>()
        dataSource.connection.use { c ->
            c.createStatement().use { st ->
                st
                    .executeQuery(
                        "SELECT station_id, km, ST_Y(ST_Centroid(platform)) AS lat, " +
                            "ST_X(ST_Centroid(platform)) AS lon " +
                            "FROM stations WHERE corridor_id = 'RAMAL_SANTA_CRUZ' ORDER BY seq_order",
                    ).use { rs ->
                        while (rs.next()) {
                            stations +=
                                Triple(
                                    rs.getString("station_id"),
                                    rs.getDouble("lat") to rs.getDouble("lon"),
                                    rs.getDouble("km"),
                                )
                        }
                    }
            }
        }
        assertEquals(STATION_COUNT, stations.size)
        val offsets =
            stations.map { (id, centre, km) ->
                val along = assertNotNull(geometry.alongTrack(centre.first, centre.second)).first
                id to kotlin.math.abs(along - km * METERS_PER_KM_TEST)
            }
        assertTrue(offsets.all { it.second <= MAX_STATION_OFFSET_M }, "km convertido x km da estacao: $offsets")
    }

    /** Confere um ramal: ordem, km crescente a partir de 0, trechos contiguos e estacoes a ate 50 m do tracado. */
    private fun assertCorridor(
        corridor: String,
        body: JsonObject,
    ): List<JsonObject> {
        assertEquals(corridor, body.getValue("corridor").jsonPrimitive.content)
        val stations = body.getValue("stations").jsonArray.map { it.jsonObject }
        val count = EXPECTED_CORRIDORS.getValue(corridor)
        assertEquals((1..count).toList(), stations.map { it.getValue("seq_order").jsonPrimitive.int }, corridor)
        val km = stations.map { it.getValue("km").jsonPrimitive.doubleOrNull!! }
        assertEquals(0.0, km.first(), corridor)
        assertTrue(km.zipWithNext().all { (a, b) -> b > a }, "$corridor: km estritamente crescente: $km")

        val segments = body.getValue("segments").jsonArray.map { it.jsonObject }
        assertEquals(count - 1, segments.size, corridor)
        val ids = stations.map { it.getValue("station_id").jsonPrimitive.content }
        segments.forEachIndexed { i, s ->
            assertEquals(ids[i], s.getValue("from_station_id").jsonPrimitive.content, corridor)
            assertEquals(ids[i + 1], s.getValue("to_station_id").jsonPrimitive.content, corridor)
        }
        val lines = segments.map { it.points("line") }
        lines.zipWithNext().forEach { (a, b) ->
            assertTrue(
                kotlin.math.abs(a.last().first - b.first().first) < SEGMENT_JOIN_TOLERANCE &&
                    kotlin.math.abs(a.last().second - b.first().second) < SEGMENT_JOIN_TOLERANCE,
                "$corridor: trechos contiguos",
            )
        }
        val track = PolylineCorridor(lines.flatten())
        val projected = stations.map { track.alongTrack(it.platformCentre().first, it.platformCentre().second) }
        assertTrue(projected.all { it.second < MAX_STATION_OFFSET_M }, "$corridor: estacao a mais de 50 m: $projected")
        assertTrue(projected.zipWithNext().all { (a, b) -> b.first > a.first }, "$corridor: along_m monotonico")
        return stations
    }

    @Test
    fun `every seeded corridor is listed and served with ordered stations on its own track`() =
        testApplication {
            application { module(dataSource) }
            val list = Json.parseToJsonElement(client.get("/v1/network/corridors").bodyAsText()).jsonObject
            val corridors = list.getValue("corridors").jsonArray.map { it.jsonObject }
            assertEquals(
                EXPECTED_CORRIDORS,
                corridors.associate {
                    it.getValue("corridor").jsonPrimitive.content to it.getValue("station_count").jsonPrimitive.int
                },
            )
            assertEquals(
                listOf("RAMAL_SANTA_CRUZ"),
                corridors.filter { it.getValue("tracking").jsonPrimitive.boolean }.map {
                    it.getValue("corridor").jsonPrimitive.content
                },
            )

            // station_id -> (ramal -> nome): estacao compartilhada = mesmo ID e mesmo nome em todos os ramais
            val uses = mutableMapOf<String, MutableMap<String, String>>()
            EXPECTED_CORRIDORS.keys.forEach { corridor ->
                val response = client.get("/v1/network/corridors/$corridor")
                assertEquals(HttpStatusCode.OK, response.status, corridor)
                val body = Json.parseToJsonElement(response.bodyAsText()).jsonObject
                assertCorridor(corridor, body).forEach {
                    uses.getOrPut(it.getValue("station_id").jsonPrimitive.content) { mutableMapOf() }[corridor] =
                        it.getValue("name").jsonPrimitive.content
                }
            }
            assertEquals(SHARED_STATIONS, uses.filterValues { it.size > 1 }.keys)
            assertTrue(uses.values.all { it.values.toSet().size == 1 }, "nome divergente entre ramais: $uses")
            assertEquals(setOf("RAMAL_SANTA_CRUZ", "RAMAL_JAPERI", "RAMAL_DEODORO"), uses.getValue("deodoro").keys)
            assertEquals(
                setOf("RAMAL_SARACURUNA", "RAMAL_VILA_INHOMIRIM", "RAMAL_GUAPIMIRIM"),
                uses.getValue("saracuruna").keys,
            )
        }

    private fun count(sql: String): Int =
        dataSource.connection.use { c ->
            c.createStatement().use { st -> st.executeQuery(sql).use { rs -> rs.next().let { rs.getInt(1) } } }
        }

    private fun insertBaseline(
        segment: String,
        direction: String,
    ) = dataSource.connection.use { c ->
        c
            .prepareStatement(
                "INSERT INTO segment_baselines (segment_id, direction, day_type, hour_of_day, travel_sec, dwell_sec) " +
                    "VALUES (?, ?, 'WEEKDAY', 8, 120, 30)",
            ).use { st ->
                st.setString(1, segment)
                st.setString(2, direction)
                st.executeUpdate()
            }
    }

    @Test
    fun `santa cruz keeps its v11 rows and baselines only accept the directions of the segment corridor`() {
        Database.migrate(dataSource)
        // corridor_stations do Santa Cruz = colunas legadas da V11, linha a linha
        assertEquals(
            0,
            count(
                "SELECT count(*) FROM stations s FULL JOIN corridor_stations cs " +
                    "ON cs.station_id = s.station_id AND cs.corridor_id = s.corridor_id " +
                    "WHERE (s.corridor_id = 'RAMAL_SANTA_CRUZ' OR cs.corridor_id = 'RAMAL_SANTA_CRUZ') " +
                    "AND (s.station_id IS NULL OR cs.station_id IS NULL OR s.seq_order <> cs.seq_order " +
                    "OR s.km <> cs.km OR NOT ST_Equals(s.platform, cs.platform))",
            ),
        )
        assertEquals(STATION_COUNT, count("SELECT count(*) FROM stations WHERE corridor_id = 'RAMAL_SANTA_CRUZ'"))
        assertEquals(
            STATION_COUNT - 1,
            count(
                "SELECT count(*) FROM track_segments " +
                    "WHERE corridor_id = 'RAMAL_SANTA_CRUZ' AND segment_id NOT LIKE '%:%'",
            ),
        )
        assertEquals(EXPECTED_CORRIDORS.size * 2, count("SELECT count(*) FROM corridor_directions"))

        insertBaseline("central-do-brasil__sao-cristovao", "CENTRAL_TO_SANTA_CRUZ")
        insertBaseline("japeri:central-do-brasil__sao-cristovao", "JAPERI_TO_CENTRAL")
        insertBaseline("paracambi:japeri__lages", "JAPERI_TO_PARACAMBI")
        assertFailsWith<java.sql.SQLException> {
            insertBaseline("japeri:central-do-brasil__sao-cristovao", "CENTRAL_TO_SANTA_CRUZ")
        }
        assertFailsWith<java.sql.SQLException> { insertBaseline("central-do-brasil__sao-cristovao", "NORTE") }
        assertEquals(3, count("SELECT count(*) FROM segment_baselines"))
    }
}

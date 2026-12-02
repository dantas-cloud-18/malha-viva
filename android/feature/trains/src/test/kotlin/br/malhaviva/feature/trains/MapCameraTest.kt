package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapCameraTest {
    private val w = 400.0
    private val h = 800.0
    private val rio = LatLon(-22.9, -43.4)

    private fun cam(
        tilt: Double = 0.0,
        bearing: Double = 0.0,
    ) = MapCam(rio.lat, rio.lon, 16.5, tilt, bearing)

    private fun screen(
        c: MapCam,
        p: Vec3,
    ) = requireNotNull(projectToScreen(camPose(c, h), p, w, h))

    @Test
    fun `map target lands on the screen centre at any tilt and bearing`() {
        listOf(cam(), cam(60.0, 0.0), cam(45.0, 123.0)).forEach { c ->
            val (x, y) = screen(c, localMeters(c, rio))
            assertEquals(w / 2, x, 1e-6)
            assertEquals(h / 2, y, 1e-6)
        }
    }

    @Test
    fun `seen from above a metre east is one map pixel scale to the right`() {
        val c = cam()
        val mpp = metersPerPixel(c.lat, c.zoom)
        val (x, y) = screen(c, Vec3(100.0, 0.0, 0.0))
        assertEquals(w / 2 + 100.0 / mpp, x, 1e-6)
        assertEquals(h / 2, y, 1e-6)
        val (_, yNorth) = screen(c, Vec3(0.0, 0.0, -100.0))
        assertEquals(h / 2 - 100.0 / mpp, yNorth, 1e-6)
    }

    @Test
    fun `bearing rotates the map so its direction points up`() {
        val (x, y) = screen(cam(bearing = 90.0), Vec3(100.0, 0.0, 0.0))
        assertEquals(w / 2, x, 1e-6)
        assertTrue(y < h / 2)
    }

    @Test
    fun `tilt pushes far ground up and shrinks it`() {
        val c = cam(tilt = 60.0)
        val mpp = metersPerPixel(c.lat, c.zoom)
        val (_, yFar) = screen(c, Vec3(0.0, 0.0, -100.0))
        val (_, yNear) = screen(c, Vec3(0.0, 0.0, 100.0))
        assertTrue(yFar < h / 2 && yNear > h / 2)
        assertTrue(h / 2 - yFar < yNear - h / 2)
        assertTrue(h / 2 - yFar < 100.0 / mpp)
    }

    @Test
    fun `point behind the camera has no screen position`() {
        val pose = camPose(cam(tilt = 60.0), h)
        assertNull(projectToScreen(pose, Vec3(pose.eye.x * 2, pose.eye.y * 2, pose.eye.z * 2), w, h))
    }

    @Test
    fun `local metres follow the mercator scale of the target`() {
        val c = cam()
        val north = localMeters(c, LatLon(rio.lat + 1_000.0 / 111_320.0, rio.lon))
        assertEquals(0.0, north.x, 1e-9)
        assertEquals(-1_000.0, north.z, 1.0)
    }
}

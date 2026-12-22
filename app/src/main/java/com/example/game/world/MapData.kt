package com.example.game.world

import com.example.game.data.MapId
import kotlin.math.max
import kotlin.math.min

enum class BlockMaterial {
    WALL,
    TERRACOTTA,
    WOOD_CRATE,
    STEEL_CONTAINER,
    CONCRETE,
    DOUBLE_DOOR
}

data class MapBlock(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val material: BlockMaterial,
    val collide: Boolean = true,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f
) {
    val cx get() = (minX + maxX) * 0.5f
    val cy get() = (minY + maxY) * 0.5f
    val cz get() = (minZ + maxZ) * 0.5f
    val sx get() = maxX - minX
    val sy get() = maxY - minY
    val sz get() = maxZ - minZ
}

data class PalmTree(val x: Float, val z: Float, val height: Float = 9.5f)
data class BombSiteZone(val label: String, val x: Float, val z: Float, val radius: Float = 5.2f)
data class SpawnPoint(val x: Float, val y: Float, val z: Float, val yaw: Float)
data class Waypoint(val x: Float, val z: Float)

data class TacticalMap(
    val id: MapId,
    val halfSize: Float,
    val blocks: List<MapBlock>,
    val propsNoCollide: List<MapBlock>, // skyline towers / arch headers above head
    val palms: List<PalmTree>,
    val siteA: BombSiteZone,
    val siteB: BombSiteZone,
    val ctSpawns: List<SpawnPoint>,
    val tSpawns: List<SpawnPoint>,
    val dmSpawns: List<SpawnPoint>,
    val waypoints: List<Waypoint>,
    val floorMat: BlockMaterial
) {
    /** Fast slab ray-vs-AABB intersection returning distance to nearest solid block or Float.MAX_VALUE. */
    fun raycast(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): Float {
        var nearest = maxDist
        val invX = if (kotlin.math.abs(dx) > 1e-5f) 1f / dx else 1e9f
        val invY = if (kotlin.math.abs(dy) > 1e-5f) 1f / dy else 1e9f
        val invZ = if (kotlin.math.abs(dz) > 1e-5f) 1f / dz else 1e9f

        for (i in blocks.indices) {
            val b = blocks[i]
            if (!b.collide) continue
            val t1 = (b.minX - ox) * invX
            val t2 = (b.maxX - ox) * invX
            val t3 = (b.minY - oy) * invY
            val t4 = (b.maxY - oy) * invY
            val t5 = (b.minZ - oz) * invZ
            val t6 = (b.maxZ - oz) * invZ

            val tMin = max(max(min(t1, t2), min(t3, t4)), min(t5, t6))
            val tMax = min(min(max(t1, t2), max(t3, t4)), max(t5, t6))
            if (tMax >= 0f && tMin <= tMax && tMin >= 0f && tMin < nearest) {
                nearest = tMin
            }
        }
        return nearest
    }

    fun hasLineOfSight(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 0.01f) return true
        val hit = raycast(x1, y1, z1, dx / dist, dy / dist, dz / dist, dist)
        return hit >= dist - 0.15f
    }

    /** Returns ground height under (x, z) allowing smooth step-up onto crates/platforms. */
    fun floorHeightAt(x: Float, z: Float, currentY: Float, radius: Float = 0.40f): Float {
        var highest = 0f
        val maxStep = currentY + 0.62f
        for (i in blocks.indices) {
            val b = blocks[i]
            if (!b.collide) continue
            if (x + radius > b.minX && x - radius < b.maxX && z + radius > b.minZ && z - radius < b.maxZ) {
                if (b.maxY <= maxStep && b.maxY > highest) {
                    highest = b.maxY
                }
            }
        }
        return highest
    }
}

object MapLibrary {
    fun build(id: MapId): TacticalMap = when (id) {
        MapId.DUST2 -> buildDust2()
        MapId.MIRAGE -> buildMirage()
        MapId.INFERNO -> buildInferno()
    }

    private fun box(cx: Float, y0: Float, cz: Float, sx: Float, sy: Float, sz: Float, mat: BlockMaterial, tr: Float = 1f, tg: Float = 1f, tb: Float = 1f) =
        MapBlock(cx - sx * 0.5f, y0, cz - sz * 0.5f, cx + sx * 0.5f, y0 + sy, cz + sz * 0.5f, mat, true, tr, tg, tb)

    private fun decor(cx: Float, y0: Float, cz: Float, sx: Float, sy: Float, sz: Float, mat: BlockMaterial, tr: Float = 1f, tg: Float = 1f, tb: Float = 1f) =
        MapBlock(cx - sx * 0.5f, y0, cz - sz * 0.5f, cx + sx * 0.5f, y0 + sy, cz + sz * 0.5f, mat, false, tr, tg, tb)

    private fun addPerimeter(blocks: MutableList<MapBlock>, props: MutableList<MapBlock>, hs: Float, wallH: Float, mat: BlockMaterial, accent: BlockMaterial) {
        blocks.add(box(0f, 0f, -hs, hs * 2f + 2f, wallH, 2.2f, mat))
        blocks.add(box(0f, 0f, hs, hs * 2f + 2f, wallH, 2.2f, mat))
        blocks.add(box(-hs, 0f, 0f, 2.2f, wallH, hs * 2f + 2f, mat))
        blocks.add(box(hs, 0f, 0f, 2.2f, wallH, hs * 2f + 2f, mat))

        // Tall architectural skyline buildings beyond perimeter so view feels massive & alive
        props.add(decor(-hs - 10f, 0f, -22f, 14f, 18f, 18f, mat, 0.96f, 0.92f, 0.86f))
        props.add(decor(-hs - 12f, 0f, 10f, 16f, 24f, 20f, accent, 0.94f, 0.88f, 0.80f))
        props.add(decor(hs + 11f, 0f, -18f, 16f, 22f, 22f, mat, 0.98f, 0.94f, 0.88f))
        props.add(decor(hs + 10f, 0f, 18f, 14f, 16f, 18f, accent, 0.92f, 0.88f, 0.82f))
        props.add(decor(-16f, 0f, -hs - 11f, 22f, 21f, 14f, accent, 0.94f, 0.90f, 0.82f))
        props.add(decor(18f, 0f, -hs - 10f, 20f, 17f, 14f, mat, 0.98f, 0.92f, 0.86f))
        props.add(decor(-20f, 0f, hs + 10f, 18f, 19f, 14f, mat, 0.94f, 0.90f, 0.82f))
        props.add(decor(20f, 0f, hs + 11f, 22f, 23f, 16f, accent, 0.96f, 0.88f, 0.80f))
    }

    private fun buildDust2(): TacticalMap {
        val hs = 38f
        val blocks = mutableListOf<MapBlock>()
        val props = mutableListOf<MapBlock>()
        addPerimeter(blocks, props, hs, 8.2f, BlockMaterial.WALL, BlockMaterial.TERRACOTTA)

        // T-Spawn ridge (South: +Z)
        blocks.add(box(-14f, 0f, 24f, 10f, 4.5f, 3f, BlockMaterial.WALL))
        blocks.add(box(14f, 0f, 24f, 10f, 4.5f, 3f, BlockMaterial.WALL))
        blocks.add(box(0f, 0f, 28f, 4f, 1.3f, 2.2f, BlockMaterial.WOOD_CRATE))

        // Mid divider walls & Iconic Mid Double Doors!
        blocks.add(box(-9.5f, 0f, 6f, 2.4f, 6.2f, 24f, BlockMaterial.WALL))
        blocks.add(box(9.5f, 0f, 8f, 2.4f, 6.2f, 18f, BlockMaterial.WALL))
        // Double doors angled gap in Mid (classic sniper peek lane!)
        blocks.add(box(-4.2f, 0f, -6f, 6.2f, 5.2f, 1.1f, BlockMaterial.DOUBLE_DOOR))
        blocks.add(box(4.6f, 0f, -6f, 5.6f, 5.2f, 1.1f, BlockMaterial.DOUBLE_DOOR))
        // Archway beam overhead across Mid doors
        props.add(decor(0f, 5.2f, -6f, 18f, 2.2f, 2.2f, BlockMaterial.WALL))

        // Mid Palm / X-Box cover
        blocks.add(box(-1.8f, 0f, 4f, 2.2f, 1.6f, 2.2f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(2.2f, 0f, 12f, 1.8f, 1.2f, 2.6f, BlockMaterial.WOOD_CRATE))

        // Long A Lane (East: +X)
        blocks.add(box(21f, 0f, 14f, 2.4f, 5.8f, 16f, BlockMaterial.WALL))
        blocks.add(box(28f, 0f, 10f, 3.8f, 2.8f, 7.5f, BlockMaterial.STEEL_CONTAINER, 0.9f, 1.0f, 0.92f))
        // Long A Corner archway
        blocks.add(box(17f, 0f, -6f, 3.2f, 5.8f, 12f, BlockMaterial.WALL))
        props.add(decor(26f, 5.2f, 10f, 14f, 1.8f, 2.4f, BlockMaterial.WALL))

        // A-Site (North-East: +X, -Z) with elevated platform & crate stacks
        blocks.add(box(25f, 0f, -23f, 16f, 0.9f, 14f, BlockMaterial.CONCRETE))
        blocks.add(box(19f, 0f, -15.5f, 4.5f, 0.45f, 2.2f, BlockMaterial.CONCRETE)) // step ramp
        blocks.add(box(24f, 0.9f, -22f, 2.3f, 2.3f, 2.3f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(26.6f, 0.9f, -22f, 1.8f, 1.3f, 1.8f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(31f, 0.9f, -26f, 2.4f, 2.6f, 2.4f, BlockMaterial.WOOD_CRATE))
        // A-Ramp barrier
        blocks.add(box(15f, 0f, -21f, 2.0f, 1.25f, 5.5f, BlockMaterial.CONCRETE))

        // B-Tunnels & B-Site (West: -X, -Z)
        blocks.add(box(-21f, 0f, 10f, 2.4f, 6.0f, 14f, BlockMaterial.WALL))
        blocks.add(box(-25f, 0f, -6f, 14f, 5.8f, 2.4f, BlockMaterial.WALL))
        props.add(decor(-26f, 5.2f, 12f, 16f, 1.8f, 10f, BlockMaterial.WALL)) // shaded tunnel roof
        // B-Site steel container & double crate stack
        blocks.add(box(-24f, 0f, -20f, 6.8f, 2.8f, 3.0f, BlockMaterial.STEEL_CONTAINER, 0.85f, 0.94f, 1.05f))
        blocks.add(box(-31f, 0f, -27f, 2.6f, 2.6f, 2.6f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(-28f, 0f, -27f, 2.0f, 1.4f, 2.0f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(-16f, 0f, -24f, 2.2f, 1.5f, 4.2f, BlockMaterial.CONCRETE))

        // CT-Spawn center arch & pillars (North: -Z)
        blocks.add(box(-2f, 0f, -28f, 4.2f, 1.4f, 2.2f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(8f, 0f, -26f, 2.4f, 5.6f, 2.4f, BlockMaterial.CONCRETE))
        blocks.add(box(-8f, 0f, -26f, 2.4f, 5.6f, 2.4f, BlockMaterial.CONCRETE))
        props.add(decor(0f, 5.4f, -26f, 18f, 1.8f, 2.6f, BlockMaterial.WALL))

        val palms = listOf(
            PalmTree(32f, 22f, 10.5f),
            PalmTree(-33f, 26f, 9.5f),
            PalmTree(33f, -4f, 11f),
            PalmTree(-33f, -33f, 10f),
            PalmTree(10f, -33f, 11.5f)
        )

        val ctSpawns = listOf(
            SpawnPoint(-4f, 0f, -31f, 0f),
            SpawnPoint(0f, 0f, -32f, 0f),
            SpawnPoint(4f, 0f, -31f, 0f),
            SpawnPoint(-8f, 0f, -33f, 0.1f),
            SpawnPoint(8f, 0f, -33f, -0.1f)
        )
        val tSpawns = listOf(
            SpawnPoint(-4f, 0f, 32f, Math.PI.toFloat()),
            SpawnPoint(0f, 0f, 33f, Math.PI.toFloat()),
            SpawnPoint(4f, 0f, 32f, Math.PI.toFloat()),
            SpawnPoint(-8f, 0f, 33f, Math.PI.toFloat() - 0.1f),
            SpawnPoint(8f, 0f, 33f, Math.PI.toFloat() + 0.1f)
        )
        val dmSpawns = listOf(
            SpawnPoint(0f, 0f, 30f, Math.PI.toFloat()),
            SpawnPoint(0f, 0f, -30f, 0f),
            SpawnPoint(30f, 0f, 0f, -Math.PI.toFloat() / 2f),
            SpawnPoint(-30f, 0f, 0f, Math.PI.toFloat() / 2f),
            SpawnPoint(28f, 0.9f, -20f, -2.2f),
            SpawnPoint(-26f, 0f, -15f, 1.8f),
            SpawnPoint(15f, 0f, 20f, -2.6f),
            SpawnPoint(-15f, 0f, 20f, 2.6f),
            SpawnPoint(0f, 0f, 0f, 0f),
            SpawnPoint(12f, 0f, -18f, 0.6f)
        )
        val waypoints = listOf(
            Waypoint(0f, 24f), Waypoint(0f, 8f), Waypoint(0f, -2f), Waypoint(0f, -14f), Waypoint(0f, -24f),
            Waypoint(26f, 24f), Waypoint(32f, 14f), Waypoint(28f, -2f), Waypoint(26f, -18f), Waypoint(22f, -25f),
            Waypoint(-24f, 24f), Waypoint(-30f, 12f), Waypoint(-18f, -10f), Waypoint(-24f, -26f),
            Waypoint(14f, -16f), Waypoint(-14f, -16f)
        )

        return TacticalMap(
            id = MapId.DUST2,
            halfSize = hs,
            blocks = blocks,
            propsNoCollide = props,
            palms = palms,
            siteA = BombSiteZone("A", 26f, -24f, 5.8f),
            siteB = BombSiteZone("B", -25f, -25f, 5.8f),
            ctSpawns = ctSpawns,
            tSpawns = tSpawns,
            dmSpawns = dmSpawns,
            waypoints = waypoints,
            floorMat = BlockMaterial.WALL
        )
    }

    private fun buildMirage(): TacticalMap {
        val hs = 38f
        val blocks = mutableListOf<MapBlock>()
        val props = mutableListOf<MapBlock>()
        addPerimeter(blocks, props, hs, 8.6f, BlockMaterial.TERRACOTTA, BlockMaterial.WALL)

        // Central Courtyard Mid Box & Window
        blocks.add(box(0f, 0f, 2f, 4.4f, 2.5f, 4.4f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(0f, 0f, -14f, 12f, 6.2f, 2.4f, BlockMaterial.TERRACOTTA))
        blocks.add(box(-12f, 0f, 0f, 2.4f, 6.0f, 18f, BlockMaterial.TERRACOTTA))
        blocks.add(box(12f, 0f, 0f, 2.4f, 6.0f, 18f, BlockMaterial.TERRACOTTA))

        // Grand decorative Palace colonnade pillars
        for (z in listOf(-8f, 0f, 8f)) {
            blocks.add(box(-22f, 0f, z, 2.0f, 6.4f, 2.0f, BlockMaterial.WALL))
            blocks.add(box(22f, 0f, z, 2.0f, 6.4f, 2.0f, BlockMaterial.WALL))
        }
        props.add(decor(-22f, 6.0f, 0f, 3.2f, 1.8f, 22f, BlockMaterial.TERRACOTTA))
        props.add(decor(22f, 6.0f, 0f, 3.2f, 1.8f, 22f, BlockMaterial.TERRACOTTA))

        // A-Site Triple Box & Firebox (East-North)
        blocks.add(box(26f, 0f, -22f, 2.5f, 2.6f, 2.5f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(28.6f, 0f, -22f, 2.2f, 1.4f, 2.2f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(26f, 0f, -24.6f, 2.2f, 1.4f, 2.2f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(33f, 0f, -28f, 4.0f, 2.8f, 4.0f, BlockMaterial.CONCRETE))
        blocks.add(box(18f, 0f, -24f, 2.2f, 1.4f, 4.6f, BlockMaterial.CONCRETE))

        // B-Site Van/Container & Bench (West-North)
        blocks.add(box(-26f, 0f, -22f, 3.2f, 2.8f, 7.2f, BlockMaterial.STEEL_CONTAINER, 0.92f, 0.94f, 1.0f))
        blocks.add(box(-19f, 0f, -27f, 2.4f, 2.0f, 2.4f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(-32f, 0f, -28f, 5.5f, 1.3f, 2.2f, BlockMaterial.WOOD_CRATE))

        // South Spawn Courtyard planters/cover
        blocks.add(box(-6f, 0f, 22f, 5f, 1.5f, 2.2f, BlockMaterial.CONCRETE))
        blocks.add(box(6f, 0f, 22f, 5f, 1.5f, 2.2f, BlockMaterial.CONCRETE))

        val palms = listOf(
            PalmTree(0f, 16f, 10f),
            PalmTree(-28f, 18f, 10.5f),
            PalmTree(28f, 18f, 10.5f),
            PalmTree(0f, -31f, 11.5f)
        )
        val ctSpawns = listOf(
            SpawnPoint(-4f, 0f, -31f, 0f), SpawnPoint(0f, 0f, -32f, 0f), SpawnPoint(4f, 0f, -31f, 0f),
            SpawnPoint(-8f, 0f, -32f, 0.1f), SpawnPoint(8f, 0f, -32f, -0.1f)
        )
        val tSpawns = listOf(
            SpawnPoint(-4f, 0f, 32f, Math.PI.toFloat()), SpawnPoint(0f, 0f, 33f, Math.PI.toFloat()),
            SpawnPoint(4f, 0f, 32f, Math.PI.toFloat()), SpawnPoint(-8f, 0f, 32f, Math.PI.toFloat()),
            SpawnPoint(8f, 0f, 32f, Math.PI.toFloat())
        )
        val dmSpawns = listOf(
            SpawnPoint(0f, 0f, 28f, Math.PI.toFloat()), SpawnPoint(0f, 0f, -26f, 0f),
            SpawnPoint(28f, 0f, 4f, -1.6f), SpawnPoint(-28f, 0f, 4f, 1.6f),
            SpawnPoint(22f, 0f, -20f, -2f), SpawnPoint(-22f, 0f, -20f, 2f),
            SpawnPoint(8f, 0f, 14f, -2.5f), SpawnPoint(-8f, 0f, 14f, 2.5f)
        )
        val waypoints = listOf(
            Waypoint(0f, 20f), Waypoint(6f, 6f), Waypoint(-6f, 6f), Waypoint(0f, -20f),
            Waypoint(28f, 20f), Waypoint(28f, 0f), Waypoint(25f, -18f), Waypoint(29f, -26f),
            Waypoint(-28f, 20f), Waypoint(-28f, 0f), Waypoint(-22f, -18f), Waypoint(-28f, -25f)
        )

        return TacticalMap(
            id = MapId.MIRAGE,
            halfSize = hs,
            blocks = blocks,
            propsNoCollide = props,
            palms = palms,
            siteA = BombSiteZone("A", 24f, -24f, 5.8f),
            siteB = BombSiteZone("B", -25f, -24f, 5.8f),
            ctSpawns = ctSpawns,
            tSpawns = tSpawns,
            dmSpawns = dmSpawns,
            waypoints = waypoints,
            floorMat = BlockMaterial.TERRACOTTA
        )
    }

    private fun buildInferno(): TacticalMap {
        val hs = 36f
        val blocks = mutableListOf<MapBlock>()
        val props = mutableListOf<MapBlock>()
        addPerimeter(blocks, props, hs, 8.8f, BlockMaterial.TERRACOTTA, BlockMaterial.WALL)

        // Central Italian Plaza Fountain (elevated step + stone center)
        blocks.add(box(0f, 0f, 0f, 6.2f, 0.7f, 6.2f, BlockMaterial.CONCRETE))
        blocks.add(box(0f, 0.7f, 0f, 2.0f, 2.3f, 2.0f, BlockMaterial.CONCRETE))

        // Banana Alley Corridor (West: -X)
        blocks.add(box(-17f, 0f, 6f, 2.8f, 6.8f, 26f, BlockMaterial.TERRACOTTA))
        blocks.add(box(-24f, 0f, 12f, 2.4f, 1.4f, 4.0f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(-26f, 0f, -4f, 2.4f, 1.4f, 2.4f, BlockMaterial.WOOD_CRATE))
        props.add(decor(-26f, 6.0f, 4f, 16f, 1.8f, 3.0f, BlockMaterial.WALL))

        // Arch & Apartments (East: +X)
        blocks.add(box(17f, 0f, 4f, 2.8f, 6.8f, 22f, BlockMaterial.WALL))
        blocks.add(box(25f, 0f, 8f, 3.2f, 2.6f, 6.8f, BlockMaterial.STEEL_CONTAINER, 1.0f, 0.90f, 0.80f))
        props.add(decor(26f, 6.0f, -8f, 16f, 1.8f, 3.0f, BlockMaterial.TERRACOTTA))

        // A-Site Courtyard crates
        blocks.add(box(24f, 0f, -22f, 2.8f, 2.4f, 2.8f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(27f, 0f, -22f, 2.0f, 1.3f, 2.0f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(15f, 0f, -20f, 2.4f, 5.6f, 2.4f, BlockMaterial.CONCRETE))

        // B-Site Stone Pillars & Double Stack
        blocks.add(box(-24f, 0f, -22f, 2.6f, 6.4f, 2.6f, BlockMaterial.CONCRETE))
        blocks.add(box(-29f, 0f, -26f, 2.4f, 2.4f, 2.4f, BlockMaterial.WOOD_CRATE))
        blocks.add(box(-20f, 0f, -26f, 3.6f, 1.6f, 2.2f, BlockMaterial.WOOD_CRATE))

        // Mid archway wall
        blocks.add(box(-6f, 0f, -15f, 5.5f, 5.5f, 2.0f, BlockMaterial.DOUBLE_DOOR))
        blocks.add(box(6f, 0f, -15f, 5.5f, 5.5f, 2.0f, BlockMaterial.DOUBLE_DOOR))
        props.add(decor(0f, 5.5f, -15f, 18f, 2.0f, 2.4f, BlockMaterial.TERRACOTTA))

        val palms = listOf(
            PalmTree(9f, 14f, 9.5f),
            PalmTree(-9f, 14f, 9.5f),
            PalmTree(30f, -12f, 11f),
            PalmTree(-30f, -12f, 11f)
        )
        val ctSpawns = listOf(
            SpawnPoint(-4f, 0f, -29f, 0f), SpawnPoint(0f, 0f, -30f, 0f), SpawnPoint(4f, 0f, -29f, 0f),
            SpawnPoint(-8f, 0f, -30f, 0f), SpawnPoint(8f, 0f, -30f, 0f)
        )
        val tSpawns = listOf(
            SpawnPoint(-4f, 0f, 29f, Math.PI.toFloat()), SpawnPoint(0f, 0f, 30f, Math.PI.toFloat()),
            SpawnPoint(4f, 0f, 29f, Math.PI.toFloat()), SpawnPoint(-8f, 0f, 30f, Math.PI.toFloat()),
            SpawnPoint(8f, 0f, 30f, Math.PI.toFloat())
        )
        val dmSpawns = listOf(
            SpawnPoint(0f, 0f, 26f, Math.PI.toFloat()), SpawnPoint(0f, 0f, -26f, 0f),
            SpawnPoint(26f, 0f, 0f, -1.6f), SpawnPoint(-26f, 0f, 0f, 1.6f),
            SpawnPoint(22f, 0f, -18f, -2f), SpawnPoint(-22f, 0f, -18f, 2f)
        )
        val waypoints = listOf(
            Waypoint(0f, 20f), Waypoint(10f, 6f), Waypoint(-10f, 6f), Waypoint(0f, -22f),
            Waypoint(26f, 20f), Waypoint(26f, -4f), Waypoint(24f, -24f),
            Waypoint(-26f, 20f), Waypoint(-26f, -4f), Waypoint(-24f, -24f)
        )

        return TacticalMap(
            id = MapId.INFERNO,
            halfSize = hs,
            blocks = blocks,
            propsNoCollide = props,
            palms = palms,
            siteA = BombSiteZone("A", 24f, -24f, 5.6f),
            siteB = BombSiteZone("B", -25f, -24f, 5.6f),
            ctSpawns = ctSpawns,
            tSpawns = tSpawns,
            dmSpawns = dmSpawns,
            waypoints = waypoints,
            floorMat = BlockMaterial.TERRACOTTA
        )
    }
}

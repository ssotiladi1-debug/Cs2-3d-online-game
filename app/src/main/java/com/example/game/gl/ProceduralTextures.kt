package com.example.game.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class TexturePair(val diffuseId: Int, val normalId: Int)

/**
 * Generates crisp 256-512px procedural PBR-style textures and matching tangent-space
 * normal maps directly in memory with mipmaps and trilinear filtering.
 */
class ProceduralTextures {
    lateinit var sandstoneWall: TexturePair
    lateinit var sandstoneFloor: TexturePair
    lateinit var woodCrate: TexturePair
    lateinit var steelContainer: TexturePair
    lateinit var concrete: TexturePair
    lateinit var doubleDoor: TexturePair
    lateinit var terracottaWall: TexturePair
    lateinit var bombSiteA: TexturePair
    lateinit var bombSiteB: TexturePair
    lateinit var palmBark: TexturePair
    lateinit var palmLeaf: TexturePair

    var smokeTex: Int = 0
    var flashTex: Int = 0
    var shadowTex: Int = 0
    var flatNormalTex: Int = 0
    var whiteTex: Int = 0

    fun initAll() {
        flatNormalTex = uploadBitmap(makeFlatNormal(), repeat = true)
        whiteTex = uploadBitmap(makeSolid(Color.WHITE), repeat = true)

        sandstoneWall = buildSandstoneWall()
        sandstoneFloor = buildCobbleFloor()
        woodCrate = buildWoodCrate()
        steelContainer = buildSteelContainer()
        concrete = buildConcrete()
        doubleDoor = buildDoubleDoor()
        terracottaWall = buildTerracottaWall()
        bombSiteA = buildBombSiteDecal("A")
        bombSiteB = buildBombSiteDecal("B")
        palmBark = buildPalmBark()
        palmLeaf = buildPalmLeaf()

        smokeTex = uploadBitmap(makeSmokePuff(), repeat = false)
        flashTex = uploadBitmap(makeMuzzleFlash(), repeat = false)
        shadowTex = uploadBitmap(makeSoftShadow(), repeat = false)
    }

    private fun makeSolid(color: Int): Bitmap {
        val b = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        b.eraseColor(color)
        return b
    }

    private fun makeFlatNormal(): Bitmap = makeSolid(Color.rgb(128, 128, 255))

    private fun buildSandstoneWall(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        val rng = Random(101)

        // Warm sunlit plaster base gradient
        val grad = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            intArrayOf(Color.rgb(220, 198, 162), Color.rgb(208, 182, 142), Color.rgb(184, 154, 114)),
            floatArrayOf(0f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint().apply { shader = grad })

        // Subtle ashlar sandstone blocks
        val p = Paint()
        val rows = 8
        val rowH = size / rows
        for (r in 0 until rows) {
            val cols = 4
            val colW = size / cols
            val offset = if (r % 2 == 0) 0 else colW / 2
            for (k in -1..cols) {
                val x = k * colW + offset
                val y = r * rowH
                val tint = rng.nextInt(-10, 11)
                p.color = Color.argb(46, (205 + tint).coerceIn(0, 255), (178 + tint).coerceIn(0, 255), (138 + tint).coerceIn(0, 255))
                p.style = Paint.Style.FILL
                c.drawRect(x + 1f, y + 1f, x + colW - 1f, y + rowH - 1f, p)
                p.color = Color.argb(72, 118, 94, 68)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                c.drawRect(x.toFloat(), y.toFloat(), (x + colW).toFloat(), (y + rowH).toFloat(), p)

                val bh = 0.6f + rng.nextFloat() * 0.25f
                for (py in y until (y + rowH).coerceAtMost(size)) {
                    for (px in x.coerceAtLeast(0) until (x + colW).coerceAtMost(size)) {
                        val isMortar = px == x || py == y || px == x + colW - 1 || py == y + rowH - 1
                        height[py * size + px] = if (isMortar) 0.15f else bh
                    }
                }
            }
        }

        // Subtle surface grain & weathering speckles
        val sp = Paint()
        for (i in 0 until 2800) {
            val x = rng.nextInt(size)
            val y = rng.nextInt(size)
            val dark = rng.nextBoolean()
            sp.color = if (dark) Color.argb(26, 95, 75, 50) else Color.argb(24, 245, 228, 198)
            c.drawCircle(x.toFloat(), y.toFloat(), rng.nextFloat() * 2.2f + 0.5f, sp)
            height[y * size + x] += if (dark) -0.14f else 0.10f
        }

        // Architectural trim band near bottom
        p.style = Paint.Style.FILL
        p.color = Color.argb(90, 148, 120, 86)
        c.drawRect(0f, size - 22f, size.toFloat(), size - 16f, p)
        p.color = Color.argb(55, 92, 72, 48)
        c.drawRect(0f, size - 10f, size.toFloat(), size.toFloat(), p)

        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 3.2f), true))
    }

    private fun buildTerracottaWall(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        val rng = Random(202)
        c.drawColor(Color.rgb(212, 168, 124))
        val p = Paint()
        val rows = 10
        val rowH = size / rows
        for (r in 0 until rows) {
            val cols = 5
            val colW = size / cols
            val off = if (r % 2 == 0) 0 else colW / 2
            for (k in -1..cols) {
                val x = k * colW + off
                val y = r * rowH
                val v = rng.nextInt(-18, 18)
                p.style = Paint.Style.FILL
                p.color = Color.rgb((196 + v).coerceIn(130, 235), (128 + v).coerceIn(85, 185), (86 + v).coerceIn(55, 145))
                c.drawRect(x + 1.5f, y + 1.5f, x + colW - 1.5f, y + rowH - 1.5f, p)
                val bh = 0.55f + rng.nextFloat() * 0.35f
                for (py in y.coerceAtLeast(0) until (y + rowH).coerceAtMost(size)) {
                    for (px in x.coerceAtLeast(0) until (x + colW).coerceAtMost(size)) {
                        val mortar = (py - y < 2) || (px - x < 2)
                        height[py * size + px] = if (mortar) 0.12f else bh
                    }
                }
            }
        }
        // Subtle stucco patchiness
        for (i in 0 until 1200) {
            val x = rng.nextInt(size)
            val y = rng.nextInt(size)
            p.color = Color.argb(24, 240, 210, 175)
            c.drawCircle(x.toFloat(), y.toFloat(), rng.nextFloat() * 4f + 1f, p)
        }
        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 3.6f), true))
    }

    private fun buildCobbleFloor(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        val rng = Random(303)
        c.drawColor(Color.rgb(168, 146, 118)) // sand mortar base
        val p = Paint()
        val grid = 8
        val cell = size / grid
        for (gy in 0 until grid) {
            val off = if (gy % 2 == 0) 0 else cell / 2
            for (gx in -1..grid) {
                val x = gx * cell + off
                val y = gy * cell
                val v = rng.nextInt(-16, 17)
                p.style = Paint.Style.FILL
                p.color = Color.rgb((196 + v).coerceIn(0, 255), (174 + v).coerceIn(0, 255), (138 + v).coerceIn(0, 255))
                c.drawRoundRect(x + 2f, y + 2f, x + cell - 2f, y + cell - 2f, 4f, 4f, p)

                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.5f
                p.color = Color.argb(70, 240, 224, 192)
                c.drawRoundRect(x + 2.5f, y + 2.5f, x + cell - 2.5f, y + cell - 2.5f, 3.5f, 3.5f, p)

                val bh = 0.65f + rng.nextFloat() * 0.25f
                for (py in y.coerceAtLeast(0) until (y + cell).coerceAtMost(size)) {
                    for (px in x.coerceAtLeast(0) until (x + cell).coerceAtMost(size)) {
                        val edge = (px - x < 3) || (py - y < 3) || (x + cell - px < 3) || (y + cell - py < 3)
                        height[py * size + px] = if (edge) 0.1f else bh
                    }
                }
            }
        }
        // Fine blown sand dust speckles
        p.style = Paint.Style.FILL
        for (i in 0 until 2400) {
            val x = rng.nextInt(size)
            val y = rng.nextInt(size)
            p.color = if (rng.nextBoolean()) Color.argb(30, 118, 98, 74) else Color.argb(26, 238, 220, 182)
            c.drawPoint(x.toFloat(), y.toFloat(), p)
            height[y * size + x] += rng.nextFloat() * 0.12f - 0.06f
        }
        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 3.8f), true))
    }

    private fun buildWoodCrate(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        val rng = Random(404)
        c.drawColor(Color.rgb(162, 118, 68))

        val p = Paint()
        // Horizontal wood planks
        val planks = 6
        val ph = size / planks
        for (i in 0 until planks) {
            val y = i * ph
            val v = rng.nextInt(-14, 15)
            p.color = Color.rgb((166 + v).coerceIn(0, 255), (122 + v).coerceIn(0, 255), (72 + v).coerceIn(0, 255))
            c.drawRect(0f, y.toFloat(), size.toFloat(), (y + ph - 2).toFloat(), p)
            // Wood grain lines
            p.color = Color.argb(40, 82, 52, 24)
            p.strokeWidth = 1.5f
            for (g in 0 until 12) {
                val gy = y + rng.nextFloat() * ph
                c.drawLine(0f, gy, size.toFloat(), gy + rng.nextFloat() * 3f - 1.5f, p)
            }
            for (py in y until (y + ph).coerceAtMost(size)) {
                val groove = py >= y + ph - 3
                for (px in 0 until size) {
                    height[py * size + px] = if (groove) 0.15f else 0.55f + (sin(px * 0.15f + i) * 0.05f)
                }
            }
        }

        // Outer frame border & diagonal cross-brace
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(128, 88, 46)
        p.strokeWidth = 26f
        c.drawRect(13f, 13f, size - 13f, size - 13f, p)
        p.strokeWidth = 18f
        c.drawLine(24f, 24f, size - 24f, size - 24f, p)

        // Inner shadow bevel
        p.color = Color.argb(110, 56, 36, 16)
        p.strokeWidth = 4f
        c.drawRect(26f, 26f, size - 26f, size - 26f, p)

        // Nails at corners
        p.style = Paint.Style.FILL
        p.color = Color.rgb(52, 48, 44)
        for (nx in listOf(14f, size - 14f)) {
            for (ny in listOf(14f, size - 14f, size / 2f)) {
                c.drawCircle(nx, ny, 3.5f, p)
            }
        }
        // Frame height boost
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (x < 26 || x > size - 26 || y < 26 || y > size - 26 || abs(x - y) < 12) {
                    height[y * size + x] = 0.90f
                }
            }
        }
        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 3.5f), true))
    }

    private fun buildSteelContainer(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(68, 92, 78))
        val p = Paint()
        val ribs = 16
        val rw = size / ribs
        for (i in 0 until ribs) {
            val x = i * rw
            val grad = LinearGradient(
                x.toFloat(), 0f, (x + rw).toFloat(), 0f,
                intArrayOf(Color.rgb(54, 74, 62), Color.rgb(92, 118, 102), Color.rgb(44, 60, 50)),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
            p.shader = grad
            c.drawRect(x.toFloat(), 0f, (x + rw).toFloat(), size.toFloat(), p)
            for (y in 0 until size) {
                for (px in x until (x + rw).coerceAtMost(size)) {
                    val u = (px - x).toFloat() / rw
                    height[y * size + px] = 0.25f + sin(u * Math.PI).toFloat() * 0.65f
                }
            }
        }
        p.shader = null
        // Top/bottom steel frame & rust weathering
        p.color = Color.rgb(46, 58, 52)
        c.drawRect(0f, 0f, size.toFloat(), 16f, p)
        c.drawRect(0f, size - 16f, size.toFloat(), size.toFloat(), p)
        val rng = Random(505)
        for (i in 0 until 400) {
            p.color = Color.argb(36, 138, 82, 42)
            c.drawCircle(rng.nextFloat() * size, size - rng.nextFloat() * 58f, rng.nextFloat() * 5f + 1f, p)
        }
        // Subtle hazard stripe band
        p.color = Color.argb(120, 215, 168, 58)
        c.drawRect(18f, 34f, 64f, 46f, p)
        c.drawRect(18f, 52f, 48f, 58f, p)
        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 4.2f), true))
    }

    private fun buildConcrete(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        val rng = Random(606)
        c.drawColor(Color.rgb(154, 152, 146))
        val p = Paint()
        for (i in 0 until 3200) {
            val x = rng.nextInt(size)
            val y = rng.nextInt(size)
            val d = rng.nextInt(-22, 22)
            p.color = Color.argb(40, 145 + d, 143 + d, 138 + d)
            c.drawCircle(x.toFloat(), y.toFloat(), rng.nextFloat() * 3f + 0.6f, p)
            height[y * size + x] = 0.5f + d * 0.015f
        }
        // Formwork panel lines
        p.color = Color.argb(75, 86, 84, 80)
        p.strokeWidth = 2f
        c.drawLine(0f, size / 2f, size.toFloat(), size / 2f, p)
        c.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), p)
        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 2.5f), true))
    }

    private fun buildDoubleDoor(): TexturePair {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val height = FloatArray(size * size)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(92, 68, 48))
        val p = Paint()
        // Vertical wooden/metal panels
        for (x in 0 until size step 16) {
            p.color = if ((x / 16) % 2 == 0) Color.rgb(104, 76, 52) else Color.rgb(88, 64, 44)
            c.drawRect(x.toFloat(), 0f, (x + 15).toFloat(), size.toFloat(), p)
        }
        // Center seam
        p.color = Color.rgb(32, 24, 18)
        c.drawRect(size / 2f - 3f, 0f, size / 2f + 3f, size.toFloat(), p)
        // Cross iron bars
        p.color = Color.rgb(64, 58, 54)
        c.drawRect(0f, 36f, size.toFloat(), 54f, p)
        c.drawRect(0f, size - 68f, size.toFloat(), size - 48f, p)
        c.drawRect(0f, 0f, 14f, size.toFloat(), p)
        c.drawRect(size - 14f, 0f, size.toFloat(), size.toFloat(), p)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val seam = abs(x - size / 2) < 4
                val bar = y in 36..54 || y in (size - 68)..(size - 48) || x < 14 || x > size - 14
                height[y * size + x] = when {
                    seam -> 0.05f
                    bar -> 0.9f
                    else -> 0.5f + ((x % 16) / 16f) * 0.1f
                }
            }
        }
        return TexturePair(uploadBitmap(bmp, true), uploadBitmap(heightToNormal(height, size, 3.8f), true))
    }

    private fun buildBombSiteDecal(letter: String): TexturePair {
        val base = buildCobbleFloor()
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(if (letter == "A") 777 else 888)
        c.drawColor(Color.rgb(186, 166, 134))
        val p = Paint()
        for (i in 0 until 800) {
            p.color = Color.argb(28, 120, 100, 74)
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 3f, p)
        }
        // Spray-painted tactical border & X + letter
        p.style = Paint.Style.STROKE
        p.strokeWidth = 14f
        p.color = Color.argb(215, 224, 52, 42)
        c.drawRect(18f, 18f, size - 18f, size - 18f, p)

        p.style = Paint.Style.FILL
        p.textSize = 148f
        p.isFakeBoldText = true
        p.textAlign = Paint.Align.CENTER
        p.color = Color.argb(230, 232, 56, 44)
        c.drawText(letter, size / 2f, size / 2f + 50f, p)
        return TexturePair(uploadBitmap(bmp, false), base.normalId)
    }

    private fun buildPalmBark(): TexturePair {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(909)
        c.drawColor(Color.rgb(122, 92, 60))
        val p = Paint()
        for (y in 0 until size step 10) {
            p.color = if ((y / 10) % 2 == 0) Color.rgb(104, 76, 48) else Color.rgb(138, 106, 72)
            c.drawRect(0f, y.toFloat(), size.toFloat(), y + 9f, p)
            p.color = Color.argb(70, 62, 44, 24)
            c.drawLine(0f, y.toFloat(), size.toFloat(), y + rng.nextFloat() * 3f, p)
        }
        return TexturePair(uploadBitmap(bmp, true), flatNormalTex)
    }

    private fun buildPalmLeaf(): TexturePair {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(74, 128, 56))
        val p = Paint().apply { strokeWidth = 3f }
        for (i in 0..size step 6) {
            p.color = if (i % 12 == 0) Color.rgb(92, 148, 66) else Color.rgb(58, 108, 44)
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
        }
        return TexturePair(uploadBitmap(bmp, true), flatNormalTex)
    }

    private fun makeSmokePuff(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(Color.argb(235, 215, 222, 228), Color.argb(175, 190, 198, 206), Color.argb(0, 175, 185, 192)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        return bmp
    }

    private fun makeMuzzleFlash(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Core hot glow
        p.shader = RadialGradient(
            cx, cx, cx,
            intArrayOf(Color.argb(255, 255, 255, 240), Color.argb(210, 255, 196, 62), Color.argb(0, 255, 120, 10)),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cx, cx, p)
        // Star spikes
        p.shader = null
        p.color = Color.argb(220, 255, 232, 160)
        for (i in 0 until 6) {
            val a = i * (Math.PI / 3.0)
            val ex = cx + cos(a).toFloat() * cx * 0.92f
            val ey = cx + sin(a).toFloat() * cx * 0.92f
            p.strokeWidth = 10f
            c.drawLine(cx, cx, ex, ey, p)
        }
        return bmp
    }

    private fun makeSoftShadow(): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(Color.argb(145, 12, 10, 8), Color.argb(72, 18, 15, 12), Color.argb(0, 0, 0, 0)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        return bmp
    }

    private fun heightToNormal(height: FloatArray, size: Int, strength: Float): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val yUp = (y - 1 + size) % size
            val yDn = (y + 1) % size
            for (x in 0 until size) {
                val xL = (x - 1 + size) % size
                val xR = (x + 1) % size
                val dX = (height[y * size + xL] - height[y * size + xR]) * strength
                val dY = (height[yUp * size + x] - height[yDn * size + x]) * strength
                val dZ = 1f
                val len = sqrt(dX * dX + dY * dY + dZ * dZ)
                val r = ((dX / len * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val g = ((dY / len * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val b = ((dZ / len * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun uploadBitmap(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }
}

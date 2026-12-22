package com.example.game.gl

import com.example.game.data.WeaponId

/**
 * Multi-part articulated 3D viewmodel weapons rendered facing -Z in camera space.
 * Includes tactical gloved hands so the first-person perspective looks crisp and authentic.
 */
class WeaponModels {
    private val cache = mutableMapOf<WeaponId, ColorMesh>()
    lateinit var c4Mesh: ColorMesh

    fun initAll() {
        cache[WeaponId.AK47] = buildAk47()
        cache[WeaponId.M4A1S] = buildM4A1S()
        cache[WeaponId.P90] = buildP90()
        cache[WeaponId.AWP] = buildAwp()
        cache[WeaponId.DEAGLE] = buildDeagle()
        cache[WeaponId.USPS] = buildUsps()
        cache[WeaponId.KNIFE] = buildKnife()
        c4Mesh = buildC4()
    }

    fun get(id: WeaponId): ColorMesh = cache[id] ?: cache[WeaponId.AK47]!!

    private fun addHands(b: ColorMeshBuilder, leftX: Float, leftY: Float, leftZ: Float, rightX: Float, rightY: Float, rightZ: Float) {
        // Tactical olive/slate gloved hands & forearm sleeves
        b.addBox(rightX, rightY, rightZ, 0.068f, 0.062f, 0.11f, 0.18f, 0.21f, 0.25f) // right glove
        b.addBox(rightX + 0.02f, rightY - 0.055f, rightZ + 0.13f, 0.075f, 0.068f, 0.20f, 0.22f, 0.26f, 0.30f) // sleeve
        b.addBox(leftX, leftY, leftZ, 0.064f, 0.058f, 0.105f, 0.18f, 0.21f, 0.25f) // left glove
        b.addBox(leftX - 0.05f, leftY - 0.05f, leftZ + 0.15f, 0.072f, 0.065f, 0.22f, 0.22f, 0.26f, 0.30f) // left sleeve
    }

    private fun buildAk47(): ColorMesh {
        val b = ColorMeshBuilder()
        // Stamped steel receiver
        b.addBox(0f, 0f, -0.05f, 0.052f, 0.072f, 0.30f, 0.20f, 0.21f, 0.23f)
        // Dust cover top ridge
        b.addBox(0f, 0.039f, -0.04f, 0.044f, 0.016f, 0.25f, 0.26f, 0.27f, 0.30f)
        // Warm laminate wood stock
        b.addBox(0f, -0.018f, 0.18f, 0.044f, 0.082f, 0.20f, 0.56f, 0.31f, 0.14f)
        // Wood handguard (lower & upper)
        b.addBox(0f, -0.008f, -0.27f, 0.046f, 0.052f, 0.17f, 0.60f, 0.33f, 0.15f)
        b.addBox(0f, 0.025f, -0.26f, 0.040f, 0.026f, 0.15f, 0.52f, 0.28f, 0.13f)
        // Barrel + gas tube + muzzle brake
        b.addCylinderZ(0f, 0.006f, -0.58f, -0.20f, 0.013f, 0.16f, 0.17f, 0.19f)
        b.addCylinderZ(0f, 0.028f, -0.44f, -0.19f, 0.010f, 0.19f, 0.20f, 0.22f)
        b.addBox(0f, 0.022f, -0.46f, 0.024f, 0.036f, 0.030f, 0.18f, 0.19f, 0.21f) // gas block
        b.addBox(0f, 0.006f, -0.60f, 0.024f, 0.024f, 0.048f, 0.12f, 0.13f, 0.14f) // muzzle slant brake
        // Front sight post
        b.addBox(0f, 0.042f, -0.54f, 0.020f, 0.046f, 0.018f, 0.15f, 0.16f, 0.18f)
        // Curved iconic steel magazine
        b.addBox(0f, -0.095f, -0.14f, 0.032f, 0.12f, 0.068f, 0.16f, 0.17f, 0.19f)
        b.addBox(0f, -0.18f, -0.17f, 0.031f, 0.08f, 0.062f, 0.14f, 0.15f, 0.17f)
        // Grip + bolt handle (brass/steel accent)
        b.addBox(0f, -0.082f, 0.04f, 0.032f, 0.10f, 0.044f, 0.42f, 0.24f, 0.11f)
        b.addBox(0.034f, 0.015f, -0.08f, 0.024f, 0.012f, 0.018f, 0.72f, 0.68f, 0.56f)
        addHands(b, -0.015f, -0.035f, -0.26f, 0.008f, -0.068f, 0.04f)
        return b.build()
    }

    private fun buildM4A1S(): ColorMesh {
        val b = ColorMeshBuilder()
        // Matte gunmetal upper/lower receiver
        b.addBox(0f, 0.002f, -0.04f, 0.050f, 0.072f, 0.28f, 0.22f, 0.24f, 0.28f)
        // Picatinny rail + holographic red-dot optic
        b.addBox(0f, 0.044f, -0.05f, 0.032f, 0.014f, 0.26f, 0.15f, 0.16f, 0.19f)
        b.addBox(0f, 0.068f, -0.02f, 0.036f, 0.038f, 0.076f, 0.16f, 0.18f, 0.22f)
        b.addBox(0f, 0.068f, -0.018f, 0.024f, 0.024f, 0.080f, 0.12f, 0.55f, 0.85f) // tinted optic glass
        // Collapsible buffer stock
        b.addCylinderZ(0f, 0.005f, 0.08f, 0.27f, 0.018f, 0.18f, 0.20f, 0.23f)
        b.addBox(0f, -0.014f, 0.26f, 0.040f, 0.095f, 0.055f, 0.17f, 0.19f, 0.22f)
        // Sleek handguard rail
        b.addCylinderZ(0f, 0.004f, -0.35f, -0.14f, 0.028f, 0.20f, 0.22f, 0.26f, 8)
        // Barrel + long matte suppressor
        b.addCylinderZ(0f, 0.004f, -0.46f, -0.34f, 0.012f, 0.16f, 0.17f, 0.20f)
        b.addCylinderZ(0f, 0.004f, -0.72f, -0.45f, 0.024f, 0.14f, 0.15f, 0.18f, 12)
        // Straight-ish tactical magazine (slightly blue-grey gunmetal)
        b.addBox(0f, -0.095f, -0.12f, 0.028f, 0.125f, 0.062f, 0.24f, 0.27f, 0.31f)
        // Pistol grip
        b.addBox(0f, -0.082f, 0.04f, 0.032f, 0.098f, 0.042f, 0.16f, 0.18f, 0.21f)
        // Front sight triangle
        b.addBox(0f, 0.040f, -0.37f, 0.018f, 0.042f, 0.020f, 0.18f, 0.20f, 0.23f)
        addHands(b, -0.012f, -0.032f, -0.25f, 0.008f, -0.068f, 0.04f)
        return b.build()
    }

    private fun buildP90(): ColorMesh {
        val b = ColorMeshBuilder()
        // Iconic compact bullpup polymer frame
        b.addBox(0f, -0.005f, -0.05f, 0.062f, 0.098f, 0.38f, 0.25f, 0.26f, 0.28f)
        // Top translucent horizontal magazine with brass rounds hint
        b.addBox(0f, 0.050f, -0.06f, 0.048f, 0.028f, 0.26f, 0.44f, 0.40f, 0.30f)
        // Forward grip curve
        b.addBox(0f, -0.048f, -0.17f, 0.042f, 0.072f, 0.050f, 0.18f, 0.19f, 0.21f)
        // Short barrel + flash hider
        b.addCylinderZ(0f, 0.012f, -0.30f, -0.22f, 0.015f, 0.16f, 0.17f, 0.19f)
        // Integrated top sight arch
        b.addBox(0f, 0.078f, -0.10f, 0.030f, 0.032f, 0.08f, 0.17f, 0.18f, 0.21f)
        addHands(b, -0.010f, -0.052f, -0.17f, 0.010f, -0.048f, 0.04f)
        return b.build()
    }

    private fun buildAwp(): ColorMesh {
        val b = ColorMeshBuilder()
        // Iconic olive-drab Accuracy International chassis
        b.addBox(0f, -0.010f, 0.02f, 0.056f, 0.080f, 0.44f, 0.30f, 0.39f, 0.24f)
        // Buttstock with dark cheek pad
        b.addBox(0f, -0.014f, 0.28f, 0.050f, 0.090f, 0.20f, 0.28f, 0.37f, 0.22f)
        b.addBox(0f, 0.036f, 0.26f, 0.044f, 0.022f, 0.14f, 0.14f, 0.15f, 0.16f)
        // Forend olive rail
        b.addBox(0f, -0.016f, -0.30f, 0.052f, 0.052f, 0.28f, 0.30f, 0.39f, 0.24f)
        // Long fluted dark steel barrel + massive muzzle brake
        b.addCylinderZ(0f, 0.018f, -0.92f, -0.14f, 0.018f, 0.15f, 0.17f, 0.20f, 12)
        b.addBox(0f, 0.018f, -0.96f, 0.042f, 0.036f, 0.080f, 0.11f, 0.12f, 0.14f)
        // High-power sniper scope + rings + blue reflective lens
        b.addBox(0f, 0.050f, -0.14f, 0.024f, 0.032f, 0.022f, 0.14f, 0.15f, 0.17f)
        b.addBox(0f, 0.050f, 0.02f, 0.024f, 0.032f, 0.022f, 0.14f, 0.15f, 0.17f)
        b.addCylinderZ(0f, 0.072f, -0.26f, 0.12f, 0.026f, 0.13f, 0.14f, 0.17f, 12)
        b.addCylinderZ(0f, 0.072f, -0.30f, -0.24f, 0.034f, 0.13f, 0.14f, 0.17f, 12)
        b.addCylinderZ(0f, 0.072f, 0.12f, 0.13f, 0.027f, 0.24f, 0.58f, 0.92f, 12) // blue coated lens
        // Bolt handle
        b.addBox(0.045f, 0.012f, 0.04f, 0.040f, 0.014f, 0.016f, 0.65f, 0.68f, 0.72f)
        // Short heavy sniper magazine
        b.addBox(0f, -0.070f, -0.10f, 0.038f, 0.068f, 0.086f, 0.15f, 0.16f, 0.18f)
        addHands(b, -0.016f, -0.042f, -0.28f, 0.012f, -0.065f, 0.08f)
        return b.build()
    }

    private fun buildDeagle(): ColorMesh {
        val b = ColorMeshBuilder()
        // Iconic heavy brushed-chrome triangular slide
        b.addBox(0f, 0.022f, -0.16f, 0.046f, 0.056f, 0.26f, 0.78f, 0.80f, 0.84f)
        b.addBox(0f, 0.054f, -0.16f, 0.034f, 0.014f, 0.25f, 0.86f, 0.88f, 0.92f)
        // Lower silver frame
        b.addBox(0f, -0.014f, -0.11f, 0.040f, 0.028f, 0.16f, 0.66f, 0.68f, 0.72f)
        // Dark grip
        b.addBox(0f, -0.066f, -0.04f, 0.038f, 0.105f, 0.058f, 0.16f, 0.17f, 0.19f)
        // Front sight
        b.addBox(0f, 0.064f, -0.26f, 0.012f, 0.018f, 0.016f, 0.18f, 0.19f, 0.20f)
        // Barrel bore shadow
        b.addCylinderZ(0f, 0.022f, -0.295f, -0.28f, 0.013f, 0.06f, 0.06f, 0.07f)
        addHands(b, -0.030f, -0.065f, -0.02f, 0.014f, -0.068f, -0.02f)
        return b.build()
    }

    private fun buildUsps(): ColorMesh {
        val b = ColorMeshBuilder()
        // Matte tactical slide
        b.addBox(0f, 0.022f, -0.12f, 0.034f, 0.040f, 0.18f, 0.22f, 0.24f, 0.27f)
        // Polymer frame & grip
        b.addBox(0f, -0.008f, -0.09f, 0.032f, 0.022f, 0.14f, 0.14f, 0.15f, 0.18f)
        b.addBox(0f, -0.062f, -0.03f, 0.030f, 0.095f, 0.048f, 0.14f, 0.15f, 0.18f)
        // Long sleek suppressor tube
        b.addCylinderZ(0f, 0.024f, -0.44f, -0.20f, 0.019f, 0.16f, 0.17f, 0.20f, 12)
        // Green glow night sight dots
        b.addBox(0f, 0.044f, -0.19f, 0.009f, 0.010f, 0.009f, 0.25f, 0.95f, 0.45f)
        addHands(b, -0.026f, -0.060f, -0.01f, 0.012f, -0.062f, -0.01f)
        return b.build()
    }

    private fun buildKnife(): ColorMesh {
        val b = ColorMeshBuilder()
        // Curved Karambit-style tactical blade with golden-amber fade edge!
        b.addBox(0f, -0.01f, -0.06f, 0.026f, 0.034f, 0.11f, 0.16f, 0.18f, 0.21f) // handle
        b.addCylinderZ(0f, -0.01f, 0.01f, 0.03f, 0.022f, 0.20f, 0.22f, 0.25f, 10) // finger ring
        b.addBox(0f, 0.002f, -0.18f, 0.008f, 0.036f, 0.16f, 0.85f, 0.88f, 0.92f) // steel blade base
        b.addBox(0f, 0.018f, -0.29f, 0.007f, 0.028f, 0.12f, 0.96f, 0.66f, 0.18f) // amber tiger fade tip
        addHands(b, -0.16f, -0.14f, -0.05f, 0.010f, -0.048f, -0.03f)
        return b.build()
    }

    private fun buildC4(): ColorMesh {
        val b = ColorMeshBuilder()
        b.addBox(0f, 0.08f, 0f, 0.34f, 0.16f, 0.24f, 0.56f, 0.52f, 0.42f)
        b.addBox(0f, 0.17f, 0f, 0.20f, 0.03f, 0.12f, 0.18f, 0.22f, 0.20f)
        b.addBox(-0.04f, 0.188f, 0f, 0.08f, 0.012f, 0.05f, 0.25f, 0.92f, 0.38f) // LCD
        b.addBox(0.06f, 0.19f, 0f, 0.028f, 0.020f, 0.028f, 0.98f, 0.18f, 0.18f) // LED
        return b.build()
    }
}

package com.example.game.gl

import com.example.game.data.Team

/**
 * Articulated multi-part 3D operator parts (rendered with separate limb transforms
 * for natural walking/running stride animation, aiming posture, and crouch height).
 */
class OperatorModel {
    lateinit var ctTorso: ColorMesh
    lateinit var tTorso: ColorMesh
    lateinit var ctHead: ColorMesh
    lateinit var tHead: ColorMesh
    lateinit var ctLeg: ColorMesh
    lateinit var tLeg: ColorMesh
    lateinit var ctArms: ColorMesh
    lateinit var tArms: ColorMesh

    fun initAll() {
        ctTorso = buildTorso(
            jacketR = 0.20f, jacketG = 0.32f, jacketB = 0.48f,
            vestR = 0.14f, vestG = 0.18f, vestB = 0.24f,
            accentR = 0.32f, accentG = 0.65f, accentB = 0.90f
        )
        tTorso = buildTorso(
            jacketR = 0.64f, jacketG = 0.50f, jacketB = 0.32f,
            vestR = 0.28f, vestG = 0.22f, vestB = 0.16f,
            accentR = 0.92f, accentG = 0.56f, accentB = 0.16f
        )
        ctHead = buildHead(isCt = true)
        tHead = buildHead(isCt = false)
        ctLeg = buildLeg(0.18f, 0.24f, 0.32f)
        tLeg = buildLeg(0.38f, 0.30f, 0.20f)
        ctArms = buildArms(0.20f, 0.32f, 0.48f)
        tArms = buildArms(0.62f, 0.48f, 0.30f)
    }

    fun torso(team: Team): ColorMesh = if (team == Team.CT) ctTorso else tTorso
    fun head(team: Team): ColorMesh = if (team == Team.CT) ctHead else tHead
    fun leg(team: Team): ColorMesh = if (team == Team.CT) ctLeg else tLeg
    fun arms(team: Team): ColorMesh = if (team == Team.CT) ctArms else tArms

    private fun buildTorso(
        jacketR: Float, jacketG: Float, jacketB: Float,
        vestR: Float, vestG: Float, vestB: Float,
        accentR: Float, accentG: Float, accentB: Float
    ): ColorMesh {
        val b = ColorMeshBuilder()
        // Main tactical chest & abdomen
        b.addBox(0f, 1.12f, 0f, 0.48f, 0.60f, 0.28f, jacketR, jacketG, jacketB)
        // Plate carrier ballistic vest
        b.addBox(0f, 1.15f, 0f, 0.52f, 0.48f, 0.33f, vestR, vestG, vestB)
        // Chest ammo pouches
        b.addBox(-0.14f, 1.03f, 0.18f, 0.10f, 0.14f, 0.06f, vestR * 1.15f, vestG * 1.15f, vestB * 1.15f)
        b.addBox(0f, 1.03f, 0.18f, 0.10f, 0.14f, 0.06f, vestR * 1.15f, vestG * 1.15f, vestB * 1.15f)
        b.addBox(0.14f, 1.03f, 0.18f, 0.10f, 0.14f, 0.06f, vestR * 1.15f, vestG * 1.15f, vestB * 1.15f)
        // Shoulder pads + team patch color for instant CS2 enemy readability
        b.addBox(-0.30f, 1.32f, 0f, 0.16f, 0.18f, 0.24f, vestR, vestG, vestB)
        b.addBox(0.30f, 1.32f, 0f, 0.16f, 0.18f, 0.24f, vestR, vestG, vestB)
        b.addBox(-0.37f, 1.32f, 0f, 0.04f, 0.10f, 0.14f, accentR, accentG, accentB)
        b.addBox(0.37f, 1.32f, 0f, 0.04f, 0.10f, 0.14f, accentR, accentG, accentB)
        // Belt & hip holster
        b.addBox(0f, 0.80f, 0f, 0.49f, 0.09f, 0.30f, 0.12f, 0.12f, 0.13f)
        // Radio backpack
        b.addBox(0f, 1.16f, -0.22f, 0.28f, 0.38f, 0.12f, vestR * 0.9f, vestG * 0.9f, vestB * 0.9f)
        return b.build()
    }

    private fun buildHead(isCt: Boolean): ColorMesh {
        val b = ColorMeshBuilder()
        // Neck
        b.addBox(0f, 1.44f, 0f, 0.18f, 0.12f, 0.18f, 0.16f, 0.16f, 0.18f)
        // Face / Balaclava sphere
        if (isCt) {
            b.addSphere(0f, 1.60f, 0f, 0.17f, 0.20f, 0.18f, 0.15f, 0.17f, 0.20f)
            // Tactical blue-tinted goggles visor
            b.addBox(0f, 1.62f, 0.15f, 0.26f, 0.09f, 0.08f, 0.28f, 0.68f, 0.96f)
            // Ballistic helmet dome
            b.addSphere(0f, 1.67f, -0.01f, 0.21f, 0.17f, 0.21f, 0.18f, 0.26f, 0.36f)
            // NVG mount
            b.addBox(0f, 1.72f, 0.19f, 0.08f, 0.07f, 0.06f, 0.12f, 0.14f, 0.16f)
        } else {
            b.addSphere(0f, 1.60f, 0f, 0.17f, 0.20f, 0.18f, 0.72f, 0.56f, 0.42f)
            // Desert keffiyeh wrap & amber headband
            b.addSphere(0f, 1.69f, -0.01f, 0.20f, 0.13f, 0.20f, 0.86f, 0.76f, 0.60f)
            b.addBox(0f, 1.64f, 0f, 0.38f, 0.06f, 0.38f, 0.85f, 0.42f, 0.12f)
            // Sunglasses
            b.addBox(0f, 1.60f, 0.16f, 0.22f, 0.06f, 0.05f, 0.10f, 0.10f, 0.12f)
        }
        return b.build()
    }

    private fun buildLeg(r: Float, g: Float, bCol: Float): ColorMesh {
        val b = ColorMeshBuilder()
        // Built with pivot at hip (0, 0, 0), hanging down -0.78m
        b.addBox(0f, -0.22f, 0f, 0.19f, 0.42f, 0.21f, r, g, bCol) // thigh
        b.addBox(0f, -0.44f, 0.08f, 0.16f, 0.12f, 0.08f, 0.12f, 0.13f, 0.14f) // knee pad
        b.addBox(0f, -0.58f, 0f, 0.16f, 0.32f, 0.18f, r * 0.9f, g * 0.9f, bCol * 0.9f) // calf
        b.addBox(0f, -0.74f, 0.05f, 0.18f, 0.14f, 0.28f, 0.13f, 0.12f, 0.11f) // tactical boot
        return b.build()
    }

    private fun buildArms(r: Float, g: Float, bCol: Float): ColorMesh {
        val b = ColorMeshBuilder()
        // Right arm extending forward aiming weapon (+Z)
        b.addBox(0.32f, 1.24f, 0.18f, 0.14f, 0.14f, 0.38f, r, g, bCol)
        // Left arm angled across holding handguard
        b.addBox(-0.20f, 1.20f, 0.28f, 0.14f, 0.14f, 0.46f, r, g, bCol)
        // 3rd-person rifle held forward along +Z
        b.addBox(0.06f, 1.22f, 0.46f, 0.07f, 0.11f, 0.72f, 0.16f, 0.17f, 0.19f)
        b.addBox(0.06f, 1.22f, 0.28f, 0.07f, 0.09f, 0.22f, 0.48f, 0.28f, 0.14f) // stock accent
        b.addBox(0.06f, 1.12f, 0.44f, 0.05f, 0.15f, 0.08f, 0.13f, 0.14f, 0.16f) // mag
        b.addCylinderZ(0.06f, 1.24f, 0.78f, 1.05f, 0.020f, 0.14f, 0.15f, 0.17f, 8) // barrel
        return b.build()
    }
}

package com.example.game.gl

import android.opengl.GLES20

class ShaderProgram(vertexSource: String, fragmentSource: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(programId)
            GLES20.glDeleteProgram(programId)
            throw RuntimeException("Shader link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun attr(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    fun delete() {
        GLES20.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }
}

object Shaders {
    const val WORLD_VERTEX = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;
        attribute vec3 aTangent;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vTexCoord;
        varying vec3 vTangent;
        varying float vDist;

        void main() {
            vec4 world = uModel * vec4(aPosition, 1.0);
            vWorldPos = world.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vTangent = normalize(mat3(uModel) * aTangent);
            vTexCoord = aTexCoord;
            gl_Position = uMVP * vec4(aPosition, 1.0);
            vDist = length(gl_Position.xyz);
        }
    """

    const val WORLD_FRAGMENT = """
        precision highp float;

        uniform sampler2D uDiffuse;
        uniform sampler2D uNormalMap;
        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyColor;
        uniform vec3 uGroundColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uSpecStrength;
        uniform float uShininess;
        uniform vec3 uTint;
        uniform vec3 uFlashPos;
        uniform float uFlashIntensity;
        uniform float uBumpStrength;
        uniform float uEnableAO;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vTexCoord;
        varying vec3 vTangent;
        varying float vDist;

        void main() {
            vec4 tex = texture2D(uDiffuse, vTexCoord);
            if (tex.a < 0.25) discard;
            vec3 albedo = tex.rgb * uTint;

            // Tangent-space normal mapping
            vec3 N = normalize(vNormal);
            vec3 T = normalize(vTangent - N * dot(N, vTangent));
            vec3 B = normalize(cross(N, T));
            vec3 mapN = texture2D(uNormalMap, vTexCoord).xyz * 2.0 - 1.0;
            mapN.xy *= uBumpStrength;
            vec3 worldN = normalize(T * mapN.x + B * mapN.y + N * mapN.z);

            vec3 L = normalize(uSunDir);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 H = normalize(L + V);

            // Hemisphere GI bounce lighting (Source 2 crisp sunlit look)
            float hemi = worldN.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * 0.58;

            // Soft ground contact ambient occlusion darkening near floor
            if (uEnableAO > 0.5) {
                float ao = mix(0.62, 1.0, smoothstep(0.0, 1.35, vWorldPos.y));
                ambient *= ao;
            }

            // Directional Sun Diffuse + warm wrap
            float ndl = max(dot(worldN, L), 0.0);
            float wrap = max((dot(worldN, L) + 0.18) / 1.18, 0.0);
            vec3 diffuse = uSunColor * (ndl * 0.85 + wrap * 0.15);

            // Blinn-Phong Specular
            float spec = pow(max(dot(worldN, H), 0.0), uShininess) * uSpecStrength * ndl;
            vec3 specular = uSunColor * spec;

            // Subtle Fresnel sky reflection sheen
            float fresnel = pow(1.0 - max(dot(worldN, V), 0.0), 4.0) * uSpecStrength * 0.22;
            specular += uSkyColor * fresnel;

            // Dynamic muzzle flash point light
            vec3 flashLight = vec3(0.0);
            if (uFlashIntensity > 0.01) {
                vec3 fVec = uFlashPos - vWorldPos;
                float fDist = length(fVec);
                float att = 1.0 / (1.0 + 0.14 * fDist * fDist);
                float fNdl = max(dot(worldN, fVec / max(fDist, 0.001)), 0.0);
                flashLight = vec3(1.0, 0.72, 0.30) * (fNdl * att * uFlashIntensity * 2.2);
            }

            vec3 lit = albedo * (ambient + diffuse + flashLight) + specular;

            // Slight ACES-inspired filmic contrast & tone mapping
            lit = (lit * (2.51 * lit + 0.03)) / (lit * (2.43 * lit + 0.59) + 0.14);

            // Atmospheric golden-hour distance fog
            float fogFactor = 1.0 - exp(-pow(vDist * uFogDensity, 1.6));
            fogFactor = clamp(fogFactor, 0.0, 0.88);
            vec3 finalColor = mix(lit, uFogColor, fogFactor);

            gl_FragColor = vec4(finalColor, tex.a);
        }
    """

    const val OBJECT_VERTEX = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec3 aColor;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;

        void main() {
            vec4 world = uModel * vec4(aPosition, 1.0);
            vWorldPos = world.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vColor = aColor;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    const val OBJECT_FRAGMENT = """
        precision highp float;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyColor;
        uniform vec3 uGroundColor;
        uniform vec3 uTint;
        uniform float uSpecStrength;
        uniform float uShininess;
        uniform float uMetallic;
        uniform float uRimStrength;
        uniform float uFlashIntensity;
        uniform vec3 uFlashColor;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;

        void main() {
            vec3 N = normalize(vNormal);
            vec3 L = normalize(uSunDir);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 H = normalize(L + V);

            vec3 albedo = vColor * uTint;

            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * 0.62;
            float ndl = max(dot(N, L), 0.0);
            vec3 diffuse = uSunColor * (ndl * 0.85 + 0.15);

            // Metallic specular highlights
            vec3 specColor = mix(vec3(1.0), albedo, uMetallic);
            float spec = pow(max(dot(N, H), 0.0), uShininess) * uSpecStrength * (0.3 + 0.7 * ndl);

            // Crisp Fresnel rim light so weapons & operators pop cleanly against sunlit walls
            float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * uRimStrength;
            vec3 rimLight = mix(uSkyColor, uSunColor, 0.45) * rim;

            // Muzzle flash wash on gun & nearby character
            vec3 flash = uFlashColor * (uFlashIntensity * (0.4 + 0.6 * max(dot(N, vec3(0.0, 0.2, -1.0)), 0.0)));

            vec3 col = albedo * (ambient + diffuse + flash) + specColor * spec + rimLight;
            col = (col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14);

            gl_FragColor = vec4(col, 1.0);
        }
    """

    const val SKY_VERTEX = """
        uniform mat4 uMVP;
        attribute vec3 aPosition;
        varying vec3 vDir;
        void main() {
            vDir = normalize(aPosition);
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    const val SKY_FRAGMENT = """
        precision highp float;
        uniform vec3 uSunDir;
        uniform float uTime;
        uniform vec3 uHorizonColor;
        uniform vec3 uZenithColor;
        varying vec3 vDir;

        float hash(vec2 p) {
            return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
        }

        float noise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            vec2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash(i + vec2(0.0, 0.0)), hash(i + vec2(1.0, 0.0)), u.x),
                mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
                u.y
            );
        }

        float fbm(vec2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 4; i++) {
                v += a * noise(p);
                p *= 2.05;
                a *= 0.5;
            }
            return v;
        }

        void main() {
            vec3 d = normalize(vDir);
            vec3 s = normalize(uSunDir);

            float h = clamp(d.y, 0.0, 1.0);
            vec3 sky = mix(uHorizonColor, uZenithColor, pow(h, 0.55));

            // Warm dusty horizon haze band
            float band = exp(-abs(d.y) * 7.5);
            sky = mix(sky, vec3(0.95, 0.85, 0.68), band * 0.52);

            // Soft procedural sunlit clouds
            if (d.y > 0.03) {
                vec2 cloudUV = d.xz / (d.y + 0.18) * 1.45 + vec2(uTime * 0.008, uTime * 0.004);
                float c = fbm(cloudUV);
                float cloudMask = smoothstep(0.47, 0.78, c) * smoothstep(0.03, 0.25, d.y);
                vec3 cloudLit = mix(vec3(0.84, 0.87, 0.94), vec3(1.0, 0.94, 0.82), pow(max(dot(d, s), 0.0), 2.0));
                sky = mix(sky, cloudLit, cloudMask * 0.68);
            }

            // Glowing golden sun disc + soft halo scattering
            float sunAmt = max(dot(d, s), 0.0);
            sky += vec3(1.0, 0.86, 0.60) * pow(sunAmt, 14.0) * 0.45;
            sky += vec3(1.0, 0.94, 0.78) * pow(sunAmt, 380.0) * 1.65;

            // Ground lower hemisphere fallback
            if (d.y < 0.0) {
                sky = mix(uHorizonColor * 0.78, vec3(0.42, 0.36, 0.28), clamp(-d.y * 4.0, 0.0, 1.0));
            }

            gl_FragColor = vec4(sky, 1.0);
        }
    """

    const val PARTICLE_VERTEX = """
        uniform mat4 uMVP;
        attribute vec3 aPosition;
        attribute vec2 aTexCoord;
        varying vec2 vTexCoord;
        void main() {
            vTexCoord = aTexCoord;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """

    const val PARTICLE_FRAGMENT = """
        precision mediump float;
        uniform sampler2D uTexture;
        uniform vec4 uColor;
        varying vec2 vTexCoord;
        void main() {
            vec4 tex = texture2D(uTexture, vTexCoord);
            gl_FragColor = tex * uColor;
        }
    """
}

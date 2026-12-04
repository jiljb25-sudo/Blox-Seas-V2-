package com.example.engine

import android.opengl.GLES20
import android.util.Log

class WorldShader {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val aTexCoord: Int
    val aColor: Int
    val uMVPMatrix: Int
    val uModelMatrix: Int
    val uTexture: Int
    val uUseTexture: Int
    val uTintColor: Int
    val uLightDir: Int
    val uCameraPos: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uSpecStrength: Int

    init {
        programId = ShaderUtils.createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoord = GLES20.glGetAttribLocation(programId, "aTexCoord")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        uMVPMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uTexture = GLES20.glGetUniformLocation(programId, "uTexture")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uTintColor = GLES20.glGetUniformLocation(programId, "uTintColor")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uSpecStrength = GLES20.glGetUniformLocation(programId, "uSpecStrength")
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            attribute vec4 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            varying vec4 vColor;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vTexCoord = aTexCoord;
                vColor = aColor;
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform float uUseTexture;
            uniform vec4 uTintColor;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uSpecStrength;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            varying vec4 vColor;
            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);

                vec4 texCol = mix(vec4(1.0), texture2D(uTexture, vTexCoord), uUseTexture);
                vec4 baseCol = texCol * vColor * uTintColor;

                // Two-tone anime/realistic hemisphere ambient + warm sun diffuse
                float hemi = N.y * 0.5 + 0.5;
                vec3 skyAmbient = vec3(0.46, 0.64, 0.82);
                vec3 groundAmbient = vec3(0.30, 0.27, 0.24);
                vec3 ambient = mix(groundAmbient, skyAmbient, hemi) * 0.62;

                float ndotl = max(dot(N, L), 0.0);
                // Crisp slightly stylized diffuse ramp
                float diffuseTerm = smoothstep(0.0, 0.15, ndotl) * 0.25 + ndotl * 0.75;
                vec3 sunLight = vec3(1.05, 0.98, 0.86) * diffuseTerm * 0.85;

                // Subtle rim light + Blinn-Phong specular
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 28.0) * uSpecStrength;
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.14;

                vec3 litColor = baseCol.rgb * (ambient + sunLight) + vec3(1.0, 0.96, 0.88) * spec + vec3(0.45, 0.85, 1.0) * rim;

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.6)), 0.0, 1.0);
                vec3 finalRgb = mix(litColor, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, baseCol.a);
            }
        """
    }
}

class WaterShader {
    val programId: Int
    val aPosition: Int
    val aDepth: Int
    val uMVPMatrix: Int
    val uTime: Int
    val uLightDir: Int
    val uCameraPos: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uHighQuality: Int

    init {
        programId = ShaderUtils.createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aDepth = GLES20.glGetAttribLocation(programId, "aDepth")
        uMVPMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uHighQuality = GLES20.glGetUniformLocation(programId, "uHighQuality")
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform float uTime;
            attribute vec3 aPosition;
            attribute float aDepth;
            varying vec3 vWorldPos;
            varying float vDepth;
            varying float vWaveH;
            void main() {
                float wave1 = sin(aPosition.x * 0.24 + uTime * 1.9) * cos(aPosition.z * 0.20 + uTime * 1.4) * 0.16;
                float wave2 = sin((aPosition.x + aPosition.z) * 0.42 - uTime * 2.5) * 0.07;
                float amp = clamp(aDepth * 0.45, 0.15, 1.0);
                float h = (wave1 + wave2) * amp;
                vec3 displaced = vec3(aPosition.x, aPosition.y + h, aPosition.z);
                vWorldPos = displaced;
                vDepth = aDepth;
                vWaveH = h;
                gl_Position = uMVPMatrix * vec4(displaced, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform float uTime;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uHighQuality;
            varying vec3 vWorldPos;
            varying float vDepth;
            varying float vWaveH;
            void main() {
                // Analytical surface normal from ripples
                float nx = cos(vWorldPos.x * 0.45 + uTime * 2.1) * 0.12 + sin(vWorldPos.z * 0.7 - uTime * 1.8) * 0.06;
                float nz = sin(vWorldPos.z * 0.42 + uTime * 1.7) * 0.12 + cos(vWorldPos.x * 0.6 + uTime * 2.2) * 0.06;
                vec3 N = normalize(vec3(nx, 1.0, nz));
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);

                vec3 shallowCol = vec3(0.14, 0.78, 0.82);
                vec3 midCol = vec3(0.04, 0.46, 0.70);
                vec3 deepCol = vec3(0.02, 0.22, 0.44);

                float shallowMix = smoothstep(0.0, 2.2, vDepth);
                float deepMix = smoothstep(2.0, 5.8, vDepth);
                vec3 waterCol = mix(shallowCol, midCol, shallowMix);
                waterCol = mix(waterCol, deepCol, deepMix);

                // Caustic / ripple shimmer
                float ripple = sin(vWorldPos.x * 1.1 + uTime * 2.4) * sin(vWorldPos.z * 1.1 - uTime * 2.0);
                waterCol += vec3(0.05, 0.10, 0.12) * max(ripple, 0.0) * uHighQuality;

                // Fresnel sky reflection
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.2);
                vec3 skyRefl = vec3(0.55, 0.85, 0.98);
                waterCol = mix(waterCol, skyRefl, fresnel * 0.55);

                // Sun specular sparkle
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 72.0) * 1.15;
                waterCol += vec3(1.0, 0.96, 0.82) * spec;

                // Shoreline foam
                float foamBand = 1.0 - smoothstep(0.0, 0.75, vDepth + sin(vWorldPos.x * 0.6 + uTime * 2.2) * 0.18);
                float alpha = mix(0.76, 0.94, smoothstep(0.0, 2.5, vDepth));
                waterCol = mix(waterCol, vec3(0.95, 0.98, 1.0), foamBand * 0.82);
                alpha = max(alpha, foamBand * 0.90);

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.6)), 0.0, 1.0);
                vec3 finalRgb = mix(waterCol, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, alpha);
            }
        """
    }
}

class SkyShader {
    val programId: Int
    val aPosition: Int
    val uVPMatrix: Int
    val uLightDir: Int

    init {
        programId = ShaderUtils.createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uVPMatrix = GLES20.glGetUniformLocation(programId, "uVPMatrix")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uVPMatrix;
            attribute vec3 aPosition;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPosition);
                gl_Position = uVPMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            varying vec3 vDir;
            void main() {
                vec3 dir = normalize(vDir);
                float h = clamp(dir.y, 0.0, 1.0);
                vec3 horizon = vec3(0.68, 0.89, 0.98);
                vec3 midSky = vec3(0.24, 0.63, 0.93);
                vec3 zenith = vec3(0.07, 0.29, 0.64);
                vec3 col = mix(horizon, midSky, smoothstep(0.0, 0.35, h));
                col = mix(col, zenith, smoothstep(0.28, 0.95, h));

                float sunDot = max(dot(dir, normalize(uLightDir)), 0.0);
                col += vec3(1.0, 0.90, 0.68) * pow(sunDot, 16.0) * 0.35;
                col += vec3(1.0, 0.98, 0.90) * smoothstep(0.9965, 0.9992, sunDot);
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}

class UnlitEffectShader {
    val programId: Int
    val aPosition: Int
    val uMVPMatrix: Int
    val uColor: Int

    init {
        programId = ShaderUtils.createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uMVPMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            attribute vec3 aPosition;
            void main() {
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}

object ShaderUtils {
    private const val TAG = "BloxSeasShader"

    fun createProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(program)}")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}

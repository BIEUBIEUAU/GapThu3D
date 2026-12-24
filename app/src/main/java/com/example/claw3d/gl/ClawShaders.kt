package com.example.claw3d.gl

import android.opengl.GLES20

/**
 * Custom GLSL ES 2.0 shaders delivering crisp Blinn-Phong specular shading,
 * hemisphere ambient bounce, soft rim lighting for plush silhouettes, and translucent glass reflections.
 */
object ClawShaders {

    const val VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        varying vec3 vWorldNormal;
        varying vec3 vWorldPos;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val FRAGMENT_SHADER = """
        precision mediump float;
        uniform vec4 uColor;
        uniform vec3 uLightDir;
        uniform vec3 uCameraPos;
        uniform float uAmbient;
        uniform float uSpecular;
        uniform float uShininess;
        uniform float uRimStrength;
        uniform float uEmissive;
        varying vec3 vWorldNormal;
        varying vec3 vWorldPos;
        void main() {
            vec3 n = normalize(vWorldNormal);
            vec3 l = normalize(uLightDir);
            vec3 v = normalize(uCameraPos - vWorldPos);
            vec3 h = normalize(l + v);

            float ndl = max(dot(n, l), 0.0);
            // Warm key + soft cool bounce from cabinet interior
            float fill = max(dot(n, normalize(vec3(-0.6, 0.35, -0.5))), 0.0) * 0.28;
            float hemi = n.y * 0.14 + 0.14;
            float diff = ndl * 0.72 + fill + hemi;

            float spec = 0.0;
            if (ndl > 0.0 && uSpecular > 0.001) {
                spec = pow(max(dot(n, h), 0.0), uShininess) * uSpecular;
            }

            float rim = pow(1.0 - max(dot(n, v), 0.0), 2.4) * uRimStrength;

            vec3 lit = uColor.rgb * (uAmbient + diff + uEmissive)
                     + vec3(1.0, 0.98, 0.95) * spec
                     + mix(uColor.rgb, vec3(1.0), 0.55) * rim;
            gl_FragColor = vec4(clamp(lit, 0.0, 1.0), uColor.a);
        }
    """

    fun createProgram(vertexSource: String = VERTEX_SHADER, fragmentSource: String = FRAGMENT_SHADER): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            throw RuntimeException("Shader link failed: $log")
        }
        return program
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

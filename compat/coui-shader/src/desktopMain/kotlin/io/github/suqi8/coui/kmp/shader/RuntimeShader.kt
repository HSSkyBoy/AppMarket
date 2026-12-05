package io.github.suqi8.coui.kmp.shader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader

/**
 * ABI-compatible desktop shim of `io.github.suqi8.coui.kmp.shader.RuntimeShader`
 * for `coui-shader-desktop:2.1.0` rebuilt against Compose Multiplatform 1.12.0 / Skiko 0.150.1.
 */
interface RuntimeShader {
    fun setFloatUniform(name: String, value: Float)

    fun setFloatUniform(name: String, value1: Float, value2: Float)

    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float)

    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float)

    fun setFloatUniform(name: String, values: FloatArray)

    fun setIntUniform(name: String, value: Int)

    fun setIntUniform(name: String, value1: Int, value2: Int)

    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int)

    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int)

    fun setIntUniform(name: String, values: IntArray)

    fun setColorUniform(name: String, color: Color)

    fun setInputShader(name: String, shader: Shader)
}

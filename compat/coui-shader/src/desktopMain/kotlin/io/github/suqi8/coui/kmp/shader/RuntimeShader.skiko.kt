package io.github.suqi8.coui.kmp.shader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.skiaShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val effectCacheLock = Any()
private val effectCache = mutableMapOf<String, RuntimeEffect>()

fun isRuntimeShaderSupported(): Boolean = true

fun RuntimeShader(shaderString: String): RuntimeShader {
    return SkikoRuntimeShader(RuntimeShaderBuilder(obtainRuntimeEffect(shaderString)))
}

private fun obtainRuntimeEffect(shaderString: String): RuntimeEffect =
    synchronized(effectCacheLock) {
        effectCache.getOrPut(shaderString) {
            RuntimeEffect.makeForShader(shaderString)
        }
    }

internal class SkikoRuntimeShader(
    val shader: RuntimeShaderBuilder,
) : RuntimeShader {
    override fun setFloatUniform(name: String, value: Float) {
        shader.uniform(name, value)
    }

    override fun setFloatUniform(name: String, value1: Float, value2: Float) {
        shader.uniform(name, value1, value2)
    }

    override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float) {
        shader.uniform(name, value1, value2, value3)
    }

    override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float) {
        shader.uniform(name, value1, value2, value3, value4)
    }

    override fun setFloatUniform(name: String, values: FloatArray) {
        shader.uniform(name, values)
    }

    override fun setIntUniform(name: String, value: Int) {
        shader.uniform(name, value)
    }

    override fun setIntUniform(name: String, value1: Int, value2: Int) {
        shader.uniform(name, value1, value2)
    }

    override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int) {
        shader.uniform(name, value1, value2, value3)
    }

    override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int) {
        shader.uniform(name, value1, value2, value3, value4)
    }

    override fun setIntUniform(name: String, values: IntArray) {
        val floatValues = FloatArray(values.size) { index -> values[index].toFloat() }
        shader.uniform(name, floatValues)
    }

    override fun setColorUniform(name: String, color: Color) {
        val srgb = color.convert(ColorSpaces.Srgb)
        val alpha = srgb.alpha
        shader.uniform(
            name,
            srgb.red * alpha,
            srgb.green * alpha,
            srgb.blue * alpha,
            alpha,
        )
    }

    override fun setInputShader(name: String, shader: Shader) {
        this.shader.child(name, shader.skiaShader)
    }
}

fun RuntimeShader.asComposeShader(): Shader = asSkikoRuntimeShader().makeShader().asComposeShader()

fun RuntimeShader.asBrush(): ShaderBrush = ShaderBrush(asComposeShader())

fun RuntimeShader.asSkikoRuntimeShader(): RuntimeShaderBuilder = (this as SkikoRuntimeShader).shader

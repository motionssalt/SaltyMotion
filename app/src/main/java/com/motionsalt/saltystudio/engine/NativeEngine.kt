package com.motionsalt.saltystudio.engine

/** The shared C++ engine (engine/). Every call except [validate] needs the GL thread. */
object NativeEngine {
    init {
        System.loadLibrary("saltyjni")
    }

    external fun validate(json: ByteArray): ByteArray?
    external fun create(): Long
    external fun init(handle: Long): ByteArray?
    external fun setProject(handle: Long, json: ByteArray): ByteArray?
    external fun setFrame(handle: Long, clipId: ByteArray, texture: Int, matrix: FloatArray, width: Int, height: Int, external: Boolean)
    external fun clearFrames(handle: Long)
    external fun render(handle: Long, time: Double, width: Int, height: Int, fbo: Int, flipY: Boolean): ByteArray?
    external fun destroy(handle: Long)

    /** Returns null if the project is valid, otherwise a readable message. */
    fun check(json: String): String? = validate(json.toByteArray())?.decodeToString()
}

package com.example.game.gl

import android.content.Context
import android.opengl.GLSurfaceView
import com.example.game.engine.GameEngine

class GameSurfaceView(
    context: Context,
    engine: GameEngine
) : GLSurfaceView(context) {

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(GameRenderer(engine))
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}

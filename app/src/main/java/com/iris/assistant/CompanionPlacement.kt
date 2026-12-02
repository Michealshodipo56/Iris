package com.iris.assistant

import kotlin.math.roundToInt

object CompanionPlacement {
    data class Position(val x: Float,val y: Float)
    data class PixelPosition(val x: Int,val y: Int)
    private fun fraction(value: Float, fallback: Float) =
        if(value.isFinite()) value.coerceIn(0f,1f) else fallback
    fun restore(position: Position,width: Int,height: Int,size: Int): PixelPosition {
        val horizontal=(width-size).coerceAtLeast(0)
        val vertical=(height-size).coerceAtLeast(0)
        return PixelPosition((fraction(position.x,0.96f)*horizontal).roundToInt(),
            (fraction(position.y,0.28f)*vertical).roundToInt())
    }
    fun save(x: Int,y: Int,width: Int,height: Int,size: Int): Position {
        val horizontal=(width-size).coerceAtLeast(0)
        val vertical=(height-size).coerceAtLeast(0)
        return Position(if(horizontal == 0) 0.96f else fraction(x.toFloat()/horizontal,0.96f),
            if(vertical == 0) 0.28f else fraction(y.toFloat()/vertical,0.28f))
    }
}

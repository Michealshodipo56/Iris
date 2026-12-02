package com.iris.assistant

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.View
import android.os.SystemClock
import kotlin.math.sin

class RobotView(context: Context, private val animate: Boolean = true, private val sizeDp: Int = 72): View(context) {
    enum class Mood { IDLE, WORKING, WAITING, DONE, BLOCKED }
    var mood = Mood.IDLE
        set(value) { field = value; contentDescription = "Iris: " + value.name.lowercase() + ". Open commands"; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    init { isClickable = true; contentDescription = "Open Iris commands" }
    override fun onMeasure(w: Int, h: Int) {
        val size = (sizeDp * density).toInt()
        setMeasuredDimension(resolveSize(size,w),resolveSize(size,h))
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.scale(width / 72f,height / 72f)
        val phase = if(animate) SystemClock.uptimeMillis() % 3000L else 900L
        canvas.translate(0f, sin(phase / 3000.0 * Math.PI * 2).toFloat()*2f)
        paint.color = Color.rgb(30,43,65)
        canvas.drawRoundRect(7f,17f,65f,60f,21f,21f,paint)
        paint.color = Color.rgb(179,190,255)
        canvas.drawRoundRect(11f,19f,61f,55f,15f,15f,paint)
        paint.color = Color.rgb(22,35,55)
        canvas.drawRoundRect(17f,25f,55f,49f,10f,10f,paint)
        paint.color = when (mood) {
            Mood.IDLE -> Color.rgb(98,224,211)
            Mood.WORKING -> Color.rgb(100,170,255)
            Mood.WAITING -> Color.rgb(255,195,90)
            Mood.DONE -> Color.rgb(110,235,145)
            Mood.BLOCKED -> Color.rgb(255,115,115)
        }
        val eye = if (phase > 2850) 1f else if (mood == Mood.WORKING) 3f else 4f
        canvas.drawRoundRect(24f,33f-eye,31f,33f+eye,3f,3f,paint)
        canvas.drawRoundRect(41f,33f-eye,48f,33f+eye,3f,3f,paint)
        canvas.drawRoundRect(32f,42f,40f,44f,1f,1f,paint)
        paint.strokeWidth = 3f
        canvas.drawLine(36f,18f,36f,10f,paint)
        canvas.drawCircle(36f,8f,4f,paint)
        canvas.restore()
        if (animate && isShown && isAttachedToWindow) postInvalidateDelayed(if (mood == Mood.IDLE) 100L else 50L)
    }
}

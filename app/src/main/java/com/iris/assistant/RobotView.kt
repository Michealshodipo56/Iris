package com.iris.assistant

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.sin

/**
 * Iris's approved multicolour flame: independently animated, vector-based layers and eyes.
 * The existing view/mood API is retained for the assistant's control and accessibility service.
 */
class RobotView(context: Context, private val animate: Boolean = true, private val sizeDp: Int = 72): View(context) {
    enum class Mood { IDLE, WORKING, WAITING, DONE, BLOCKED }
    var mood = Mood.IDLE
        set(value) {
            field = value
            contentDescription = "Iris: " + value.name.lowercase() + ". Open commands"
            invalidate()
        }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val density = resources.displayMetrics.density
    private val outer = LinearGradient(25f,10f,76f,95f,0xff23158f.toInt(),0xff3522bc.toInt(),Shader.TileMode.CLAMP)
    private val violet = LinearGradient(40f,15f,64f,96f,0xffb260ef.toInt(),0xff7841ef.toInt(),Shader.TileMode.CLAMP)
    private val warm = LinearGradient(32f,43f,69f,88f,0xffff7376.toInt(),0xffffbd65.toInt(),Shader.TileMode.CLAMP)
    private val cyan = LinearGradient(78f,58f,48f,88f,0xff9affef.toInt(),0xff79d9ff.toInt(),Shader.TileMode.CLAMP)
    init { isClickable = true; contentDescription = "Iris: idle. Open commands" }
    override fun onMeasure(w: Int, h: Int) {
        val size = (sizeDp * density + .5f).toInt()
        setMeasuredDimension(resolveSize(size,w),resolveSize(size,h))
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val moving = animate && ValueAnimator.areAnimatorsEnabled()
        val time = if(moving) SystemClock.uptimeMillis() else 800L
        val rate = when(mood) { Mood.WORKING -> 1800.0; Mood.WAITING -> 3600.0; else -> 2900.0 }
        val phase = (time % rate.toLong()) / rate * 2 * PI
        val sway = if(moving) sin(phase).toFloat()*2.5f else 0f
        val flicker = if(moving) sin(phase*2+1.0).toFloat()*1.4f else 0f
        val float = if(moving) sin(phase*0.6).toFloat()*1.2f else 0f
        val size = minOf(width,height)/100f
        canvas.save()
        canvas.translate((width-size*100)/2,(height-size*100)/2)
        canvas.scale(size,size)
        canvas.translate(0f,float)
        // Slightly different oscillations at the upper lobes keep a soft burning shape,
        // without changing the approved rounded base or making the companion jitter.
        fun layer(shader: Shader, build: Path.() -> Unit) {
            path.rewind(); path.build(); paint.shader=shader; canvas.drawPath(path,paint); paint.shader=null
        }
        layer(outer) {
            moveTo(52f+sway,6f)
            cubicTo(65f+sway,8f,69f+sway,24f,61f,36f)
            cubicTo(56f,46f,49f,51f,54f,59f)
            cubicTo(56f,47f,73f+flicker,45f,71f+flicker,32f)
            cubicTo(81f+flicker,40f,76f,47f,71f,52f)
            cubicTo(68f,57f,72f,62f,76f,68f)
            cubicTo(84f,82f,76f,90f,64f,94f)
            cubicTo(57f,96f,45f,98f,40f,94f)
            cubicTo(38f,92f,43f,87f,37f,83f)
            cubicTo(20f,81f,15f,69f,20f,56f)
            cubicTo(25f,42f,37f,34f,47f,26f)
            cubicTo(56f,18f,58f+sway,12f,52f+sway,6f); close()
        }
        layer(violet) {
            moveTo(60f+sway*.7f,11f)
            cubicTo(69f+sway,23f,62f,38f,53f,49f)
            cubicTo(48f,57f,55f,61f,57f,62f)
            cubicTo(53f,52f,69f+flicker,45f,71f+flicker,32f)
            cubicTo(80f+flicker,43f,73f,48f,68f,53f)
            cubicTo(64f,59f,71f,67f,72f,74f)
            cubicTo(75f,87f,58f,91f,41f,94f)
            cubicTo(44f,88f,49f,85f,41f,79f)
            cubicTo(27f,72f,28f,59f,32f,50f)
            cubicTo(39f,37f,59f,30f,61f+sway,19f)
            cubicTo(62f+sway,16f,61f+sway,13f,60f+sway*.7f,11f); close()
        }
        layer(warm) {
            moveTo(58f+sway*.3f,35f+flicker*.35f)
            cubicTo(53f,45f,42f,47f,36f,55f)
            cubicTo(28f,66f,33f,73f,41f,78f)
            cubicTo(46f,82f,47f,86f,43f,89f)
            cubicTo(51f,85f,60f,80f,63f,74f)
            cubicTo(67f,65f,57f,62f,52f,58f)
            cubicTo(42f,50f,58f,46f,58f+sway*.3f,35f+flicker*.35f); close()
        }
        layer(cyan) {
            moveTo(61f+flicker*.4f,54f)
            cubicTo(71f,62f,69f,73f,62f,79f)
            cubicTo(56f,84f,48f,87f,43f,89f)
            cubicTo(51f,83f,61f,78f,64f,71f)
            cubicTo(66f,65f,66f,60f,61f+flicker*.4f,54f); close()
        }
        // Upright pill eyes match the approved artwork; blink and focus without a gendered face.
        val blink = moving && time % 4200L > 4030L
        val eyeHeight = when { blink -> .7f; mood==Mood.WORKING -> 3.6f; mood==Mood.BLOCKED -> 3f; else -> 4.6f }
        val gaze = if(moving && mood==Mood.WORKING) sin(phase).toFloat()*.6f else 0f
        paint.color=0xff25114f.toInt()
        for(cx in floatArrayOf(40f,47f)) {
            val x=cx+gaze
            canvas.drawRoundRect(x-2.5f,59.5f-eyeHeight,x+2.5f,59.5f+eyeHeight,2.5f,2.5f,paint)
            if(!blink) {
                paint.color=0xfffff6df.toInt()
                canvas.drawOval(x-1.4f,59.5f-eyeHeight+1.2f,x+.2f,59.5f-eyeHeight+2.7f,paint)
                paint.color=0xff25114f.toInt()
            }
        }
        canvas.restore()
        if(moving && isShown && isAttachedToWindow) postInvalidateDelayed(33L)
    }
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if(visibility == VISIBLE) invalidate()
    }
}

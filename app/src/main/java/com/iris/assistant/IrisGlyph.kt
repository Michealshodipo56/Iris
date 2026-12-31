package com.iris.assistant

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/** Small, consistent native line icons. They remain crisp at any Android density. */
class IrisGlyph(context: Context, private val kind: String, color: Int): View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color=color; strokeWidth=1.7f; style=Paint.Style.STROKE
        strokeCap=Paint.Cap.ROUND; strokeJoin=Paint.Join.ROUND
    }
    init { importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_NO }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val scale=minOf(width,height)/24f
        c.save(); c.translate((width-24*scale)/2,(height-24*scale)/2); c.scale(scale,scale)
        fun path(vararg pts: Float) { val p=Path(); p.moveTo(pts[0],pts[1]); for(i in 2 until pts.size step 2)p.lineTo(pts[i],pts[i+1]); c.drawPath(p,paint) }
        when(kind) {
            "settings" -> {
                val gear=Path()
                for(i in 0..31) {
                    val a=Math.PI*2*i/32; val r=if(i%4==0 || i%4==3) 8.0 else 10.0
                    val x=12+(cos(a)*r).toFloat(); val y=12+(sin(a)*r).toFloat()
                    if(i==0)gear.moveTo(x,y) else gear.lineTo(x,y)
                }; gear.close(); c.drawPath(gear,paint); c.drawCircle(12f,12f,3.6f,paint)
            }
            "home" -> { path(3f,11f,12f,3f,21f,11f,19f,11f,19f,21f,14f,21f,14f,15f,10f,15f,10f,21f,5f,21f,5f,11f,3f,11f) }
            "back" -> { path(20f,12f,4f,12f,11f,5f); path(4f,12f,11f,19f) }
            "chevron" -> path(9f,5f,16f,12f,9f,19f)
            "close" -> { path(6f,6f,18f,18f); path(18f,6f,6f,18f) }
            "key" -> { c.drawCircle(15f,8f,5f,paint); path(11f,12f,3f,20f,3f,22f,6f,22f,6f,19f,9f,19f,9f,16f,12f,14f) }
            "mic" -> { c.drawRoundRect(RectF(9f,2f,15f,14f),3f,3f,paint); c.drawArc(RectF(5f,5f,19f,19f),0f,180f,false,paint); path(12f,19f,12f,22f); path(8f,22f,16f,22f) }
            "appearance" -> { c.drawCircle(12f,12f,9f,paint); c.drawCircle(8f,8f,1.5f,paint); c.drawCircle(15f,7f,1.5f,paint); c.drawCircle(17f,14f,1.5f,paint); c.drawCircle(8f,16f,1.5f,paint) }
            "layers" -> { path(12f,3f,22f,9f,12f,15f,2f,9f,12f,3f); path(2f,14f,12f,20f,22f,14f) }
            "access" -> { c.drawCircle(12f,4f,2f,paint); path(4f,9f,12f,10f,20f,9f); path(12f,10f,12f,15f,7f,22f); path(12f,15f,17f,22f) }
            "bell" -> { c.drawArc(RectF(6f,4f,18f,18f),180f,180f,false,paint); path(6f,11f,6f,16f,4f,19f,20f,19f,18f,16f,18f,11f); c.drawArc(RectF(10f,18f,14f,22f),0f,180f,false,paint) }
            "document" -> { path(5f,2f,15f,2f,20f,7f,20f,22f,5f,22f,5f,2f); path(15f,2f,15f,7f,20f,7f); path(8f,12f,17f,12f); path(8f,16f,17f,16f) }
            "shield" -> { path(12f,2f,21f,6f,20f,15f,12f,22f,4f,15f,3f,6f,12f,2f); path(8f,12f,11f,15f,16f,9f) }
            "send" -> { path(2f,3f,22f,12f,2f,21f,6f,12f,2f,3f); path(6f,12f,22f,12f) }
            "wave" -> { for(i in 0..4){val x=4f+i*4f; val h=floatArrayOf(3f,7f,10f,6f,3f)[i]; path(x,12f-h,x,12f+h)} }
            "check" -> path(5f,12f,10f,17f,20f,7f)
            else -> c.drawCircle(12f,12f,8f,paint)
        }
        c.restore()
    }
}

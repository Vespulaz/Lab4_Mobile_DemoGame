package com.example.demogame

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class FiringObject(var x: Float, var y: Float, var speedY: Float, var speedX: Float = 0f) {
    private val paint: Paint = Paint()
    val width: Float = 20f
    val height: Float = 40f
    val rect: RectF

    init {
        paint.color = Color.YELLOW
        rect = RectF(x, y, x + width, y + height)
    }

    fun update() {
        x += speedX // Apply horizontal movement
        y -= speedY // Apply vertical movement
        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        canvas.drawRect(rect, paint)
    }

    // Check if the bullet flies off the top, the left or right sides of the screen
    fun isOffScreen(screenWidth: Int): Boolean {
        return y + height < 0 || x > screenWidth || x + width < 0
    }
}




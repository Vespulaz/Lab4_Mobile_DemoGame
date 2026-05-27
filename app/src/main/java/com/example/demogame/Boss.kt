package com.example.demogame

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class Boss(var x: Float, var y: Float, var speedX: Float, private val bitmap: Bitmap) {
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()
    private val rect: RectF = RectF(x, y, x + width, y + height)

    // Boss has much more health than normal enemies
    val maxHealth: Int = 50
    var currentHealth: Int = maxHealth

    private val healthBarPaint = Paint().apply { color = Color.GREEN }
    private val healthBarBackgroundPaint = Paint().apply { color = Color.RED }

    fun update(screenWidth: Int) {
        x += speedX // Only moves horizontally

        // Bounce off the screen edges
        if (x <= 0f) {
            x = 0f
            speedX *= -1f
        } else if (x + width >= screenWidth) {
            x = screenWidth - width
            speedX *= -1f
        }

        // Update hitbox
        rect.set(x, y, x + width, y + height)
    }

    fun takeDamage(damage: Int) {
        currentHealth -= damage
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, null, rect, null)

        // Draw a larger boss health bar
        val healthBarHeight = 15f
        val healthBarY = y - 30f

        canvas.drawRect(x, healthBarY, x + width, healthBarY + healthBarHeight, healthBarBackgroundPaint)

        if (currentHealth > 0) {
            val healthPercentage = currentHealth.toFloat() / maxHealth.toFloat()
            val currentHealthWidth = width * healthPercentage
            canvas.drawRect(x, healthBarY, x + currentHealthWidth, healthBarY + healthBarHeight, healthBarPaint)
        }
    }

    fun getRect(): RectF {
        return rect
    }
}
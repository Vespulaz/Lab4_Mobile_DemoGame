package com.example.demogame

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.random.Random // Added for random health

// Added speedX to the constructor, changed speed to speedY for clarity
class Opponent(var x: Float, var y: Float, var speedY: Float, var speedX: Float, private val bitmap: Bitmap) {
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()
    private val rect: RectF = RectF(x, y, x + width, y + height)

    // Health variables
    val maxHealth: Int = Random.nextInt(1, 6) // Random health between 1 and 5
    var currentHealth: Int = maxHealth

    // Paint objects for the health bar
    private val healthBarPaint = Paint().apply { color = Color.GREEN }
    private val healthBarBackgroundPaint = Paint().apply { color = Color.RED }

    // Updated update() to take the screen width as a parameter
    fun update(screenWidth: Int) {
        y += speedY
        x += speedX // Apply horizontal movement

        // 3. Boundary collision detection (bouncing off the left/right walls)
        if (x <= 0f) {
            x = 0f
            speedX *= -1f // Reverse direction (move right)
        } else if (x + width >= screenWidth) {
            x = screenWidth - width
            speedX *= -1f // Reverse direction (move left)
        }

        rect.set(x, y, x + width, y + height)
    }

    // Function to take damage
    fun takeDamage(damage: Int) {
        currentHealth -= damage
    }

    fun draw(canvas: Canvas) {
        // Draw the enemy image
        canvas.drawBitmap(bitmap, null, rect, null)

        // Draw the health bar above the enemy
        val healthBarHeight = 8f
        val healthBarY = y - 15f // 15 pixels above the enemy

        // Draw red background (total health)
        canvas.drawRect(x, healthBarY, x + width, healthBarY + healthBarHeight, healthBarBackgroundPaint)

        // Draw green foreground (current health)
        if (currentHealth > 0) {
            val healthPercentage = currentHealth.toFloat() / maxHealth.toFloat()
            val currentHealthWidth = width * healthPercentage
            canvas.drawRect(x, healthBarY, x + currentHealthWidth, healthBarY + healthBarHeight, healthBarPaint)
        }
    }

    fun isOffScreen(height: Int): Boolean {
        return y > height
    }

    fun getRect(): RectF {
        return rect
    }
}




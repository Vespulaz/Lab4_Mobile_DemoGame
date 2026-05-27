package com.example.demogame

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random
import android.content.SharedPreferences
import androidx.core.content.edit

class GameView(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback {
    private val backgroundBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.galaxy_background)
    private var backgroundScaledBitmap: Bitmap? = null
    private val thread: GameThread
    private val firingObjects = mutableListOf<FiringObject>()
    private val opponents = mutableListOf<Opponent>()
    private var score: Int = 0
    // Initialize SharedPreferences using the context
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("SpaceGamePrefs", Context.MODE_PRIVATE)
    private var highScore: Int = sharedPreferences.getInt("high_score", 0)
    private var gameOver: Boolean = false
    private var lives: Int = 3
    // Spaceship variables
    private var spaceshipBitmap: Bitmap? = null
    private var spaceshipX: Float = 0f
    private var spaceshipY: Float = 0f
    // Reduce the initial speed of opponents
    private var opponentBaseSpeed = 5f
    private var firingObjectBaseSpeed = 20f
    private var boss: Boss? = null
    private var isBossStage: Boolean = false
    private var nextBossScore: Int = 300

    private val scorePaint: Paint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
    }

    private val gameOverPaint: Paint = Paint().apply {
        color = Color.RED
        textSize = 100f
    }

    // List of opponent bitmaps
    private val opponentBitmaps: List<Bitmap> = listOf(
        BitmapFactory.decodeResource(resources, R.drawable.rocket),
        BitmapFactory.decodeResource(resources, R.drawable.rocket_2),
        BitmapFactory.decodeResource(resources, R.drawable.alian)
        // Add more images as needed
    ).filterNotNull() // Ensure no null bitmaps are added

    init {
        holder.addCallback(this)
        thread = GameThread(holder, this)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        backgroundScaledBitmap = Bitmap.createScaledBitmap(backgroundBitmap, width, height, true)

        // Load and scale the spaceship image (Using 'rocket' as a placeholder)
        val originalSpaceship = BitmapFactory.decodeResource(resources, R.drawable.token_red_emovebg)
        spaceshipBitmap = Bitmap.createScaledBitmap(originalSpaceship, 150, 150, false)

        // Set initial position to the bottom center of the screen
        spaceshipX = width / 2f - (spaceshipBitmap!!.width / 2f)
        spaceshipY = height - 200f
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        var retry = true
        thread.running = false
        while (retry) {
            try {
                thread.join()
                retry = false
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread.running = true
        thread.start()
    }

    @Synchronized
    fun update() {
        if (gameOver) return

        // Further reduce the rate of speed increase
        opponentBaseSpeed += score * 0.0001f
        firingObjectBaseSpeed += score * 0.0005f

        // Cap the maximum speed (optional)
        val maxSpeed = 15f
        if (opponentBaseSpeed > maxSpeed) {
            opponentBaseSpeed = maxSpeed
        }
        if (firingObjectBaseSpeed > maxSpeed) {
            firingObjectBaseSpeed = maxSpeed
        }

        firingObjects.forEach { it.update() }
        firingObjects.removeAll { it.isOffScreen(width) }

        opponents.forEach { it.update(width) }
        opponents.removeAll { it.isOffScreen(height) }

        val firingObjectsCopy = ArrayList(firingObjects)
        val opponentsCopy = ArrayList(opponents)

        // Trigger the Boss Stage (e.g., at 500 points)
        if (!isBossStage && score >= nextBossScore) {
            isBossStage = true

            // Scale up the alien image to make it massive (300x300)
            val originalBossImage = BitmapFactory.decodeResource(resources, R.drawable.alian)
            val scaledBossImage = Bitmap.createScaledBitmap(originalBossImage, 300, 300, false)

            // Spawn at the top center of the screen
            boss = Boss(width / 2f - 150f, 50f, 8f, scaledBossImage)
        }

        // Update Boss Movement
        boss?.update(width)

        // Boss Collision Detection
        boss?.let { currentBoss ->
            val firingObjectsCopy = ArrayList(firingObjects)
            for (bullet in firingObjectsCopy) {
                if (bullet.rect.intersect(currentBoss.getRect())) {
                    firingObjects.remove(bullet)
                    currentBoss.takeDamage(1)

                    // Check if Boss is defeated
                    if (currentBoss.currentHealth <= 0) {
                        score += 500 // Huge score bonus
                        boss = null // Destroy the boss
                        isBossStage = false // Go back to normal stages

                        // 2. Set the next threshold
                        nextBossScore = score + 300

                        // Save High Score
                        if (score > highScore) {
                            highScore = score
                            sharedPreferences.edit { putInt("high_score", highScore) }
                        }
                    }
                    break
                }
            }
        }

        for (firingObject in firingObjectsCopy) {
            for (opponent in opponentsCopy) {
                // If a bullet hits an enemy
                if (firingObject.rect.intersect(opponent.getRect())) {
                    // Always remove the bullet that hit
                    firingObjects.remove(firingObject)

                    // Deal 1 damage to the enemy
                    opponent.takeDamage(1)

                    // Check if the enemy is destroyed
                    if (opponent.currentHealth <= 0) {
                        opponents.remove(opponent)
                        score += 10

                        // Check and update high score
                        if (score > highScore) {
                            highScore = score
                            // Save the new score to device storage asynchronously
                            sharedPreferences.edit { putInt("high_score", highScore) }
                        }
                    }

                    break
                }
            }
        }

        val opponentsReachedBottom = ArrayList<Opponent>()
        for (opponent in opponents) {
            // If the enemy reaches the bottom boundary
            if (opponent.y + opponent.height >= height - 100) {
                lives -= 1
                opponentsReachedBottom.add(opponent) // Mark this enemy for removal

                // Check if the player is out of lives
                if (lives <= 0) {
                    gameOver = true
                }
            }
        }
        // Safely remove the enemies that hit the bottom so they don't drain multiple lives
        opponents.removeAll(opponentsReachedBottom)

        if (isBossStage && boss != null) {
            // BOSS STAGE SPAWNING: Enemies spawn directly from the Boss
            if (Random.nextFloat() < 0.03) { // Slightly faster spawn rate for the boss
                val randomBitmap = opponentBitmaps.randomOrNull()
                if (randomBitmap != null) {
                    val resizedBitmap = Bitmap.createScaledBitmap(randomBitmap, 100, 100, false)

                    // Calculate center of the Boss
                    val spawnX = boss!!.x + (boss!!.width / 2f) - (resizedBitmap.width / 2f)
                    val spawnY = boss!!.y + boss!!.height

                    var randomSpeedX = Random.nextFloat() * 4f + 3f
                    if (Random.nextBoolean()) randomSpeedX *= -1f

                    opponents.add(Opponent(spawnX, spawnY, opponentBaseSpeed, randomSpeedX, resizedBitmap))
                }
            }
        } else if (!isBossStage) {
            // NORMAL SPAWNING: Random position at the top of the screen
            if (Random.nextFloat() < 0.02) {
                val randomBitmap = opponentBitmaps.randomOrNull()
                if (randomBitmap != null) {
                    val resizedBitmap = Bitmap.createScaledBitmap(randomBitmap, 100, 100, false)

                    var randomSpeedX = Random.nextFloat() * 4f + 3f
                    if (Random.nextBoolean()) randomSpeedX *= -1f

                    val spawnX = Random.nextFloat() * (width - 100)

                    opponents.add(Opponent(spawnX, -100f, opponentBaseSpeed, randomSpeedX, resizedBitmap))
                }
            }
        }
    }

    @Synchronized
    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        drawBackground(canvas)

        // Draw the player's spaceship
        spaceshipBitmap?.let {
            canvas.drawBitmap(it, spaceshipX, spaceshipY, null)
        }
        boss?.draw(canvas)

        // Draw custom images for opponents
        opponents.forEach { it.draw(canvas) }

        // Draw other elements like firing objects and score
        firingObjects.forEach { it.draw(canvas) }
        canvas.drawText("Score: $score", 50f, 100f, scorePaint)
        canvas.drawText("High Score: $highScore", 50f, 160f, scorePaint)
        // Draws the lives count on the top right
        canvas.drawText("Lives: $lives", width - 350f, 100f, scorePaint)

        if (gameOver) {
            canvas.drawText("Game Over", width / 2f - 200f, height / 2f, gameOverPaint)

            // Check if they achieved a new high score this round
            if (score > 0 && score == highScore) {
                // Display a special congratulatory message
                canvas.drawText("NEW HIGH SCORE: $score!", width / 2f - 220f, height / 2f + 100f, scorePaint)
            }
        }
    }

    private fun drawBackground(canvas: Canvas) {
        backgroundScaledBitmap?.let {
            canvas.drawBitmap(it, 0f, 0f, null)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameOver) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                resetGame()
                return true
            }
            return super.onTouchEvent(event)
        }

        if (event.action == MotionEvent.ACTION_DOWN) {
            // Move the spaceship X coordinate to the touch location
            // (Subtracting half the width centers the image under the finger)
            spaceshipX = event.x - (spaceshipBitmap!!.width / 2f)

            // Calculate the current weapon level based on the score
            // (E.g., level upgrades every 150 points, capped at a maximum of 5 bullets)
            var weaponLevel = 1 + (score / 150)
            if (weaponLevel > 5) weaponLevel = 5

            synchronized(this) {
                // Calculate the spread pattern
                val spreadMultiplier = 6f // Controls how wide the bullets spread apart
                val startingOffset = -(weaponLevel - 1) / 2f

                // Fire the bullets based on the weapon level
                for (i in 0 until weaponLevel) {
                    // Determine the horizontal speed/angle for this specific bullet
                    val speedX = (startingOffset + i) * spreadMultiplier

                    // Create the bullet, passing both speedY (base speed) and speedX
                    val firingObject = FiringObject(event.x, spaceshipY - 50f, firingObjectBaseSpeed, speedX)
                    firingObjects.add(firingObject)
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    private fun resetGame() {
        score = 0
        lives = 3 // Restore lives for the new session
        opponentBaseSpeed = 5f
        firingObjectBaseSpeed = 20f

        isBossStage = false
        boss = null
        nextBossScore = 300

        synchronized(this) {
            firingObjects.clear()
            opponents.clear()
        }
        gameOver = false
    }
}

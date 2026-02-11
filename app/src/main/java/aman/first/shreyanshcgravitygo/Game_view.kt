package aman.first.shreyanshcgravitygo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.view.View
import kotlin.random.Random

class Game_view(context: Context, attrs: android.util.AttributeSet) :
    View(context, attrs), SensorEventListener {


    private var gameState = GameState.IDLE
    private var score = 0
    private var lives = 3

    private val prefs = context.getSharedPreferences("gravity_dodge", Context.MODE_PRIVATE)
    private var highScore = 0


    private var playerX = 0f
    private var playerY = 0f
    private val playerSize = 100f

    private val fallingObjects = mutableListOf<FallingObject>()
    private var lastSpawnTime = 0L
    private val spawnInterval = 1000L

    private var gameThread: Thread? = null

    private val playerPaint = Paint().apply { color = Color.GREEN; isAntiAlias = true }
    private val dangerPaint = Paint().apply { color = Color.RED; isAntiAlias = true }
    private val bonusPaint = Paint().apply { color = Color.YELLOW; isAntiAlias = true }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
        textAlign = Paint.Align.CENTER
    }

    init {
        highScore = prefs.getInt("highscore", 0)

        setOnTouchListener { _, event ->
            if (gameState == GameState.PLAYING) {
                playerX = event.x.coerceIn(playerSize / 2, width - playerSize / 2)
            }
            true
        }
    }

    fun getHighScore(): Int = highScore

    fun startGame() {
        if (gameState == GameState.PLAYING) return

        gameState = GameState.PLAYING
        score = 0
        lives = 3
        fallingObjects.clear()

        playerX = width / 2f
        playerY = height - 200f
        lastSpawnTime = System.currentTimeMillis()

        gameThread = Thread {
            while (gameState == GameState.PLAYING) {
                update()
                postInvalidate()
                Thread.sleep(16)
            }
        }
        gameThread!!.start()
    }

    fun resetGame() {
        gameState = GameState.IDLE
        gameThread?.interrupt()
        gameThread = null
    }

    fun pauseGame() {
        gameState = GameState.PAUSED
        gameThread?.interrupt()
        gameThread = null
    }

    private fun update() {
        val now = System.currentTimeMillis()

        if (now - lastSpawnTime > spawnInterval) {
            spawnObject()
            lastSpawnTime = now
        }

        val iterator = fallingObjects.iterator()
        while (iterator.hasNext()) {
            val obj = iterator.next()
            obj.y += obj.speed

            if (checkCollision(obj)) {
                if (obj.type == ObjectType.DANGER) {
                    lives--
                    if (lives <= 0) {
                        gameState = GameState.GAME_OVER

                        val isNewHighScore = score > highScore

                        if (isNewHighScore) {
                            highScore = score
                            prefs.edit().putInt("highscore", highScore).apply()
                        }

                        post {
                            val activity = context as MainActivity

                            activity.findViewById<View>(R.id.gameOverScreen).visibility = View.VISIBLE

                            // Final Score
                            activity.findViewById<android.widget.TextView>(R.id.tvFinalScore).text =
                                "Score: $score"

                            // High Score
                            activity.findViewById<android.widget.TextView>(R.id.tvHighScore).text =
                                "High Score: $highScore"

                            // New High Score label
                            val newText = activity.findViewById<android.widget.TextView>(R.id.tvNewHighScore)
                            if (isNewHighScore) {
                                newText.visibility = View.VISIBLE
                            } else {
                                newText.visibility = View.GONE
                            }
                        }
                    }
                } else {
                    score += 10
                }
                iterator.remove()
            }

            if (obj.y > height) iterator.remove()
        }

        score++

        // 🔥 Update UI every frame
        post {
            (context as MainActivity).findViewById<android.widget.TextView>(R.id.tvScore).text =
                "Score: $score"
            (context as MainActivity).findViewById<android.widget.TextView>(R.id.tvLives).text =
                "Lives: ${"❤️".repeat(lives)}"
        }
    }

    private fun spawnObject() {
        val x = Random.nextFloat() * width
        val type = if (Random.nextFloat() > 0.7f) ObjectType.BONUS else ObjectType.DANGER
        val speed = 8f + score / 300f
        fallingObjects.add(FallingObject(x, -50f, speed, type))
    }

    private fun checkCollision(obj: FallingObject): Boolean {
        val dx = obj.x - playerX
        val dy = obj.y - playerY
        return Math.sqrt((dx * dx + dy * dy).toDouble()) < 70
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.parseColor("#1E3A8A"))

        for (obj in fallingObjects) {
            val paint = if (obj.type == ObjectType.DANGER) dangerPaint else bonusPaint
            canvas.drawCircle(obj.x, obj.y, 30f, paint)


        }

        canvas.drawCircle(playerX, playerY, playerSize / 2, playerPaint)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (gameState == GameState.PLAYING && event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            playerX -= event.values[0] * 4
            playerX = playerX.coerceIn(playerSize / 2, width - playerSize / 2)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    enum class GameState { IDLE, PLAYING, PAUSED, GAME_OVER }

    data class FallingObject(var x: Float, var y: Float, val speed: Float, val type: ObjectType)

    enum class ObjectType { DANGER, BONUS }
}
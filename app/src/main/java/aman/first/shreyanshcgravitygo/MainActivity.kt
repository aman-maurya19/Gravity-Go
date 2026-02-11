package aman.first.shreyanshcgravitygo

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var gameView: Game_view
    private lateinit var sensorManager: SensorManager
    private lateinit var privicypolicy: TextView
    private var accelerometer: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        privicypolicy = findViewById(R.id.tvPrivacyPolicy)
        
        // Sensor setup
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // Show High Score on start screen
        updateHighScoreText()

        findViewById<View>(R.id.btnStart).setOnClickListener {
            findViewById<View>(R.id.startScreen).visibility = View.GONE
            gameView.startGame()
        }
        privicypolicy.setOnClickListener {
            val url = "https://sites.google.com/view/shreyanshcgravitygo"
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = android.net.Uri.parse(url)
            startActivity(intent)
            privicypolicy.text = "privacy policy"
        }

        findViewById<View>(R.id.btnRestart).setOnClickListener {
            findViewById<View>(R.id.gameOverScreen).visibility = View.GONE
            updateHighScoreText()
            gameView.resetGame()
            gameView.startGame()
        }
    }

    private fun updateHighScoreText() {
        val highScore = gameView.getHighScore()
        findViewById<TextView>(R.id.tvHighScore)?.text = "High Score: $highScore"
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(gameView, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(gameView)
        gameView.pauseGame()
    }
}
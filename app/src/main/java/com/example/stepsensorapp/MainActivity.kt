package com.example.stepsensorapp

import android.content.Context
import android.hardware.*
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null

    private lateinit var tvSteps: TextView
    private lateinit var tvGoal: TextView
    private lateinit var tvDirection: TextView
    private lateinit var progressBar: ProgressBar

    private var stepCount = 0
    private val goal = 1000

    private var lastAcceleration = 0f
    private var currentAcceleration = 0f

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvSteps = findViewById(R.id.tvSteps)
        tvGoal = findViewById(R.id.tvGoal)
        tvDirection = findViewById(R.id.tvDirection)
        progressBar = findViewById(R.id.progressBar)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        currentAcceleration = SensorManager.GRAVITY_EARTH
        lastAcceleration = SensorManager.GRAVITY_EARTH
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        magnetometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {

            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                lastAcceleration = currentAcceleration
                currentAcceleration = sqrt(x * x + y * y + z * z)

                val delta = currentAcceleration - lastAcceleration

                if (delta > 6) {
                    stepCount++
                    tvSteps.text = "Шаги: $stepCount"
                    progressBar.progress = stepCount

                    if (stepCount == goal) {
                        tvGoal.text = "🎉 Цель достигнута!"
                        vibratePhone()
                    }
                }

                gravity[0] = x
                gravity[1] = y
                gravity[2] = z
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                geomagnetic[0] = event.values[0]
                geomagnetic[1] = event.values[1]
                geomagnetic[2] = event.values[2]
            }
        }

        updateCompass()
    }

    private fun updateCompass() {
        val R = FloatArray(9)
        val I = FloatArray(9)

        val success = SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)

        if (success) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(R, orientation)

            val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            tvDirection.text = "Направление: ${azimuth.toInt()}°"
        }
    }

    private fun vibratePhone() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            vibrator.vibrate(500)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
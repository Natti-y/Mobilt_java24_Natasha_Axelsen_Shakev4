package com.example.myapplication;

import androidx.appcompat.app.AppCompatActivity;

import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor gyroscope;

    private ImageView ivArrow;
    private SeekBar seekBar;
    private Button btnChangeColor;
    private Switch switchSensor;
    private TextView tvAccel, tvGyro;

    private boolean gyroActive = true;
    private long lastShakeTime = 0;

    private float shakeThreshold = 15f;
    private float rotationThreshold = 3f;

    // För shake-detektering
    private float lastX, lastY, lastZ;
    private boolean firstUpdate = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ivArrow = findViewById(R.id.ivArrow);
        seekBar = findViewById(R.id.seekBar);
        btnChangeColor = findViewById(R.id.btnChangeColor);
        switchSensor = findViewById(R.id.switchSensor);
        tvAccel = findViewById(R.id.tvAccel);
        tvGyro = findViewById(R.id.tvGyro);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

        // SeekBar ändrar shake/rotation-threshold
        seekBar.setMax(30);
        seekBar.setProgress((int) shakeThreshold);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                shakeThreshold = progress;
                rotationThreshold = progress / 5f; // enkel koppling
                btnChangeColor.setBackgroundColor(Color.rgb(progress * 8, 100, 150));
                Toast.makeText(MainActivity.this,
                        String.format(Locale.US, "ShakeTh=%.1f, RotTh=%.1f", shakeThreshold, rotationThreshold),
                        Toast.LENGTH_SHORT).show();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Button roterar pilen manuellt
        btnChangeColor.setOnClickListener(v -> ivArrow.setRotation(ivArrow.getRotation() + 45));

        // Switch aktiverar/inaktiverar gyroskop
        switchSensor.setOnCheckedChangeListener((buttonView, isChecked) -> {
            gyroActive = isChecked;
            Toast.makeText(this, gyroActive ? "Gyro ON" : "Gyro OFF", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        Log.i("SensorEvent", message);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            // Visa sensorvärden i TextView
            tvAccel.setText(String.format(Locale.US, "Accel\nx=%.2f\ny=%.2f\nz=%.2f", x, y, z));

            if (!firstUpdate) {
                float deltaX = Math.abs(x - lastX);
                float deltaY = Math.abs(y - lastY);
                float deltaZ = Math.abs(z - lastZ);
                float delta = deltaX + deltaY + deltaZ;

                if (delta > shakeThreshold) {
                    long now = System.currentTimeMillis();
                    if (now - lastShakeTime > 1000) {
                        showToast(String.format(Locale.US, "Device shaken! Δ=%.2f", delta));
                        lastShakeTime = now;
                    }
                }
            } else firstUpdate = false;

            lastX = x;
            lastY = y;
            lastZ = z;
        }

        if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE && gyroActive) {
            float rotZ = event.values[2];
            ivArrow.setRotation(ivArrow.getRotation() + rotZ * 5);
            tvGyro.setText(String.format(Locale.US, "Gyro\nz=%.2f", rotZ));

            if (Math.abs(rotZ) > rotationThreshold) {
                long now = System.currentTimeMillis();
                if (now - lastShakeTime > 1000) {
                    showToast(String.format(Locale.US, "Fast rotation detected! rotZ=%.2f", rotZ));
                    lastShakeTime = now;
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}

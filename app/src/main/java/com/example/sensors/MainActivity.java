package com.example.sensors;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer, lightSensor, proximitySensor;

    private TextView tvAccelX, tvAccelY, tvAccelZ;
    private ProgressBar pbAccelX, pbAccelY, pbAccelZ;
    private TextView tvLightValue;
    private TextView tvProxStatus, tvProxValue;
    
    private Button btnRecording;
    private boolean isRecording = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        tvAccelX = findViewById(R.id.tvAccelX);
        tvAccelY = findViewById(R.id.tvAccelY);
        tvAccelZ = findViewById(R.id.tvAccelZ);
        pbAccelX = findViewById(R.id.pbAccelX);
        pbAccelY = findViewById(R.id.pbAccelY);
        pbAccelZ = findViewById(R.id.pbAccelZ);
        
        tvLightValue = findViewById(R.id.tvLightValue);
        
        tvProxStatus = findViewById(R.id.tvProxStatus);
        tvProxValue = findViewById(R.id.tvProxValue);
        
        btnRecording = findViewById(R.id.btnRecording);

        // Setup Sensor Manager
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        if (sensorManager != null) {
            // Get sensors
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
            proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        }

        // Toggle recording button
        btnRecording.setOnClickListener(v -> {
            isRecording = !isRecording;
            updateRecordingState();
        });
    }

    private void updateRecordingState() {
        if (isRecording) {
            registerSensors();
            btnRecording.setText(R.string.stop_recording);
        } else {
            unregisterSensors();
            btnRecording.setText(R.string.start_recording);
        }
    }

    private void registerSensors() {
        if (sensorManager == null) return;
        
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
        if (lightSensor != null) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_UI);
        }
        if (proximitySensor != null) {
            sensorManager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    private void unregisterSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isRecording) {
            registerSensors();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterSensors();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!isRecording) return;

        int sensorType = event.sensor.getType();

        if (sensorType == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            tvAccelX.setText(getString(R.string.accel_format, x));
            tvAccelY.setText(getString(R.string.accel_format, y));
            tvAccelZ.setText(getString(R.string.accel_format, z));

            // Normalize progress bar (assume max acceleration is 20 m/s²)
            pbAccelX.setProgress((int) (((x + 20) / 40) * 100));
            pbAccelY.setProgress((int) (((y + 20) / 40) * 100));
            pbAccelZ.setProgress((int) (((z + 20) / 40) * 100));

        } else if (sensorType == Sensor.TYPE_LIGHT) {
            float light = event.values[0];
            tvLightValue.setText(String.format(Locale.getDefault(), "%d", (int) light));

        } else if (sensorType == Sensor.TYPE_PROXIMITY) {
            float proximity = event.values[0];
            tvProxValue.setText(getString(R.string.prox_format, proximity));
            
            // Proximity sensor logic: 
            // Many sensors are binary (0 for near, maxRange for far).
            // Using a threshold of 3cm or half of maxRange for better reliability.
            float threshold = Math.min(event.sensor.getMaximumRange() / 2, 3.0f);
            
            if (proximity <= threshold) {
                tvProxStatus.setText(R.string.prox_status_near);
            } else {
                tvProxStatus.setText(R.string.prox_status_far);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used
    }
}

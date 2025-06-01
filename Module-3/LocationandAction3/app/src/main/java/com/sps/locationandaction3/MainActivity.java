package com.sps.locationandaction3;

import static java.lang.Thread.sleep;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    Button startButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        // log table initialization
        RecyclerView recyclerView = findViewById(R.id.logRecyclerView);
        LogAdapter adapter = new LogAdapter();
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        //log table data
        adapter.addLog(new LogEntry("INFO", "App started", Color.WHITE));

        // initialize overlayView
        ParticleOverlayView particleOverlayView = findViewById(R.id.particle_overlay);

        // set test particle
        particleTable particleTable = new particleTable(2);
        particleTable.updateParticle(0, 200.0, 220.0, null, null, 1.0);
        particleTable.updateParticle(1, 200.0, 250.0, null, null, 1.0);

        particleOverlayView.setParticles(particleTable);
        adapter.addLog(new LogEntry("INFO", "Particle initialized", Color.WHITE));

        startButton = findViewById(R.id.start_button);

        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startParticleFilter(particleTable, particleOverlayView, adapter);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        });
    }

    private void startParticleFilter(particleTable particleTable, ParticleOverlayView particleOverlayView, LogAdapter adapter) throws InterruptedException {
        particleTable newParticleTable = new particleTable(2);
        particleTable resampleParticleTable = new particleTable(2);
        newParticleTable.updateParticle(0, 200.0, 220.0, null, null, 1.0);
        newParticleTable.updateParticle(1, 200.0, 400.0, null, null, 1.0);

        // check if hit the wall
        PolygonView polygonView = findViewById(R.id.polygon_view);
        if (polygonView.anyParticlePathHitsWall(particleTable, newParticleTable)) {
            // resample particles
            if (resample(newParticleTable, resampleParticleTable)) {
                // update the particle overlay with the new particles
                sleep(1000);
                particleOverlayView.setParticles(resampleParticleTable);
                adapter.addLog(new LogEntry("INFO", "Resampled particles", Color.WHITE));
            } else {
                // if resampling failed, log an error
                adapter.addLog(new LogEntry("ERROR", "Resampling failed, no valid particles to sample from", Color.RED));
            }
        }
    }

    private boolean resample(particleTable oldTable, particleTable newTable) {
        // Resample particles with weight == 0
        for (int i = 0; i < oldTable.getParticleCount(); i++) {
            if (oldTable.getParticle(i).weight == 0.0) {
                // Find a random particle with weight > 0 to copy position from
                List<Integer> validIndices = new ArrayList<>();
                for (int j = 0; j < oldTable.getParticleCount(); j++) {
                    if (oldTable.getParticle(j).weight > 0.0) {
                        validIndices.add(j);
                    }
                }
                if (!validIndices.isEmpty()) {
                    int sampleIndex = validIndices.get((int)(Math.random() * validIndices.size()));
                    double newX = oldTable.getParticle(sampleIndex).x;
                    double newY = oldTable.getParticle(sampleIndex).y;
                    newTable.updateParticle(i, newX, newY, null, null, 1.0);
                }else {
                    return false; // No valid particles to sample from
                }
            }
        }
        return true; // Resampling successful
    }
}
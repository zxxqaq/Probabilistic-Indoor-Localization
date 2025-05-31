package com.sps.locationandaction3;

import android.graphics.Color;
import android.os.Bundle;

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
//        adapter.addLog(new LogEntry("ERROR", "Path not found", Color.RED));
//        adapter.addLog(new LogEntry("DEBUG", "Point inside polygon", Color.GREEN));


        // initialize overlayView
        ParticleOverlayView particleOverlayView = findViewById(R.id.particle_overlay);

        // set test particle
        particleTable particleTable = new particleTable(1);
        particleTable.updateParticle(0, 150.0, 200.0, null, null, 1.0);

        particleOverlayView.setParticles(particleTable);
    }
}
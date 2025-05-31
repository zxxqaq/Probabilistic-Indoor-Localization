package com.sps.locationandaction3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class ParticleOverlayView extends View {

    private static final double SCALE_X = 1; // X axis scaling factor
    private static final double SCALE_Y = 1; // Y axis scaling factor
    private List<particleTable.Particle> particles = new ArrayList<>();
    private Paint paint;

    public ParticleOverlayView(Context context) {
        super(context);
        init();
    }

    public ParticleOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setColor(Color.RED);
        paint.setStyle(Paint.Style.FILL);
    }


    public void setParticles(particleTable table) {
        this.particles = new ArrayList<>();
        for (particleTable.Particle p : table.getParticles()) {
            this.particles.add(p);
        }
        invalidate(); // refresh the view to trigger onDraw
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (particleTable.Particle p : particles) {
            float pixelX = (float)(p.x * SCALE_X);
            float pixelY = (float)(p.y * SCALE_Y);
            canvas.drawCircle(pixelX, pixelY, 2, paint);
        }
    }
}
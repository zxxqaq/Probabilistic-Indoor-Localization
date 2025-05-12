package com.sps.locationandaction2;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RelativeLayout;

import java.util.HashMap;
import java.util.Map;

public class stickManPosition {

    // Use percentages instead of absolute pixels
    private final Map<String, float[]> roomCoordinates = new HashMap<>();

    public stickManPosition() {
        roomCoordinates.put("none", new float[]{-1f, -1f});
        roomCoordinates.put("cell1", new float[]{0.1f, 0.15f});
        roomCoordinates.put("cell2", new float[]{0.28f, 0.15f});
        roomCoordinates.put("cell3", new float[]{0.45f, 0.15f});
        roomCoordinates.put("cell4", new float[]{0.65f, 0.15f});
        roomCoordinates.put("cell5", new float[]{0.65f, 0.40f});
        roomCoordinates.put("cell6", new float[]{0.85f, 0.08f});
        roomCoordinates.put("cell7", new float[]{0.85f, 0.34f});
        roomCoordinates.put("cell8", new float[]{0.805f, 0.60f});
        roomCoordinates.put("cell9", new float[]{0.455f, 0.42f});
        roomCoordinates.put("cell10", new float[]{0.455f, 0.68f});

    }

    public void placeStickMan(String cellId, ImageView stickMan, ImageView mapImage) {
        float[] coords = roomCoordinates.get(cellId);
        if (coords == null || coords[0] < 0 || coords[1] < 0) {
            stickMan.setVisibility(View.INVISIBLE);
            return;
        }

        // Post ensures the floor image is laid out first
        mapImage.post(() -> {
            int imageWidth = mapImage.getWidth();
            int imageHeight = mapImage.getHeight();

            int x = (int) (coords[0] * imageWidth);
            int y = (int) (coords[1] * imageHeight);

            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    stickMan.getLayoutParams().width,
                    stickMan.getLayoutParams().height
            );
            params.leftMargin = x;
            params.topMargin = y;

            stickMan.setLayoutParams(params);
            stickMan.setVisibility(View.VISIBLE);
        });
    }
}
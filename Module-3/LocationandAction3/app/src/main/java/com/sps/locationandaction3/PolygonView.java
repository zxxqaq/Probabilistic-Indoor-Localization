package com.sps.locationandaction3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Region;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PolygonView extends View {

    private Paint paint;
    private List<float[]> edges;
    private Path path;
    // Cache for region and bounds
    private android.graphics.Region cachedRegion = null;
    private android.graphics.RectF cachedBounds = null;
    private Map<String, Region> cellRegions = new HashMap<>();

    public PolygonView(Context context) {
        super(context);
        init();
    }

    public PolygonView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.STROKE); // boundary
        paint.setStrokeWidth(5f);

        // devide 2 mul 0.7
        path = new Path();
        path.moveTo(140, 190);
        path.lineTo(812, 190);
        path.lineTo(812, 76.25F);
        path.lineTo(934.5F, 76.25F);
        path.lineTo(934.5F, 338.75F);
        path.lineTo(855.75F, 338.75F);
        path.lineTo(855.75F, 471.75F); // 471.75
        path.lineTo(855.75F, 524.25F); //
        path.lineTo(605.5F, 618.75F);
        path.lineTo(605.5F, 715);
        path.lineTo(855.75F, 809.5F);
        path.lineTo(855.75F, 862);
        path.lineTo(812, 862);
        path.lineTo(498.75F, 761.375F);
        path.lineTo(498.75F, 572.375F);
        path.lineTo(812, 471.75F);
        path.lineTo(812, 338.75F);
        path.lineTo(661.5F, 338.75F);
        path.lineTo(661.5F, 268.75F);
        path.lineTo(140, 268.75F);
        path.close();

        path.moveTo(812, 338.75F);
        path.lineTo(812, 268.75F);


    }

    private void defineCells() {
        cellRegions.clear();
        RectF bounds = new RectF();
        Path cellPath;

        cellPath = new Path();
        cellPath.moveTo(140, 190);
        cellPath.lineTo(308, 190);
        cellPath.lineTo(308, 268.75F);
        cellPath.lineTo(140, 268.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        Region region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C1", region);

        cellPath = new Path();
        cellPath.moveTo(308, 190);
        cellPath.lineTo(476, 190);
        cellPath.lineTo(476, 268.75F);
        cellPath.lineTo(308, 268.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C2", region);

        cellPath = new Path();
        cellPath.moveTo(476, 190);
        cellPath.lineTo(644, 190);
        cellPath.lineTo(644, 268.75F);
        cellPath.lineTo(476, 268.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C3", region);

        cellPath = new Path();
        cellPath.moveTo(644, 190);
        cellPath.lineTo(812, 190);
        cellPath.lineTo(812, 268.75F);
        cellPath.lineTo(644, 268.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C4", region);

        cellPath = new Path();
        cellPath.moveTo(661.5F, 268.75F);
        cellPath.lineTo(812, 268.75F);
        cellPath.lineTo(812, 338.75F);
        cellPath.lineTo(661.5F, 338.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C5", region);

        cellPath = new Path();
        cellPath.moveTo(812, 76.25F);
        cellPath.lineTo(934.5F, 76.25F);
        cellPath.lineTo(934.5F, 190);
        cellPath.lineTo(812, 190);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C6", region);

        cellPath = new Path();
        cellPath.moveTo(812, 190);
        cellPath.lineTo(934.5F, 190);
        cellPath.lineTo(934.5F, 338.75F);
        cellPath.lineTo(812, 338.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C7", region);

        cellPath = new Path();
        cellPath.moveTo(812, 338.75F);
        cellPath.lineTo(855.75F, 338.75F);
        cellPath.lineTo(855.75F, 471.75F);
        cellPath.lineTo(812, 471.75F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C8", region);

        cellPath = new Path();
        cellPath.moveTo(812, 471.75F);
        cellPath.lineTo(855.75F, 471.75F);
        cellPath.lineTo(855.75F, 524.25F);
        cellPath.lineTo(605.5F, 618.75F);
        cellPath.lineTo(498.75F, 572.375F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("A", region);

        cellPath = new Path();
        cellPath.moveTo(498.75F, 572.375F);
        cellPath.lineTo(605.5F, 618.75F);
        cellPath.lineTo(605.5F, 715);
        cellPath.lineTo(498.75F, 761.375F);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("B", region);

        cellPath = new Path();
        cellPath.moveTo(498.75F, 761.375F);
        cellPath.lineTo(605.5F, 715);
        cellPath.lineTo(855.75F, 809.5F);
        cellPath.lineTo(855.75F, 862);
        cellPath.lineTo(812, 862);
        cellPath.close();

        cellPath.computeBounds(bounds, true);
        region = new Region();
        region.setPath(cellPath, new Region((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom));
        cellRegions.put("C", region);
    }

    public String getCellAt(double x, double y) {
        for (Map.Entry<String, Region> entry : cellRegions.entrySet()) {
            if (entry.getValue().contains((int) x, (int) y)) {
                return entry.getKey();
            }
        }
        return null;
    }



    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        canvas.drawPath(path, paint);

        Paint textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(40);
        textPaint.setAntiAlias(true);

        canvas.drawText("C1", 220, 250, textPaint);
        canvas.drawText("C2", 370, 250, textPaint);
        canvas.drawText("C3", 540, 250, textPaint);
        canvas.drawText("C4", 690, 250, textPaint);
        canvas.drawText("C5", 700, 320, textPaint);
        canvas.drawText("C6", 850, 160, textPaint);
        canvas.drawText("C7", 850, 300, textPaint);
        canvas.drawText("C8", 800, 430, textPaint);
        canvas.drawText("A", 660, 560, textPaint);
        canvas.drawText("B", 540, 670, textPaint);
        canvas.drawText("C", 660, 800, textPaint);
    }

    private List<float[]> extractEdgesFromPath(Path path) {
        List<float[]> edges = new ArrayList<>();
        float[] points = path.approximate(0.1f);
        Log.d("PolygonView", "approximate() returned " + points.length + " points.");
        for (int i = 1; i < points.length / 3; i++) {
            float x0 = points[(i - 1) * 3 + 1];
            float y0 = points[(i - 1) * 3 + 2];
            float x1 = points[i * 3 + 1];
            float y1 = points[i * 3 + 2];
            Log.d("PolygonView", "Edge: (" + x0 + "," + y0 + ") → (" + x1 + "," + y1 + ")");
            edges.add(new float[]{x0, y0, x1, y1});
        }
        return edges;
    }
    private boolean onSegment(float xi, float yi, float xj, float yj, float xk, float yk) {
        return Math.min(xi, xj) <= xk && xk <= Math.max(xi, xj)
                && Math.min(yi, yj) <= yk && yk <= Math.max(yi, yj);
    }


    private boolean segmentsIntersect(float x1, float y1, float x2, float y2,
                                      float x3, float y3, float x4, float y4) {
        float d1 = direction(x3, y3, x4, y4, x1, y1);
        float d2 = direction(x3, y3, x4, y4, x2, y2);
        float d3 = direction(x1, y1, x2, y2, x3, y3);
        float d4 = direction(x1, y1, x2, y2, x4, y4);

        if ((d1 * d2 < 0) && (d3 * d4 < 0)) return true;

        if (d1 == 0 && onSegment(x3, y3, x4, y4, x1, y1)) return true;
        if (d2 == 0 && onSegment(x3, y3, x4, y4, x2, y2)) return true;
        if (d3 == 0 && onSegment(x1, y1, x2, y2, x3, y3)) return true;
        if (d4 == 0 && onSegment(x1, y1, x2, y2, x4, y4)) return true;

        return false;
    }

    private float direction(float xi, float yi, float xj, float yj, float xk, float yk) {
        return (xk - xi) * (yj - yi) - (xj - xi) * (yk - yi);
    }

    public boolean particlePathHitsWall(float x0, float y0, float x1, float y1) {
        Log.d("WallCheck", "Checking particle path: (" + x0 + "," + y0 + ") → (" + x1 + "," + y1 + ")");

        for (float[] edge : edges) {
            Log.d("WallCheck", "Checking against edge: (" + edge[0] + "," + edge[1] + ") → (" + edge[2] + "," + edge[3] + ")");
            if (segmentsIntersect(x0, y0, x1, y1, edge[0], edge[1], edge[2], edge[3])) {
                Log.d("WallCheck", "Particle path intersects with wall edge.");
                return true;
            }
        }
        Log.d("WallCheck", "Particle path does not intersect with any wall edges.");
        return false;
    }

    public boolean anyParticlePathHitsWall(particleTable oldTable, particleTable newTable) {
        initializeRegionIfNeeded();
        int count = oldTable.getParticleCount();
        boolean hitWall = false;
        for (int i = 0; i < count; i++) {
            double x0 = oldTable.getParticle(i).x;
            double y0 = oldTable.getParticle(i).y;
            double x1 = newTable.getParticle(i).x;
            double y1 = newTable.getParticle(i).y;

            if (particlePathHitsWall((float)x0, (float)y0, (float)x1, (float)y1)) {
                newTable.getParticle(i).weight = 0.0; // Set weight to 0 if it hits the wall
                hitWall = true;
            }
        }
        return hitWall;
    }

    public float getMapWidth() {
        return this.getWidth();
    }

    public float getMapHeight() {
        return this.getHeight();
    }

    public boolean isPointInsidePolygon(double x, double y) {
        // Cache the region for performance
        if (cachedRegion == null || cachedBounds == null) {
            cachedBounds = new android.graphics.RectF();
            path.computeBounds(cachedBounds, true);
            cachedRegion = new android.graphics.Region();
            cachedRegion.setPath(path, new android.graphics.Region(
                    (int) cachedBounds.left,
                    (int) cachedBounds.top,
                    (int) cachedBounds.right,
                    (int) cachedBounds.bottom));
        }
        return cachedRegion.contains((int) x, (int) y);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateCachedRegion();
        defineCells();
    }

    private void updateCachedRegion() {
        cachedBounds = new RectF();
        path.computeBounds(cachedBounds, true);
        cachedRegion = new Region();
        cachedRegion.setPath(path, new Region(
                (int) cachedBounds.left,
                (int) cachedBounds.top,
                (int) cachedBounds.right,
                (int) cachedBounds.bottom));
        edges = extractEdgesFromPath(path);
    }

    public void initializeRegionIfNeeded() {
        if (cachedRegion == null || cachedBounds == null) {
            updateCachedRegion();
        }
    }
}

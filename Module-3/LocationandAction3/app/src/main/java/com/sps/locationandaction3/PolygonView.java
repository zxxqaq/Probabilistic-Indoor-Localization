package com.sps.locationandaction3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

public class PolygonView extends View {

    private Paint paint;
    private Path path;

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
        path.lineTo(605.5F, 715.0F);
        path.lineTo(855.75F, 809.5F);
        path.lineTo(855.75F, 862.0F);
        path.lineTo(812, 862.0F);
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
}

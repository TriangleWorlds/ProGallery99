package com.example.progallery;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** A quiet, beveled geometric folder silhouette used behind each collection card. */
public class FolderShapeDrawable extends Drawable {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;
    public FolderShapeDrawable(int color) {
        this.color = color;
        fill.setColor(color);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(1.2f);
        edge.setColor(Color.argb(45, 255, 255, 255));
    }
    @Override public void draw(Canvas canvas) {
        RectF b = new RectF(getBounds());
        float c = Math.min(24f, b.width() * .08f);
        Path p = new Path();
        p.moveTo(b.left + c, b.top);
        p.lineTo(b.right - c, b.top);
        p.lineTo(b.right, b.top + c);
        p.lineTo(b.right, b.bottom - c);
        p.lineTo(b.right - c, b.bottom);
        p.lineTo(b.left + c, b.bottom);
        p.lineTo(b.left, b.bottom - c);
        p.lineTo(b.left, b.top + c);
        p.close();
        canvas.drawPath(p, fill);
        canvas.drawPath(p, edge);
    }
    @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
    @Override public void setColorFilter(android.graphics.ColorFilter cf) { fill.setColorFilter(cf); }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
}

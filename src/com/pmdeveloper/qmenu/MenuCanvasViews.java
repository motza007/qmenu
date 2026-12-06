package com.pmdeveloper.qmenu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Peach Blossom & Matcha Cream Aurora Backdrop + Segmented P/C/F Macro Bar for QMenu.
 */
public final class MenuCanvasViews {
    private MenuCanvasViews() {}

    public static class AuroraBackdropView extends View {
        private final boolean lightMode;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int lastW = -1, lastH = -1;
        private Shader[] orbShaders;
        private float[] orbCx, orbCy, orbR;

        public AuroraBackdropView(Context ctx, boolean light) {
            super(ctx);
            this.lightMode = light;
        }

        private void prepareOrbs(int w, int h) {
            if (w <= 0 || h <= 0) return;
            lastW = w;
            lastH = h;
            orbCx = new float[]{ w * 0.16f, w * 0.86f, w * 0.20f, w * 0.82f };
            orbCy = new float[]{ h * 0.12f, h * 0.32f, h * 0.66f, h * 0.88f };
            orbR  = new float[]{ w * 0.84f, w * 0.78f, w * 0.76f, w * 0.82f };
            int[] cols = lightMode
                    ? new int[]{
                    Color.argb(145, 253, 186, 116), // Peach Apricot
                    Color.argb(125, 134, 239, 172), // Soft Matcha Mint
                    Color.argb(125, 253, 164, 175), // Rose Blossom
                    Color.argb(130, 253, 224, 130)  // Honey Cream
            }
                    : new int[]{
                    Color.argb(115, 234, 88, 12),   // Warm Coral
                    Color.argb(95, 22, 163, 74),    // Deep Matcha
                    Color.argb(90, 225, 29, 72),    // Rose Ember
                    Color.argb(85, 245, 158, 11)    // Sunset Gold
            };
            orbShaders = new Shader[4];
            for (int i = 0; i < 4; i++) {
                orbShaders[i] = new RadialGradient(orbCx[i], orbCy[i], orbR[i],
                        new int[]{ cols[i], Color.argb(0, Color.red(cols[i]), Color.green(cols[i]), Color.blue(cols[i])) },
                        new float[]{ 0f, 1f }, Shader.TileMode.CLAMP);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            canvas.drawColor(MenuTheme.bg(lightMode));
            if (w != lastW || h != lastH || orbShaders == null) prepareOrbs(w, h);
            if (orbShaders != null) {
                for (int i = 0; i < 4; i++) {
                    orbPaint.setShader(orbShaders[i]);
                    canvas.drawCircle(orbCx[i], orbCy[i], orbR[i], orbPaint);
                }
                orbPaint.setShader(null);
            }
        }
    }

    /** Segmented horizontal micro-bar showing Protein (teal) / Carbs (amber) / Fat (coral). */
    public static class MacroBarView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private float pFrac = 0.25f, cFrac = 0.50f, fFrac = 0.25f;

        public MacroBarView(Context ctx) {
            super(ctx);
        }

        public void setMacros(int proteinG, int carbsG, int fatG) {
            int pCal = Math.max(1, proteinG * 4);
            int cCal = Math.max(1, carbsG * 4);
            int fCal = Math.max(1, fatG * 9);
            float sum = pCal + cCal + fCal;
            this.pFrac = pCal / sum;
            this.cFrac = cCal / sum;
            this.fFrac = fCal / sum;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float gap = h * 0.5f;
            float avail = Math.max(10f, w - 2f * gap);
            float x0 = 0f;
            float wp = avail * pFrac;
            float wc = avail * cFrac;
            float wf = Math.max(4f, avail - wp - wc);

            paint.setColor(Color.parseColor("#0D9488"));
            rf.set(x0, 0f, x0 + wp, h);
            canvas.drawRoundRect(rf, h / 2f, h / 2f, paint);

            float x1 = x0 + wp + gap;
            paint.setColor(Color.parseColor("#F59E0B"));
            rf.set(x1, 0f, x1 + wc, h);
            canvas.drawRoundRect(rf, h / 2f, h / 2f, paint);

            float x2 = x1 + wc + gap;
            paint.setColor(Color.parseColor("#EA580C"));
            rf.set(x2, 0f, Math.min(w, x2 + wf), h);
            canvas.drawRoundRect(rf, h / 2f, h / 2f, paint);
        }
    }
}

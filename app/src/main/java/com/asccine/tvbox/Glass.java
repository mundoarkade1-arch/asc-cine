package com.asccine.tvbox;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.os.SystemClock;
import android.util.DisplayMetrics;

/**
 * Visual liso do ASC Cine: fundo global + cards, painéis e menus de cor sólida.
 *
 * Mudou em relação à versão "vidro": sem desfoque, sem brilho no topo, sem véu, sem névoa.
 * Cada card é UMA forma de cor com uma linha fina de borda. Com foco: cor um degrau mais clara
 * e contorno dourado de 3dp. Os nomes das funções são os mesmos de antes, então nenhuma outra
 * tela precisou mudar.
 *
 * O fundo é UMA imagem (res/drawable-nodpi/bg_main.jpg). A camada de vinho é aplicada na
 * imagem uma única vez, ao carregar; depois cada quadro só desenha a imagem pronta.
 * PARA TROCAR O FUNDO: substitua bg_main.jpg (mesmo nome).
 */
final class Glass {

    /** Nível leve: botões, campos, itens pequenos. */
    static final int LIGHT = 0;
    /** Nível intermediário: cards principais, categorias, menu lateral. */
    static final int MID = 1;
    /** Nível forte: janelas, painéis importantes, menu lateral aberto. */
    static final int INTENSE = 2;

    // ---------- CONFIGURAÇÃO ----------

    /** Camada de vinho sobre o fundo (primeiro par de dígitos = opacidade: 66 = 40%). */
    static final int BACKGROUND_OVERLAY = 0x662A0615;
    /** Mantida só por compatibilidade: não há mais imagem desfocada. */
    static final int BLUR_OVERLAY = 0x802A0615;
    /** Sempre false: o visual liso não usa desfoque. */
    static final boolean BLUR = false;
    /** Parte da imagem que fica visível quando ela é cortada (0,5 = centro). */
    static final float FOCUS_X = 0.5f;
    static final float FOCUS_Y = 0.5f;

    /** Cor de cada nível (opacidade no primeiro par): vinho de cards, quase opaco. */
    private static final int[] FILL = {0xE643101F, 0xEE43101F, 0xF543101F};
    /** Cor do card com foco (um degrau mais clara). */
    private static final int FILL_FOCUS = 0xF552192B;

    // ---------- Fundo (carregado uma vez, fora da thread principal) ----------

    private static volatile Bitmap background;
    private static volatile boolean started;
    private static volatile boolean failed;

    private Glass() {
    }

    /** Começa a carregar o fundo (uma vez só, em segundo plano). */
    static void preload(Context c) {
        synchronized (Glass.class) {
            if (started) {
                return;
            }
            started = true;
        }
        final Context app = c.getApplicationContext();
        Thread t = new Thread(() -> load(app), "glass-load");
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        t.start();
    }

    private static void load(Context c) {
        try {
            Resources res = c.getResources();
            DisplayMetrics dm = res.getDisplayMetrics();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(res, R.drawable.bg_main, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= dm.widthPixels) {
                sample *= 2;
            }
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = sample;
            Bitmap bg = BitmapFactory.decodeResource(res, R.drawable.bg_main, d);
            if (bg == null) {
                failed = true;
                return;
            }
            // A camada de vinho entra na imagem agora, uma vez só.
            Bitmap baked = Bitmap.createBitmap(bg.getWidth(), bg.getHeight(),
                    Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(baked);
            cv.drawBitmap(bg, 0, 0, null);
            cv.drawColor(BACKGROUND_OVERLAY);
            bg.recycle();
            background = baked;
        } catch (Exception | OutOfMemoryError e) {
            failed = true;
        }
    }

    /** Ajusta a imagem para cobrir w x h sem distorcer (corta o excesso). */
    private static void cover(Matrix m, int bw, int bh, int w, int h) {
        float s = Math.max(w / (float) bw, h / (float) bh);
        m.setScale(s, s);
        m.postTranslate((w - bw * s) * FOCUS_X, (h - bh * s) * FOCUS_Y);
    }

    // ---------- Fundo global ----------

    /** Coloca o fundo global na janela da tela. Chamado por AppPrefs.applyWindow. */
    static void applyBackdrop(Activity a) {
        preload(a);
        a.getWindow().setBackgroundDrawable(new Backdrop());
    }

    /** Fundo global para janelas próprias (teclados, diálogos de tela cheia). */
    static Drawable backdrop(Context c) {
        preload(c);
        return new Backdrop();
    }

    /** Imagem de fundo já pronta. Se ainda não carregou, mostra o vinho escuro de sempre. */
    private static final class Backdrop extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Matrix m = new Matrix();
        private final Runnable retry = this::invalidateSelf;
        private Bitmap lastBitmap;

        @Override
        protected void onBoundsChange(Rect b) {
            lastBitmap = null;
        }

        @Override
        public void draw(Canvas canvas) {
            Bitmap bg = background;
            if (bg == null) {
                canvas.drawColor(C.BG);
                if (!failed) {
                    unscheduleSelf(retry);
                    scheduleSelf(retry, SystemClock.uptimeMillis() + 150);
                }
                return;
            }
            if (lastBitmap != bg) {
                Rect b = getBounds();
                cover(m, bg.getWidth(), bg.getHeight(), b.width(), b.height());
                lastBitmap = bg;
            }
            canvas.drawBitmap(bg, m, paint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    // ---------- Cards e painéis ----------

    /** Card parado (sem estados). */
    static Drawable drawable(Context c, int level, float radiusDp) {
        return new FlatDrawable(level, Ui.dp(c, radiusDp), null, true, false, Ui.dp(c, 1), 0);
    }

    /** Card com borda de destaque discreta (aviso de vencimento, código do aparelho). */
    static Drawable tinted(Context c, int level, float radiusDp, float strokeDp) {
        return new FlatDrawable(level, Ui.dp(c, radiusDp), null, true, false,
                Ui.dp(c, strokeDp), C.ACCENT_40);
    }

    /** Só a linha de borda, sem preencher: vai por cima de capas. */
    static Drawable frame(Context c, float radiusDp) {
        return new FlatDrawable(LIGHT, Ui.dp(c, radiusDp), null, false, false, Ui.dp(c, 1), 0);
    }

    /** Menu lateral: cantos arredondados só do lado direito. */
    static Drawable sidebar(Context c, boolean open) {
        float r = Ui.dp(c, 20);
        float[] radii = {0, 0, r, r, r, r, 0, 0};
        return new FlatDrawable(open ? INTENSE : MID, r, radii, true, false, Ui.dp(c, 1), 0);
    }

    /** Em repouso é card; com foco fica mais claro e ganha contorno dourado. */
    static StateListDrawable focusBg(Context c, int level, float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        Drawable on = focused(c, level, radiusDp);
        s.addState(new int[]{android.R.attr.state_focused}, on);
        s.addState(new int[]{android.R.attr.state_pressed}, on);
        s.addState(new int[]{}, drawable(c, level, radiusDp));
        return s;
    }

    /** Em repouso é transparente; com foco vira card com contorno dourado. */
    static StateListDrawable focusOnly(Context c, int level, float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        Drawable on = focused(c, level, radiusDp);
        s.addState(new int[]{android.R.attr.state_focused}, on);
        s.addState(new int[]{android.R.attr.state_pressed}, on);
        s.addState(new int[]{}, new ColorDrawable(0x00000000));
        return s;
    }

    /** Como focusBg, mas também acende quando o item está "selecionado" (listas e grades). */
    static StateListDrawable selectBg(Context c, int level, float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        Drawable on = focused(c, level, radiusDp);
        s.addState(new int[]{android.R.attr.state_selected}, on);
        s.addState(new int[]{android.R.attr.state_focused}, on);
        s.addState(new int[]{android.R.attr.state_pressed}, on);
        s.addState(new int[]{}, drawable(c, level, radiusDp));
        return s;
    }

    private static Drawable focused(Context c, int level, float radiusDp) {
        return new FlatDrawable(level, Ui.dp(c, radiusDp), null, true, true, Ui.dp(c, 3), 0);
    }

    // ---------- O desenho: uma cor e uma borda ----------

    private static final class FlatDrawable extends Drawable {
        private final float radius;
        private final float[] radii;
        private final boolean fill;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF edgeRect = new RectF();
        private final Path path = new Path();
        private final Path edgePath = new Path();
        private final float half;

        FlatDrawable(int level, float radius, float[] radii, boolean fill, boolean focused,
                     int borderPx, int borderColor) {
            this.radius = radius;
            this.radii = radii;
            this.fill = fill;
            half = borderPx / 2f;
            fillPaint.setColor(focused ? FILL_FOCUS : FILL[level]);
            edgePaint.setStyle(Paint.Style.STROKE);
            edgePaint.setStrokeWidth(borderPx);
            edgePaint.setColor(focused ? C.GLOW : (borderColor != 0 ? borderColor : C.LINE));
        }

        @Override
        protected void onBoundsChange(Rect b) {
            rect.set(b);
            edgeRect.set(b.left + half, b.top + half, b.right - half, b.bottom - half);
            if (radii != null) {
                path.reset();
                path.addRoundRect(rect, radii, Path.Direction.CW);
                edgePath.reset();
                edgePath.addRoundRect(edgeRect, radii, Path.Direction.CW);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            if (rect.isEmpty()) {
                return;
            }
            if (radii == null) {
                if (fill) {
                    canvas.drawRoundRect(rect, radius, radius, fillPaint);
                }
                float r = Math.max(0f, radius - half);
                canvas.drawRoundRect(edgeRect, r, r, edgePaint);
            } else {
                if (fill) {
                    canvas.drawPath(path, fillPaint);
                }
                canvas.drawPath(edgePath, edgePaint);
            }
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}

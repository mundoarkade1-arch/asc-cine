package com.asccine.tvbox;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

/** Ferramentas visuais: medidas, formas, fontes, botões e rótulos no estilo do app. */
final class Ui {

    static final int PRIMARY = 0;
    static final int DARK = 1;
    static final int ACCENT = 2;

    private static Typeface bold;
    private static Typeface medium;

    private Ui() {
    }

    /**
     * Unidade do app: a tela é tratada como 960 x 540 e tudo (medidas e textos) cresce ou
     * encolhe junto com ela. Vale o menor dos dois lados, então cabe em qualquer formato
     * (16:9, 4:3, ultra larga) e em qualquer resolução (720p, 1080p, 4K), sem depender da
     * densidade que o aparelho informa.
     */
    static float unit(Context c) {
        android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
        return Math.min(dm.widthPixels / 960f, dm.heightPixels / 540f);
    }

    static int dp(Context c, float v) {
        return Math.round(v * unit(c));
    }

    /** Tamanho de texto na mesma unidade das medidas (no lugar de setTextSize em sp). */
    static void textSize(TextView v, float size) {
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit(v.getContext()));
    }

    static int screenW(Context c) {
        return c.getResources().getDisplayMetrics().widthPixels;
    }

    static int screenH(Context c) {
        return c.getResources().getDisplayMetrics().heightPixels;
    }

    static GradientDrawable shape(int fill, float radiusPx, int stroke, int strokePx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            g.setStroke(strokePx, stroke);
        }
        return g;
    }

    static synchronized Typeface bold(Context c) {
        if (bold == null) {
            try {
                bold = ResourcesCompat.getFont(c.getApplicationContext(), R.font.poppins_bold);
            } catch (Exception ignored) {
                bold = null;
            }
            if (bold == null) {
                bold = Typeface.DEFAULT_BOLD;
            }
        }
        return bold;
    }

    static synchronized Typeface medium(Context c) {
        if (medium == null) {
            try {
                medium = ResourcesCompat.getFont(c.getApplicationContext(), R.font.poppins_medium);
            } catch (Exception ignored) {
                medium = null;
            }
            if (medium == null) {
                medium = Typeface.DEFAULT;
            }
        }
        return medium;
    }

    /** Texto comum (fonte do sistema). */
    static TextView text(Context c, CharSequence t, float sp, int color) {
        TextView v = new TextView(c);
        v.setText(t);
        textSize(v, sp);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        return v;
    }

    /** Título: fonte de destaque, em negrito. */
    static TextView title(Context c, CharSequence t, float sp, int color) {
        TextView v = text(c, t, sp, color);
        v.setTypeface(bold(c));
        return v;
    }

    /** Botão que recebe foco. style: PRIMARY e ACCENT (vinho de destaque, texto branco) ou DARK (vidro). */
    static TextView button(Context c, CharSequence label, int style) {
        TextView b = new TextView(c);
        b.setText(label);
        textSize(b, 18);
        b.setTypeface(medium(c));
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setFocusable(true);
        b.setClickable(true);
        b.setPadding(dp(c, 22), dp(c, 14), dp(c, 22), dp(c, 14));
        int fill;
        int textColor;
        int stroke;
        int strokePx;
        if (style == PRIMARY || style == ACCENT) {
            fill = C.ACCENT;
            textColor = C.ON_ACCENT;
            stroke = C.ACCENT;
            strokePx = 0;
        } else {
            fill = C.SURFACE;
            textColor = C.TEXT;
            stroke = C.LINE;
            strokePx = dp(c, 1);
        }
        b.setTextColor(textColor);
        if (style == DARK) {
            b.setBackground(Glass.focusBg(c, Glass.LIGHT, 14));
        } else {
            b.setBackground(focusBg(c, fill, fill, 14, stroke, strokePx));
        }
        return b;
    }

    /** Aba/botão de escolha: vinho cheio quando ativo, vidro quando não. */
    static StateListDrawable tabBg(Context c, boolean on) {
        return on ? focusBg(c, C.ACCENT, C.ACCENT, 14, C.LINE, dp(c, 1))
                : Glass.focusBg(c, Glass.LIGHT, 14);
    }

    /** Fundo com contorno de brilho quando recebe foco. */
    static StateListDrawable focusBg(Context c, int fill, int fillFocus, float radiusDp,
                                     int stroke, int strokePx) {
        float r = dp(c, radiusDp);
        StateListDrawable s = new StateListDrawable();
        GradientDrawable on = shape(fillFocus, r, C.GLOW, dp(c, 3));
        s.addState(new int[]{android.R.attr.state_focused}, on);
        s.addState(new int[]{android.R.attr.state_pressed}, on);
        s.addState(new int[]{}, shape(fill, r, stroke, strokePx));
        return s;
    }

    /** Retângulo vinho com texto branco. */
    static TextView accentTag(Context c, CharSequence t) {
        TextView v = title(c, t, 13, C.ON_ACCENT);
        v.setBackground(shape(C.ACCENT, dp(c, 6), 0, 0));
        v.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4));
        return v;
    }

    /** Retângulo vinho grande (rótulo "Filmes"/"Séries" do Top 10). Texto branco. */
    static TextView accentTagBig(Context c, CharSequence t, float sp) {
        TextView v = title(c, t, sp, C.ON_ACCENT);
        v.setBackground(shape(C.ACCENT, dp(c, 10), 0, 0));
        v.setPadding(dp(c, 18), dp(c, 6), dp(c, 18), dp(c, 6));
        return v;
    }

    /** Pílula escura pequena (nota, gênero). */
    static TextView pill(Context c, CharSequence t, float sp, int fill, int color) {
        TextView v = text(c, t, sp, color);
        v.setBackground(shape(fill, dp(c, 20), 0, 0));
        v.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
        return v;
    }

    static ImageView icon(Context c, int res, int sizeDp, int tint) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setColorFilter(tint);
        v.setLayoutParams(new android.widget.LinearLayout.LayoutParams(dp(c, sizeDp),
                dp(c, sizeDp)));
        return v;
    }

    /** Pinta uma parte do texto (como "assistindo" em vinho). */
    static CharSequence highlight(String full, String part, int color) {
        android.text.SpannableString sp = new android.text.SpannableString(full);
        int i = full.indexOf(part);
        if (i >= 0) {
            sp.setSpan(new android.text.style.ForegroundColorSpan(color), i, i + part.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sp;
    }

    /** Largura da capa nas grades (6 colunas, conforme a largura da tela). */
    static int gridPw(Context c) {
        int content = screenW(c) - dp(c, 72) - dp(c, 56);
        return content / 6 - dp(c, 20);
    }

    /** Largura da capa nas faixas da Home (um pouco menor que na grade). */
    static int rowPw(Context c) {
        return Math.round(gridPw(c) * 0.8f);
    }

    /** Largura da capa no Top 10: maior que nas outras faixas (e que na grade). */
    static int topPw(Context c) {
        return Math.round(gridPw(c) * 1.2f);
    }

    /** Deixa o sistema escolher onde começa o foco. */
    static void focus(View v) {
        if (v != null) {
            v.requestFocus();
        }
    }

    static void toast(Activity a, String msg) {
        android.widget.Toast.makeText(a, msg, android.widget.Toast.LENGTH_SHORT).show();
    }
}

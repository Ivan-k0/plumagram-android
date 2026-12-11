/*
 * This file is a part of TGx101, a modification of Telegram X
 * Copyright © 2026 1vank0 (https://github.com/Ivan-k0/plumagram-android)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;

/**
 * (user 2026-12-11 «в настройках Хранилища нужна небольшая визуализация, как оно примерно выглядит, и краткое описание:
 * что это, для чего, про метки, про теги, про реакции, что можно поделиться папкой; 3–4 строки, красиво, наглядно»):
 * the top of the Storage settings — a small drawn Storage (folder capsules, a record with a tag and a reaction, a
 * folder's share mark), and under it four lines, each with its word in bold colour.
 */
public class Tgx101SavedIntroView extends LinearLayout {
  public Tgx101SavedIntroView (Context context) {
    super(context);
    setOrientation(VERTICAL);
    setPadding(Screen.dp(16f), Screen.dp(14f), Screen.dp(16f), Screen.dp(14f));
    addView(new Picture(context), new LayoutParams(LayoutParams.MATCH_PARENT, Screen.dp(170f)));
    TextView text = new TextView(context);
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    text.setLineSpacing(Screen.dp(5f), 1f);
    text.setTypeface(Fonts.getRobotoRegular());
    LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    lp.topMargin = Screen.dp(14f);
    addView(text, lp);
    this.text = text;
    setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    setText();
  }

  private final TextView text;

  public void setText () {
    setBackgroundColor(Theme.getColor(ColorId.filling));
    text.setTextColor(Theme.getColor(ColorId.text));
    int accent = Theme.getColor(ColorId.textNeutral);
    SpannableStringBuilder b = new SpannableStringBuilder();
    line(b, "📁", R.string.Tgx101SavedIntroFolders, R.string.Tgx101SavedIntroFoldersText, accent);
    line(b, "🏷", R.string.Tgx101SavedIntroTags, R.string.Tgx101SavedIntroTagsText, accent);
    line(b, "❤️", R.string.Tgx101SavedIntroReactions, R.string.Tgx101SavedIntroReactionsText, accent);
    line(b, "🔗", R.string.Tgx101SavedIntroShare, R.string.Tgx101SavedIntroShareText, accent);
    text.setText(Emoji.instance().replaceEmoji(b));
    for (int i = 0; i < getChildCount(); i++) getChildAt(i).invalidate();
  }

  private static void line (SpannableStringBuilder b, String emoji, int titleRes, int textRes, int accent) {
    if (b.length() > 0) b.append('\n');
    b.append(emoji).append("  ");
    int start = b.length();
    b.append(Lang.getString(titleRes));
    b.setSpan(new ForegroundColorSpan(accent), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    b.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    b.append(" — ").append(Lang.getString(textRes));
  }

  /** The drawn Storage: a screen card, three folder capsules (the first chosen, the last shared), two records. */
  private static class Picture extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    Picture (Context context) {
      super(context);
      stroke.setStyle(Paint.Style.STROKE);
      label.setTypeface(Fonts.getRobotoMedium());
    }

    private void round (Canvas c, float l, float t, float r, float b, float radius, int color) {
      fill.setColor(color);
      rect.set(l, t, r, b);
      c.drawRoundRect(rect, Screen.dp(radius), Screen.dp(radius), fill);
    }

    // the same look as the other MagiX examples: a phone screen in the chat's colours, its header on top
    @Override
    protected void onDraw (Canvas c) {
      int w = getWidth(), h = getHeight();
      int accent = Theme.getColor(ColorId.fillingPositive);
      int text = Theme.getColor(ColorId.text), light = Theme.getColor(ColorId.textLight);
      int bubble = Theme.getColor(ColorId.bubbleOut_background);
      round(c, 0, 0, w, h, 16f, Theme.getColor(ColorId.chatBackground));
      // header
      float hh = Screen.dp(40f);
      c.save();
      c.clipRect(0, 0, w, hh);
      round(c, 0, 0, w, hh + Screen.dp(16f), 16f, Theme.getColor(ColorId.headerBackground));
      c.restore();
      android.text.TextPaint title = org.thunderdog.challegram.tool.Paints.getMediumTextPaint(14f, Theme.getColor(ColorId.headerText), false);
      c.drawText(Lang.getString(R.string.Tgx101BirdStorage), Screen.dp(14f), hh / 2f + Screen.dp(5f), title);

      // folder capsules
      float pad = Screen.dp(10f), capH = Screen.dp(26f), y = hh + Screen.dp(8f);
      label.setTextSize(Screen.dp(12f));
      String[] names = {Lang.getString(R.string.Tgx101SavedIntroPicAll), Lang.getString(R.string.Tgx101SavedIntroPicRecipes), Lang.getString(R.string.Tgx101SavedIntroPicWork)};
      int[] dots = {accent, 0xFFE8A33D, 0xFF5B8DEF};
      int filling = Theme.getColor(ColorId.filling);
      float x = pad;
      for (int i = 0; i < names.length; i++) {
        float tw = label.measureText(names[i]);
        float cw = Screen.dp(28f) + tw + Screen.dp(12f) + (i == 2 ? Screen.dp(16f) : 0);
        if (x + cw > w - pad) break;
        boolean chosen = i == 0;
        fill.setColor(chosen ? accent : filling);
        rect.set(x, y, x + cw, y + capH);
        c.drawRoundRect(rect, capH / 2f, capH / 2f, fill);
        float cx = x + Screen.dp(14f);
        fill.setColor(chosen ? 0xFFFFFFFF : dots[i]);
        c.drawCircle(cx, y + capH / 2f, Screen.dp(4f), fill);
        label.setColor(chosen ? 0xFFFFFFFF : text);
        c.drawText(names[i], cx + Screen.dp(10f), y + capH / 2f + Screen.dp(4.5f), label);
        if (i == 2) drawShare(c, x + cw - Screen.dp(15f), y + capH / 2f, light);
        x += cw + Screen.dp(6f);
      }

      // two records: one with a tag, one with a reaction
      float top = y + capH + Screen.dp(10f);
      float bh = (h - pad - top - Screen.dp(8f)) / 2f;
      drawRecord(c, pad + Screen.dp(30f), top, w - pad, top + bh, bubble, light, true, accent, text);
      drawRecord(c, pad + Screen.dp(70f), top + bh + Screen.dp(8f), w - pad, top + bh * 2 + Screen.dp(8f), bubble, light, false, accent, text);
    }

    private void drawRecord (Canvas c, float l, float t, float rr, float b, int bubble, int light, boolean tag, int accent, int text) {
      float r = Screen.dp(12f);
      rect.set(l, t, rr, b);
      fill.setColor(bubble);
      c.drawRoundRect(rect, r, r, fill);
      // text lines
      fill.setColor(Theme.getColor(ColorId.bubbleOut_text));
      fill.setAlpha(90);
      float lh = Screen.dp(6f), ly = t + Screen.dp(11f);
      rect.set(l + Screen.dp(12f), ly, rr - Screen.dp(60f), ly + lh);
      c.drawRoundRect(rect, lh / 2f, lh / 2f, fill);
      rect.set(l + Screen.dp(12f), ly + Screen.dp(11f), l + (rr - l) * 0.55f, ly + Screen.dp(11f) + lh);
      c.drawRoundRect(rect, lh / 2f, lh / 2f, fill);
      fill.setAlpha(255);
      // the chip
      label.setTextSize(Screen.dp(11.5f));
      String chip = tag ? "#" + Lang.getString(R.string.Tgx101SavedIntroPicTag) : "❤ 1";
      float cw = label.measureText(chip) + Screen.dp(16f), ch = Screen.dp(20f);
      float cy = b - Screen.dp(8f) - ch;
      rect.set(rr - Screen.dp(10f) - cw, cy, rr - Screen.dp(10f), cy + ch);
      fill.setColor(accent);
      fill.setAlpha(tag ? 40 : 255);
      c.drawRoundRect(rect, ch / 2f, ch / 2f, fill);
      fill.setAlpha(255);
      label.setColor(tag ? accent : 0xFFFFFFFF);
      c.drawText(chip, rect.left + Screen.dp(8f), rect.centerY() + Screen.dp(4f), label);
    }

    // the share mark: an arrow out of a box corner
    private void drawShare (Canvas c, float cx, float cy, int color) {
      stroke.setColor(color);
      stroke.setStrokeWidth(Screen.dp(1.6f));
      stroke.setStrokeCap(Paint.Cap.ROUND);
      stroke.setStrokeJoin(Paint.Join.ROUND);
      float s = Screen.dp(5f);
      path.reset();
      path.moveTo(cx - s, cy + s);
      path.lineTo(cx + s, cy - s);
      path.moveTo(cx - s * 0.1f, cy - s);
      path.lineTo(cx + s, cy - s);
      path.lineTo(cx + s, cy + s * 0.1f);
      c.drawPath(path, stroke);
    }
  }
}

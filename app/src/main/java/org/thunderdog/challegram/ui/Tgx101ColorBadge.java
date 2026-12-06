package org.thunderdog.challegram.ui;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.View;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.DrawModifier;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-05, mockup «кнопка Цвет и узор», variant 1): on the right of the «Цвет и узор» row — a circle of
 * the name's colour, split like in the picker for two or three colours, and the background emoji in a rounded tile
 */
final class Tgx101ColorBadge implements DrawModifier {
  private static final float CIRCLE = 22f, TILE = 28f, GAP = 10f, RIGHT = 18f;

  private final int[] colors;
  private final long emojiId;
  private Text emoji;

  Tgx101ColorBadge (Tdlib tdlib, SettingView view, int accentColorId, long emojiId) {
    TdlibAccentColor color = tdlib.accentColor(Math.max(0, accentColorId));
    TdApi.AccentColor remote = color.getRemoteAccentColor();
    int[] list = remote != null ? (Theme.isDark() ? remote.darkThemeColors : remote.lightThemeColors) : null;
    if (list == null || list.length == 0) {
      colors = new int[] {color.getVerticalLineColor()};
    } else {
      colors = new int[list.length];
      for (int i = 0; i < list.length; i++) colors[i] = 0xff000000 | list[i];
    }
    this.emojiId = emojiId;
    if (emojiId != 0) {
      String star = "⭐";
      TdApi.FormattedText formatted = new TdApi.FormattedText(star, new TdApi.TextEntity[] {
        new TdApi.TextEntity(0, star.length(), new TdApi.TextEntityTypeCustomEmoji(emojiId))
      });
      final int tint = colors[0];
      TextColorSet set = new TextColorSet() {
        @Override
        public int defaultTextColor () {
          return tint;
        }

        @Override
        public long mediaTextComplexColor () {
          return Theme.newComplexColor(false, tint);
        }
      };
      emoji = new Text.Builder(formatted.text, Screen.dp(100f), Paints.robotoStyleProvider(16f), set)
        .singleLine()
        .entities(TextEntity.valueOf(tdlib, formatted, null), (t, specificMedia) -> {
          if (!t.invalidateMediaContent(view.getComplexReceiver(), specificMedia)) {
            t.requestMedia(view.getComplexReceiver(), 0, 1);
          }
          view.invalidate();
        })
        .build();
      emoji.requestMedia(view.getComplexReceiver(), 0, 1);
    }
  }

  long emojiId () {
    return emojiId;
  }

  @Override
  public int getWidth () {
    return Screen.dp(CIRCLE + RIGHT + 8f + (emojiId != 0 ? GAP + TILE : 0));
  }

  @Override
  public void afterDraw (View view, Canvas c) {
    boolean rtl = Lang.rtl();
    int width = view.getMeasuredWidth();
    float cy = view.getMeasuredHeight() / 2f;
    float x = Screen.dp(RIGHT); // distance from the far edge, growing inwards
    if (emojiId != 0) {
      float tile = Screen.dp(TILE);
      float left = rtl ? x : width - x - tile;
      RectF r = Paints.getRectF();
      r.set(left, cy - tile / 2f, left + tile, cy + tile / 2f);
      c.drawRoundRect(r, Screen.dp(8f), Screen.dp(8f), Paints.fillingPaint(ColorUtils.alphaColor(.08f, Theme.getColor(ColorId.text))));
      if (emoji != null && emoji.getWidth() > 0) {
        float size = Screen.dp(18f), own = Math.max(1, emoji.getHeight()), scale = size / own;
        int saved = Views.save(c);
        c.translate(left + tile / 2f - emoji.getWidth() * scale / 2f, cy - own * scale / 2f);
        c.scale(scale, scale);
        emoji.draw(c, 0, emoji.getWidth(), 0, 0, null, 1f, ((SettingView) view).getComplexReceiver());
        Views.restore(c, saved);
      }
      x += tile + Screen.dp(GAP);
    }
    float rad = Screen.dp(CIRCLE) / 2f;
    float cx = rtl ? x + rad : width - x - rad;
    RectF oval = new RectF(cx - rad, cy - rad, cx + rad, cy + rad);
    float sweep = 360f / colors.length;
    for (int k = 0; k < colors.length; k++) {
      c.drawArc(oval, 90 + k * sweep, sweep, true, Paints.fillingPaint(colors[k]));
    }
  }
}

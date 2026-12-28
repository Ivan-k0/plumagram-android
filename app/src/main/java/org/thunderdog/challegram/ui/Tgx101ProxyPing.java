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

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.TextPaint;
import android.view.View;
import android.widget.LinearLayout;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (4PDA 2026-11-30 «на главном экране пинг подключённого прокси… если пинг большой — сразу видно, что нужно
 * переключить», user 2026-12-04 mock-up variant «А»): a pill «shield · 59 ms» in the main header before the search, only
 * while a proxy is on. Green up to 150 ms, yellow up to 500, red with no answer; asked again every 30 s while it's seen.
 * A tap opens the quick proxy sheet. Turned off in Settings › Proxy (tgx101_proxy_ping_main)
 */
@SuppressLint("ViewConstructor")
public final class Tgx101ProxyPing extends View {
  private static final long CHECK_MS = 3000, PING_EVERY_MS = 30000;
  private static final ArrayList<WeakReference<Tgx101ProxyPing>> ALL = new ArrayList<>();

  /** The toggle in the proxy settings changed: every pill looks again at once */
  public static void refreshAll () {
    Iterator<WeakReference<Tgx101ProxyPing>> it = ALL.iterator();
    while (it.hasNext()) {
      Tgx101ProxyPing v = it.next().get();
      if (v == null) {
        it.remove();
      } else {
        v.lastPingAt = 0;
        v.check();
      }
    }
  }

  public static Tgx101ProxyPing add (ViewController<?> c, LinearLayout menu, int headerIconColorId, @androidx.annotation.Nullable Runnable onWidthChanged) {
    Tgx101ProxyPing v = new Tgx101ProxyPing(c, headerIconColorId);
    v.onWidthChanged = onWidthChanged;
    menu.addView(v, Lang.rtl() ? 0 : -1);
    v.check();
    return v;
  }

  private final ViewController<?> controller;
  private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

  private int proxyId = Settings.PROXY_ID_NONE;
  private long lastPingAt;
  private int pingRequest;
  /** ms; -1 no answer; -2 not asked yet */
  private long pingMs = -2;
  private String text = "…";
  private boolean attached;

  private final int iconColorId;
  private @androidx.annotation.Nullable Runnable onWidthChanged;
  private int reportedWidth = -1;

  /**
   * TGx101 (user 2026-12-04 screenshot «папки испарялись в нём, как в лупе»): the room the pill takes in the header — the
   * folder tabs end before it, as before the search
   */
  public int takenWidth () {
    return getVisibility() == View.VISIBLE ? fullWidth() : 0;
  }

  private int fullWidth () {
    return Screen.dp(MARGIN * 2 + ICON) + Math.max(0, badgeWidth() - Screen.dp(BADGE_OVERHANG));
  }

  private void reportWidth () {
    int w = takenWidth();
    if (w != reportedWidth) {
      reportedWidth = w;
      if (onWidthChanged != null) UI.post(onWidthChanged);
    }
  }

  private Tgx101ProxyPing (ViewController<?> c, int iconColorId) {
    super(c.context());
    this.controller = c;
    this.iconColorId = iconColorId;
    ALL.add(new WeakReference<>(this));
    textPaint.setTypeface(Fonts.getRobotoMedium());
    textPaint.setTextSize(Screen.dp(9f));
    setVisibility(View.GONE);
    setOnClickListener(v -> Tgx101ProxyQuick.show(controller));
    setClickable(true);
  }

  private final Runnable loop = new Runnable() {
    @Override
    public void run () {
      if (!attached || !windowShown) return;
      check();
      postDelayed(this, CHECK_MS);
    }
  };

  private boolean windowShown;

  @Override
  protected void onWindowVisibilityChanged (int visibility) {
    super.onWindowVisibilityChanged(visibility);
    // with the app away or the screen off the view stays attached, and the proxy was asked every 30 s for nobody
    windowShown = visibility == View.VISIBLE;
    removeCallbacks(loop);
    if (windowShown) post(loop);
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    attached = true;
    removeCallbacks(loop);
    post(loop);
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    attached = false;
    removeCallbacks(loop);
  }

  private void check () {
    final int id = Settings.instance().tgx101ProxyPingMain() ? Settings.instance().getEffectiveProxyId() : Settings.PROXY_ID_NONE;
    final Settings.Proxy proxy = id != Settings.PROXY_ID_NONE ? Settings.instance().getProxyConfig(id) : null;
    final boolean show = proxy != null && proxy.proxy != null;
    if ((getVisibility() == View.VISIBLE) != show) {
      setVisibility(show ? View.VISIBLE : View.GONE);
      reportWidth();
    }
    if (!show) {
      proxyId = Settings.PROXY_ID_NONE;
      return;
    }
    long now = SystemClock.uptimeMillis();
    if (id != proxyId) {
      proxyId = id;
      setPing(-2);
      lastPingAt = 0;
    }
    if (lastPingAt != 0 && now - lastPingAt < PING_EVERY_MS) {
      return;
    }
    lastPingAt = now;
    final int request = ++pingRequest;
    final long startedAt = now;
    controller.tdlib().client().send(new TdApi.PingProxy(proxy.proxy), result -> UI.post(() -> {
      if (request != pingRequest || proxyId != id) return;
      if (result.getConstructor() == TdApi.Seconds.CONSTRUCTOR) {
        setPing(Math.max(1, Math.round(((TdApi.Seconds) result).seconds * 1000.0)));
      } else {
        setPing(-1);
      }
      org.thunderdog.challegram.Tgx101Diag.mark("proxy ping (main header): " + (pingMs >= 0 ? pingMs + " ms" : "no answer") + " in " + (SystemClock.uptimeMillis() - startedAt) + " ms");
    }));
  }

  private void setPing (long ms) {
    pingMs = ms;
    String newText = ms >= 1000 ? "1с+" : ms >= 0 ? String.valueOf(ms) : ms == -1 ? "!" : "…"; // the counter: up to 3 digits, «1с+» a second or more, «!» no answer
    if (!newText.equals(text)) {
      boolean resize = newText.length() != text.length();
      text = newText;
      if (resize) {
        requestLayout();
        reportWidth();
      }
    }
    invalidate();
  }

  private int shieldColor () {
    if (pingMs == -1) return 0xffff6b6b;
    if (pingMs == -2) return ColorUtils.alphaColor(.6f, iconColor());
    if (pingMs <= 150) return 0xff5fd38a;
    if (pingMs <= 500) return 0xfff2c14e;
    return 0xffff8a5c;
  }

  private int iconColor () {
    return Theme.getColor(iconColorId);
  }

  // user 2026-12-04 «щит в стиле наших папок, обводка другого цвета, без заливки, цифры справа снизу»: the header icons'
  // 24 dp box on their line, the shield's outline in the quality's colour, the number a counter at its lower right
  private static final float ICON = 24f, MARGIN = 6f, BADGE_H = 14f, BADGE_PAD = 3.5f, BADGE_OVERHANG = 9f;
  private final android.graphics.Path shieldPath = new android.graphics.Path();
  private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF badgeRect = new RectF(), ringRect = new RectF();

  private int badgeWidth () {
    return Math.max(Screen.dp(BADGE_H), (int) Math.ceil(textPaint.measureText(text)) + Screen.dp(BADGE_PAD * 2));
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int w = fullWidth();
    setMeasuredDimension(w, getDefaultSize(Screen.dp(56f), heightMeasureSpec));
  }

  @Override
  protected void onDraw (Canvas c) {
    final float box = Screen.dp(ICON);
    final float left = Screen.dp(MARGIN), top = (getHeight() - box) / 2f;
    final float u = box / 24f; // the Material shield's own 24-unit frame
    shieldPath.reset();
    shieldPath.moveTo(left + 12 * u, top + 2 * u);
    shieldPath.lineTo(left + 4 * u, top + 5.5f * u);
    shieldPath.lineTo(left + 4 * u, top + 11 * u);
    shieldPath.cubicTo(left + 4 * u, top + 16 * u, left + 7.4f * u, top + 20.6f * u, left + 12 * u, top + 22 * u);
    shieldPath.cubicTo(left + 16.6f * u, top + 20.6f * u, left + 20 * u, top + 16 * u, left + 20 * u, top + 11 * u);
    shieldPath.lineTo(left + 20 * u, top + 5.5f * u);
    shieldPath.close();
    strokePaint.setStyle(Paint.Style.STROKE);
    strokePaint.setStrokeJoin(Paint.Join.ROUND);
    strokePaint.setStrokeWidth(Screen.dp(2f));
    strokePaint.setColor(shieldColor());
    c.drawPath(shieldPath, strokePaint);

    // the counter: the quality's colour, white digits, ringed by the header so it stands off the shield
    final float bw = badgeWidth(), bh = Screen.dp(BADGE_H);
    final float bcx = left + 19 * u, bcy = top + 19 * u;
    badgeRect.set(bcx - bw / 2f, bcy - bh / 2f, bcx + bw / 2f, bcy + bh / 2f);
    final float ring = Screen.dp(1.5f);
    strokePaint.setStyle(Paint.Style.FILL);
    strokePaint.setColor(Theme.headerColor());
    ringRect.set(badgeRect.left - ring, badgeRect.top - ring, badgeRect.right + ring, badgeRect.bottom + ring);
    c.drawRoundRect(ringRect, bh / 2f + ring, bh / 2f + ring, strokePaint);
    strokePaint.setColor(shieldColor());
    c.drawRoundRect(badgeRect, bh / 2f, bh / 2f, strokePaint);
    textPaint.setColor(0xffffffff);
    float tw = textPaint.measureText(text);
    c.drawText(text, bcx - tw / 2f, bcy - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint);
  }
}

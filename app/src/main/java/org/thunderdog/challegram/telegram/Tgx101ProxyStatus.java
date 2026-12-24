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
package org.thunderdog.challegram.telegram;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.proxy.Tgx101LocalNetwork;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

/**
 * TGx101 (4PDA 2026-12-23 «не могу в этом приложении проверить на работу прокси из известного канала»): the line
 * «Status: Check» in the window of a proxy link, as in the official app. Nothing is sent before the tap, the first
 * one ever warns about the IP address; the answer («Available (ping: 203 ms)» / «Unavailable») takes the place of «Check», a tap asks again.
 */
final class Tgx101ProxyStatus extends ClickableSpan {
  private static final int STATE_NONE = 0, STATE_CHECKING = 1, STATE_AVAILABLE = 2, STATE_UNAVAILABLE = 3, STATE_ASKED = 4;

  private final Tdlib tdlib;
  private final TdApi.Proxy proxy;
  private int state = STATE_NONE;

  private Tgx101ProxyStatus (Tdlib tdlib, TdApi.Proxy proxy) {
    this.tdlib = tdlib;
    this.proxy = proxy;
  }

  /** A web proxy works through a page of its own: it is checked in the list of proxies */
  static boolean isSupported (@NonNull TdApi.Proxy proxy) {
    return proxy.type.getConstructor() != TdApi.ProxyTypeWeb.CONSTRUCTOR;
  }

  static void append (Tdlib tdlib, @NonNull TdApi.Proxy proxy, SpannableStringBuilder out) {
    out.append("\n");
    String label = Lang.getString(R.string.Tgx101ProxyStatus) + ":";
    int start = out.length();
    out.append(label);
    out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    out.append(" ");
    start = out.length();
    out.append(Lang.getString(R.string.Tgx101ProxyCheck));
    out.setSpan(new Tgx101ProxyStatus(tdlib, proxy), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  }

  @Override
  public void updateDrawState (@NonNull TextPaint paint) {
    switch (state) {
      case STATE_AVAILABLE:
        paint.setColor(Theme.getColor(ColorId.textSecure));
        break;
      case STATE_UNAVAILABLE:
        paint.setColor(Theme.getColor(ColorId.textNegative));
        break;
      case STATE_NONE:
      case STATE_ASKED:
        paint.setColor(paint.linkColor);
        break;
    }
  }

  @Override
  public void onClick (@NonNull View widget) {
    if (state == STATE_CHECKING || !(widget instanceof TextView)) return;
    TextView view = (TextView) widget;
    if (state == STATE_NONE && !Settings.instance().tgx101ProxyCheckAgreed()) {
      setState(view, STATE_ASKED, Lang.getString(R.string.Tgx101ProxyCheckWarning)); // in the line itself: a second window lay over this one
      return;
    }
    if (state == STATE_ASKED) {
      Settings.instance().setTgx101ProxyCheckAgreed();
    }
    check(view);
  }

  private void check (TextView view) {
    if (state == STATE_CHECKING) return;
    if (Tgx101LocalNetwork.isBlocked(view.getContext(), proxy)) {
      setState(view, STATE_UNAVAILABLE, Lang.getString(R.string.ProxyNoLocalNetworkAccess));
      return;
    }
    setState(view, STATE_CHECKING, Lang.getString(R.string.ProxyChecking));
    tdlib.client().send(new TdApi.PingProxy(proxy), result -> UI.post(() -> {
      if (result.getConstructor() == TdApi.Seconds.CONSTRUCTOR) {
        long ms = Math.max(1, Math.round(((TdApi.Seconds) result).seconds * 1000.0));
        setState(view, STATE_AVAILABLE, Lang.getString(R.string.ProxyAvailable, Lang.getString(R.string.format_ping, Strings.buildCounter(ms))));
      } else {
        setState(view, STATE_UNAVAILABLE, Lang.getString(R.string.Tgx101ProxyUnavailable));
      }
    }));
  }

  private void setState (TextView view, int state, String text) {
    this.state = state;
    SpannableStringBuilder b = new SpannableStringBuilder(view.getText());
    int start = b.getSpanStart(this), end = b.getSpanEnd(this);
    if (start < 0 || end < start) return;
    b.removeSpan(this);
    b.replace(start, end, text);
    b.setSpan(this, start, start + text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    view.setText(b);
  }
}

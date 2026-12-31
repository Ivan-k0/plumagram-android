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
package org.thunderdog.challegram.data;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * TGx101 «Чистые ссылки» (user 2026-12-31, from the add-ons of Plus): the marks sites add to a link to see who passed it on
 * are left out when the link is copied. Only names known to be such marks go — everything else in the link stays as it was,
 * byte for byte: a parameter taken by mistake opens another page.
 */
public final class Tgx101CleanLink {
  private Tgx101CleanLink () { }

  private static boolean isOn () {
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101Try(org.thunderdog.challegram.unsorted.Settings.TGX101_TRY_LINKS);
  }

  private static final Set<String> MARKS = new HashSet<>(Arrays.asList(
    "fbclid", "gclid", "gclsrc", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "ysclid", "twclid", "ttclid", "igshid", "igsh",
    "mc_cid", "mc_eid", "_openstat", "srsltid", "mkt_tok", "vero_id", "oly_anon_id", "oly_enc_id", "_hsenc", "_hsmi", "rb_clickid", "s_cid"
  ));

  private static final Set<String> SHORT = new HashSet<>(Arrays.asList(
    "bit.ly", "bitly.com", "tinyurl.com", "goo.gl", "t.co", "ow.ly", "is.gd", "v.gd", "buff.ly", "cutt.ly", "rb.gy", "rebrand.ly", "shorturl.at",
    "t.ly", "s.id", "lnkd.in", "clck.ru", "vk.cc", "u.to", "goo.su", "qps.ru", "tiny.cc", "soo.gd", "amzn.to", "fb.me", "ali.click", "surl.li", "2cm.es", "dub.sh"
  ));

  /** a link that only leads to another one */
  public static boolean isShort (String url) {
    if (url == null || !isOn()) return false;
    String lower = url.toLowerCase(Locale.ROOT);
    if (!lower.contains("://")) lower = "https://" + lower;
    if (!lower.startsWith("http")) return false;
    String host = host(lower);
    return SHORT.contains(host.startsWith("www.") ? host.substring(4) : host);
  }

  /**
   * Where a short link leads: the service is asked for the address only (no page is loaded), and only while the next address
   * is a short link too. Null — it didn't say. Not on the UI thread
   */
  public static @Nullable String follow (String url) {
    String at = url.contains("://") ? url : "https://" + url;
    for (int i = 0; i < 5 && isShort(at); i++) {
      java.net.HttpURLConnection connection = null;
      try {
        if (at.toLowerCase(Locale.ROOT).startsWith("http://")) at = "https://" + at.substring(7); // plain http is closed in the app
        java.net.URL from = new java.net.URL(at);
        connection = (java.net.HttpURLConnection) from.openConnection();
        org.thunderdog.challegram.service.Tgx101Tls.apply(connection);
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setRequestMethod("HEAD");
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
        int code = connection.getResponseCode();
        String next = code >= 300 && code < 400 ? connection.getHeaderField("Location") : null;
        if (next == null || next.isEmpty()) return null;
        next = new java.net.URL(from, next).toString();
        if (next.equals(at)) return null;
        at = next;
      } catch (Throwable t) {
        return null;
      } finally {
        if (connection != null) connection.disconnect();
      }
    }
    return isShort(at) ? null : at;
  }

  public static String clean (String url) {
    if (url == null || !isOn()) return url;
    String lower = url.toLowerCase(Locale.ROOT);
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return url;
    int fragmentAt = url.indexOf('#');
    String fragment = fragmentAt >= 0 ? url.substring(fragmentAt) : "";
    String main = fragmentAt >= 0 ? url.substring(0, fragmentAt) : url;
    int queryAt = main.indexOf('?');
    if (queryAt < 0) return url;
    String host = host(lower);
    StringBuilder b = new StringBuilder();
    boolean removed = false;
    for (String part : main.substring(queryAt + 1).split("&", -1)) {
      int eq = part.indexOf('=');
      String name = (eq >= 0 ? part.substring(0, eq) : part).toLowerCase(Locale.ROOT);
      if (isMark(host, name)) {
        removed = true;
      } else {
        if (b.length() > 0) b.append('&');
        b.append(part);
      }
    }
    if (!removed) return url;
    return main.substring(0, queryAt) + (b.length() > 0 ? "?" + b : "") + fragment;
  }

  private static boolean isMark (String host, String name) {
    if (name.startsWith("utm_") || MARKS.contains(name)) return true;
    // short names mean other things on other sites
    if (name.equals("si")) return is(host, "youtube.com") || is(host, "youtu.be") || is(host, "spotify.com");
    if (name.equals("feature")) return is(host, "youtube.com") || is(host, "youtu.be");
    if (name.equals("s") || name.equals("t")) return host.equals("x.com") || is(host, "twitter.com");
    return false;
  }

  private static boolean is (String host, String site) {
    return host.equals(site) || host.endsWith("." + site);
  }

  private static String host (String lower) {
    int start = lower.indexOf("://") + 3, end = start;
    while (end < lower.length() && "/?#".indexOf(lower.charAt(end)) < 0) end++;
    String host = lower.substring(start, end);
    host = host.substring(host.lastIndexOf('@') + 1);
    int port = host.indexOf(':');
    return port >= 0 ? host.substring(0, port) : host;
  }
}

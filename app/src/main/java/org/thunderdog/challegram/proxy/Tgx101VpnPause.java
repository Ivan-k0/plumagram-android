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
package org.thunderdog.challegram.proxy;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.AppContext;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.HashSet;
import java.util.Set;

/**
 * TGx101 «Пауза прокси при VPN» (user 2026-12-31, from the add-ons of Plus): while a VPN is on the proxy is off, and it
 * comes back by itself when the VPN goes. Off by default. Only a proxy this pause has turned off is turned on again: one
 * chosen or switched off by hand in the meantime stays as the person left it.
 */
public final class Tgx101VpnPause {
  private Tgx101VpnPause () { }

  /** Android 4 has no way to tell a VPN from any other network */
  public static boolean isSupported () {
    return Build.VERSION.SDK_INT >= 21;
  }

  private static boolean started, vpnOn, ownChange;
  private static Settings.ProxyChangeListener byHand; // the settings hold their listeners weakly

  /** On the UI thread */
  public static void start () {
    if (!isSupported() || started) return;
    started = true;
    byHand = new Settings.ProxyChangeListener() {
      @Override
      public void onProxyConfigurationChanged (int proxyId, @Nullable TdApi.Proxy proxy, @Nullable String description, boolean isCurrent, boolean isNewAdd) {
        // chosen by hand, «No proxy» as well: nothing to bring back any more
        if (isCurrent && !ownChange) Settings.instance().setTgx101VpnPaused(false);
      }

      @Override
      public void onProxyAvailabilityChanged (boolean isAvailable) { }

      @Override
      public void onProxyAdded (Settings.Proxy proxy, boolean isCurrent) { }
    };
    Settings.instance().addProxyListener(byHand);
    try {
      Watch.register();
    } catch (Throwable t) {
      Tgx101Diag.mark("vpn pause: no network watch — " + t.getClass().getSimpleName());
    }
    // a pause left from the last launch, the VPN gone while the app was closed: the watch says nothing about what isn't there
    UI.post(Tgx101VpnPause::apply, 1500);
  }

  public static boolean isPaused () {
    return Settings.instance().tgx101VpnPaused();
  }

  public static void setEnabled (boolean enabled) {
    Settings.instance().setTgx101VpnPause(enabled);
    apply();
  }

  private static void apply () {
    Settings settings = Settings.instance();
    boolean pause = settings.tgx101VpnPause() && vpnOn;
    if (pause) {
      if (settings.getEffectiveProxyId() == Settings.PROXY_ID_NONE || settings.tgx101VpnPaused()) return;
      Tgx101Diag.mark("vpn pause: VPN is on, proxy off");
      change(false);
    } else if (settings.tgx101VpnPaused()) {
      Tgx101Diag.mark("vpn pause: over, proxy back");
      change(true);
    }
  }

  private static void change (boolean proxyOn) {
    ownChange = true;
    try {
      Settings.instance().setTgx101VpnPaused(!proxyOn);
      Settings.instance().setProxySetting(Settings.PROXY_FLAG_ENABLED, proxyOn);
    } finally {
      ownChange = false;
    }
  }

  /** Apart, so Android 4 never loads these classes */
  @RequiresApi(21)
  private static final class Watch extends ConnectivityManager.NetworkCallback {
    private final Set<Network> networks = new HashSet<>();

    static void register () {
      ConnectivityManager manager = (ConnectivityManager) AppContext.get().getSystemService(Context.CONNECTIVITY_SERVICE);
      if (manager == null) return;
      manager.registerNetworkCallback(new NetworkRequest.Builder()
        .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
        .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        .build(), new Watch());
    }

    @Override
    public void onAvailable (@NonNull Network network) {
      UI.post(() -> {
        networks.add(network);
        changed();
      });
    }

    @Override
    public void onLost (@NonNull Network network) {
      UI.post(() -> {
        networks.remove(network);
        changed();
      });
    }

    private void changed () {
      vpnOn = !networks.isEmpty();
      apply();
    }
  }
}

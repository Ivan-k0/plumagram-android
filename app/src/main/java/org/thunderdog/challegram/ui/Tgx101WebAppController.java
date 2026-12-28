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
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibDelegate;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import me.vkryl.android.widget.FrameLayoutFix;

/**
 * TGx101: Telegram Mini Apps inside the app — a WebView with the Telegram.WebApp bridge (TelegramWebviewProxy.postEvent
 * from the page, Telegram.WebView.receiveEvent back): theme, main / back / settings buttons, links, popups, data for
 * the bot, custom bot methods. Payments and phone / write access requests are declined.
 */
public class Tgx101WebAppController extends ViewController<Tgx101WebAppController.Args> implements Menu, MoreDelegate, Tgx101Foldable {
  // TGx101 (user 2026-10-04): a mini app closes only by its ✕ — a swipe right closed it by accident
  @Override
  protected boolean swipeNavigationEnabled () {
    return false;
  }

  public static class Args {
    public final String title;
    public final String url;
    public final long botUserId;
    public final long launchId; // 0 when opened without OpenWebApp
    public final @Nullable String sendDataButtonText; // a keyboard button's mini app may send data to the bot

    public Args (String title, String url, long botUserId, long launchId, @Nullable String sendDataButtonText) {
      this.title = title;
      this.url = url;
      this.botUserId = botUserId;
      this.launchId = launchId;
      this.sendDataButtonText = sendDataButtonText;
    }
  }

  // Opening

  public static TdApi.WebAppOpenParameters openParameters () {
    return new TdApi.WebAppOpenParameters(themeParameters(), "android", new TdApi.WebAppOpenModeFullSize());
  }

  private static TdApi.ThemeParameters themeParameters () {
    int filling = Theme.getColor(ColorId.filling), background = Theme.getColor(ColorId.background);
    return new TdApi.ThemeParameters(filling, background, Theme.getColor(ColorId.headerBackground), filling, filling,
      Theme.getColor(ColorId.separator), Theme.getColor(ColorId.text), Theme.getColor(ColorId.textLink), Theme.getColor(ColorId.textLink),
      Theme.getColor(ColorId.textLight), Theme.getColor(ColorId.textNegative), Theme.getColor(ColorId.textLight), Theme.getColor(ColorId.textLink),
      Theme.getColor(ColorId.fillingPositive), Theme.getColor(ColorId.fillingPositiveContent));
  }

  /** A mini app button under a message (or a bot's menu / attachment menu url) */
  public static void openInChat (TdlibDelegate context, long chatId, long botUserId, String url) {
    Tdlib tdlib = context.tdlib();
    if (tgx101Unfold(context, botUserId)) return; // folded into the bird: it comes back where it was
    tdlib.send(new TdApi.OpenWebApp(chatId, botUserId, url, null, null, openParameters()), (info, error) -> UI.post(() -> {
      if (info == null) {
        UI.showError(error);
        return;
      }
      show(context, botUserId, info.url.url, info.launchId, null);
    }));
  }

  /** A keyboard button: the mini app may send data back to the bot */
  public static void openKeyboardButton (TdlibDelegate context, long botUserId, String url, String buttonText) {
    context.tdlib().send(new TdApi.GetWebAppUrl(botUserId, url, openParameters()), (result, error) -> UI.post(() -> {
      if (result == null) {
        UI.showError(error);
        return;
      }
      show(context, botUserId, result.url, 0, buttonText);
    }));
  }

  /** (user 2026-11-05, Fragment → «Connect Telegram wallet»: «ссылка в неизвестном формате») an attachment menu bot's link
   *  (tg://resolve?domain=wallet&attach=wallet&startattach=…): its mini app opens with the link's url, asked once per bot */
  public static void openAttachment (TdlibDelegate context, long currentChatId, String botUsername, String url) {
    Tdlib tdlib = context.tdlib();
    tdlib.send(new TdApi.SearchPublicChat(botUsername), (chat, error) -> {
      long botUserId = chat != null ? TD.getUserId(chat) : 0;
      if (botUserId == 0) {
        UI.post(() -> UI.showError(error));
        return;
      }
      if (!Settings.instance().tgx101WebAppOpenAllowed(botUserId)) {
        UI.post(() -> {
          ViewController<?> c = context.context().navigation().getCurrentStackItem();
          if (c == null) return;
          String bot = TD.getUserName(botUserId, tdlib.cache().user(botUserId));
          c.showOptions(Lang.getString(R.string.Tgx101WebAppOpenAsk, bot), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Tgx101WebAppOpen), Lang.getString(R.string.Cancel)}, null, new int[] {R.drawable.baseline_open_in_browser_24, R.drawable.baseline_cancel_24}, (v, id) -> {
            if (id == R.id.btn_done) {
              Settings.instance().setTgx101WebAppOpenAllowed(botUserId);
              openAttachment(context, currentChatId, botUsername, url);
            }
            return true;
          });
        });
        return;
      }
      org.thunderdog.challegram.Tgx101Diag.mark("link: attachment bot mini app opens");
      UI.post(() -> openInChat(context, currentChatId != 0 ? currentChatId : chat.id, botUserId, url));
    });
  }

  /** t.me/bot/app and t.me/bot?startapp links */
  public static void openLink (TdlibDelegate context, long chatId, String botUsername, @Nullable String webAppShortName, @Nullable String startParameter) {
    Tdlib tdlib = context.tdlib();
    tdlib.send(new TdApi.SearchPublicChat(botUsername), (chat, error) -> {
      long botUserId = chat != null ? TD.getUserId(chat) : 0;
      if (botUserId == 0) {
        UI.post(() -> UI.showError(error));
        return;
      }
      long targetChatId = chatId != 0 ? chatId : chat.id;
      // Security review 2026-10-15: a link alone (from any chat or app) must not launch a bot's page — ask once per bot
      if (!Settings.instance().tgx101WebAppOpenAllowed(botUserId)) {
        UI.post(() -> {
          ViewController<?> c = context.context().navigation().getCurrentStackItem();
          if (c == null) return;
          String bot = TD.getUserName(botUserId, tdlib.cache().user(botUserId));
          c.showOptions(Lang.getString(R.string.Tgx101WebAppOpenAsk, bot), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Tgx101WebAppOpen), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_open_in_browser_24, R.drawable.baseline_cancel_24}, (v, id) -> {
            if (id == R.id.btn_done) {
              Settings.instance().setTgx101WebAppOpenAllowed(botUserId);
              openLink(context, chatId, botUsername, webAppShortName, startParameter);
            }
            return true;
          });
        });
        return;
      }
      if (webAppShortName != null && !webAppShortName.isEmpty()) {
        tdlib.send(new TdApi.GetWebAppLinkUrl(targetChatId, botUserId, webAppShortName, startParameter, false, openParameters()), (url, urlError) -> UI.post(() -> {
          if (url == null) {
            UI.showError(urlError);
          } else {
            show(context, botUserId, url.url, 0, null);
          }
        }));
      } else {
        tdlib.send(new TdApi.GetMainWebApp(targetChatId, botUserId, startParameter, openParameters()), (app, appError) -> UI.post(() -> {
          if (app == null) {
            UI.showError(appError);
          } else {
            show(context, botUserId, app.url.url, 0, null);
          }
        }));
      }
    });
  }

  /** a folded mini app of this bot comes back as it was, instead of a new one */
  public static boolean tgx101Unfold (TdlibDelegate context, long botUserId) {
    Tgx101Foldable c = Tgx101MiniApps.find(context.tdlib(), botUserId);
    if (c == null) return false;
    c.tgx101UnfoldIt();
    return true;
  }

  @Override
  public void tgx101UnfoldIt () {
    Tgx101Diag.mark("mini app: unfolded (bot " + tgx101BotUserId() + ")");
    tgx101Folding = false;
    Tgx101MiniApps.remove(this);
    context().navigation().navigateTo(this);
  }

  @Nullable
  @Override
  public String tgx101Address () {
    return null;
  }

  @Nullable
  @Override
  public android.graphics.Bitmap tgx101Icon () {
    return null;
  }

  private static void show (TdlibDelegate context, long botUserId, String url, long launchId, @Nullable String sendDataButtonText) {
    Tgx101Diag.mark("mini app: opened (bot " + botUserId + ")");
    Tgx101WebAppController c = new Tgx101WebAppController(context.context(), context.tdlib());
    c.setArguments(new Args(context.tdlib().cache().userName(botUserId), url, botUserId, launchId, sendDataButtonText));
    context.context().navigation().navigateTo(c);
  }

  // Controller

  public Tgx101WebAppController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private WebView webView;
  private DoubleHeaderView headerCell;
  private TextView mainButton;
  private boolean backButtonVisible, settingsButtonVisible, closed;

  @Override
  public int getId () {
    return R.id.controller_tgx101WebApp;
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_CLOSE;
  }

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_game;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_game) {
      // (user 2026-12-09, mockup «Птичка» А): ⌄ folds the mini app into the bird — it keeps running
      // without the bird a folded one would have nowhere to come back from — no ⌄ then (user 2026-12-09)
      if (Tgx101Bird.canFold()) header.addButton(menu, R.id.btn_tgx101MiniAppFold, R.drawable.baseline_keyboard_arrow_down_24, 49f, this, getHeaderIconColorId());
      header.addMoreButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.btn_tgx101MiniAppFold) {
      tgx101Fold();
      return;
    }
    if (id == R.id.menu_btn_more) {
      // (user 2026-12-09 «в самом боте вверху, где 3 точки: закрепить, обновить страницу, условия использования,
      // пожаловаться и показать бота»)
      java.util.ArrayList<Integer> ids = new java.util.ArrayList<>();
      java.util.ArrayList<String> titles = new java.util.ArrayList<>();
      ids.add(R.id.btn_tgx101MiniAppPin); titles.add(Lang.getString(tgx101Pinned ? R.string.Tgx101MiniAppUnpin : R.string.Tgx101MiniAppPin));
      ids.add(R.id.btn_reload); titles.add(Lang.getString(R.string.Tgx101WebAppReload));
      if (settingsButtonVisible) { ids.add(R.id.btn_settings); titles.add(Lang.getString(R.string.Settings)); }
      ids.add(R.id.btn_tgx101MiniAppTerms); titles.add(Lang.getString(R.string.Tgx101MiniAppTerms));
      ids.add(R.id.btn_reportChat); titles.add(Lang.getString(R.string.Report));
      ids.add(R.id.btn_tgx101MiniAppBot); titles.add(Lang.getString(R.string.OpenBot));
      ids.add(R.id.btn_openLink); titles.add(Lang.getString(R.string.OpenInExternalApp));
      int[] a = new int[ids.size()];
      for (int i = 0; i < a.length; i++) a[i] = ids.get(i);
      showMore(a, titles.toArray(new String[0]), 0);
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_tgx101MiniAppPin) {
      tgx101Pinned = !tgx101Pinned;
      UI.showToast(tgx101Pinned ? R.string.Tgx101MiniAppPinnedHint : R.string.Tgx101MiniAppUnpinnedHint, android.widget.Toast.LENGTH_SHORT);
      return;
    }
    if (id == R.id.btn_tgx101MiniAppTerms) {
      tdlib.ui().openUrl(this, "https://telegram.org/tos/mini-apps", null);
      return;
    }
    if (id == R.id.btn_reportChat) {
      org.thunderdog.challegram.telegram.TdlibUi.reportChat(this, tgx.td.ChatId.fromUserId(getArgumentsStrict().botUserId), null, null, null, false);
      return;
    }
    if (id == R.id.btn_tgx101MiniAppBot) {
      tdlib.ui().openPrivateChat(this, getArgumentsStrict().botUserId, null);
      return;
    }
    if (id == R.id.btn_settings) {
      sendEvent("settings_button_pressed", null);
    } else if (id == R.id.btn_reload) {
      webView.reload();
    } else if (id == R.id.btn_openLink) {
      Intents.openUri(getArgumentsStrict().url);
    }
  }

  @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
  @Override
  protected View onCreateView (Context context) {
    headerCell = new DoubleHeaderView(context());
    headerCell.setThemedTextColor(this);
    headerCell.initWithMargin(Screen.dp(49f), true);
    headerCell.setTitle(getArgumentsStrict().title);
    headerCell.setSubtitle(Lang.getString(R.string.Tgx101WebAppSubtitle));

    FrameLayoutFix contentView = new FrameLayoutFix(context);
    contentView.setBackgroundColor(Theme.getColor(ColorId.filling));
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    webView = new WebView(context);
    WebSettings settings = webView.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    if (Build.VERSION.SDK_INT >= 17) settings.setMediaPlaybackRequiresUserGesture(false);
    settings.setGeolocationEnabled(true); // TGx101: mini apps asking for the location (user's report from a Poco, 2026-10-04)
    // security audit 2026-10-06 #4: a mini app has no business reading the phone's files (on by default up to Android 10)
    settings.setAllowFileAccess(false);
    settings.setAllowContentAccess(false);
    tgx101Origin = tgx101OriginOf(getArgumentsStrict().url);
    // #3: links open only right after the user touched the page
    webView.setOnTouchListener((v, e) -> {
      tgx101LastTouch = android.os.SystemClock.uptimeMillis();
      return false;
    });
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
    }
    // Security review 2026-10-15: a JavaScript interface is visible to every frame (an iframe of another site could
    // drive the bridge). Where the WebView can, the bridge is an origin-scoped message listener that answers only the
    // mini app's own site in the main frame; the old interface stays for old WebViews (checked by the main frame URL)
    if (tgx101Origin != null && Build.VERSION.SDK_INT >= 21
      && androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER)
      && androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)) {
      java.util.Set<String> origins = java.util.Collections.singleton(tgx101Origin);
      androidx.webkit.WebViewCompat.addWebMessageListener(webView, "tgx101Bridge", origins, (view, message, sourceOrigin, isMainFrame, replyProxy) -> {
        if (closed || !isMainFrame) {
          Tgx101Diag.mark("mini app: event from a frame ignored");
          return;
        }
        try {
          JSONArray a = new JSONArray(message.getData());
          onEvent(a.getString(0), a.isNull(1) ? null : a.getString(1));
        } catch (Throwable t) {
          Tgx101Diag.mark("mini app: bad bridge message");
        }
      });
      androidx.webkit.WebViewCompat.addDocumentStartJavaScript(webView,
        "window.TelegramWebviewProxy={postEvent:function(t,d){tgx101Bridge.postMessage(JSON.stringify([String(t),d==null?null:String(d)]));}};",
        origins);
    } else {
      webView.addJavascriptInterface(new Bridge(), "TelegramWebviewProxy");
    }
    webView.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading (WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        if (url.startsWith("tg:") || url.startsWith("https://t.me/") || url.startsWith("http://t.me/")) {
          openTelegramLink(url);
          return true;
        }
        return false;
      }
    });
    webView.setWebChromeClient(new WebChromeClient() {
      @Override
      public void onProgressChanged (WebView view, int newProgress) {
        headerCell.animateProgress(newProgress / 100f);
      }

      @Override
      public void onGeolocationPermissionsShowPrompt (String origin, android.webkit.GeolocationPermissions.Callback callback) {
        // the page's navigator.geolocation: ask the system permission once, then let the page have the location
        Tgx101Diag.mark("mini app: page asks for the location");
        // security audit #1: the bot's page gets the location only after the user allowed this bot (asked once per bot)
        tgx101WithLocationConsent(allowed -> {
          if (!allowed) {
            callback.invoke(origin, false, false);
            return;
          }
          tgx101AskSystemLocation(origin, callback);
        });
      }

      private void tgx101AskSystemLocation (String origin, android.webkit.GeolocationPermissions.Callback callback) {
        if (tgx101HasLocationPermission()) {
          callback.invoke(origin, true, false);
          return;
        }
        context().requestLocationPermission(false, false, () -> callback.invoke(origin, false, false), (code, permissions, grantResults, grantCount) -> {
          boolean granted = grantCount > 0;
          Tgx101Diag.mark("mini app: location permission " + (granted ? "granted" : "denied"));
          callback.invoke(origin, granted, false);
        });
      }
    });
    webView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(webView);

    mainButton = new TextView(context);
    mainButton.setGravity(Gravity.CENTER);
    mainButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    mainButton.setTypeface(Fonts.getRobotoMedium());
    mainButton.setVisibility(View.GONE);
    mainButton.setOnClickListener(v -> sendEvent("main_button_pressed", null));
    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f), Gravity.BOTTOM);
    params.leftMargin = params.rightMargin = params.bottomMargin = Screen.dp(12f);
    contentView.addView(mainButton, params);

    webView.loadUrl(getArgumentsStrict().url);
    return contentView;
  }

  @Override
  public View getViewForApplyingOffsets () {
    return webView;
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (backButtonVisible) {
      if (commit) sendEvent("back_button_pressed", null);
      return true;
    }
    // TGx101 (user 2026-12-09 «возвращаешься жестом назад… должно тоже сохраняться в птичку»): the system back folds it
    // into the bird, the header's ✕ closes it
    if (!fromTop && Tgx101Bird.canFold()) {
      if (commit) tgx101Fold();
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  // TGx101: folded — popped off the navigation without being destroyed; its WebView lives on
  boolean tgx101Folding;
  // pinned: «close all» and the limit of eight leave it in the bird
  boolean tgx101Pinned;

  @Override
  public boolean tgx101IsPinned () {
    return tgx101Pinned;
  }

  @Override
  public long tgx101BotUserId () {
    return getArguments() != null ? getArguments().botUserId : 0;
  }

  @Override
  public String tgx101Title () {
    return getArguments() != null ? getArguments().title : "";
  }

  public void tgx101Fold () {
    if (closed || tgx101Folding) return;
    tgx101Folding = true;
    Tgx101MiniApps.add(this);
    if (webView != null) webView.onPause(); // timers and sounds rest while folded
    navigateBack();
  }

  /** closed from the bird (or pushed out by a newer one) while folded */
  @Override
  public void tgx101CloseFolded () {
    tgx101Folding = false;
    destroy();
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (webView != null) webView.onResume();
  }

  @Override
  public void destroy () {
    if (tgx101Folding) return; // folded into the bird: kept as it is
    Tgx101MiniApps.remove(this);
    super.destroy();
    closed = true;
    if (getArguments() != null && getArguments().launchId != 0) {
      tdlib.send(new TdApi.CloseWebApp(getArguments().launchId), tdlib.typedOkHandler());
    }
    if (webView != null) webView.destroy();
  }

  // Bridge

  private final class Bridge {
    @JavascriptInterface
    public void postEvent (String eventType, String eventData) {
      UI.post(() -> {
        if (closed || webView == null) return;
        // security audit #2: the bridge answers only the mini app's own site, not a page it navigated to
        String current = tgx101OriginOf(webView.getUrl());
        if (tgx101Origin == null || current == null || !tgx101Origin.equals(current)) { // no URL yet / about:blank / data: — not the mini app
          Tgx101Diag.mark("mini app: event " + eventType + " from another site ignored");
          return;
        }
        onEvent(eventType, eventData);
      });
    }
  }

  private void sendEvent (String type, @Nullable JSONObject data) {
    if (webView == null || closed) return;
    String js = "window.Telegram && window.Telegram.WebView && window.Telegram.WebView.receiveEvent(" + JSONObject.quote(type) + ", " + (data != null ? data.toString() : "null") + ");";
    if (Build.VERSION.SDK_INT >= 19) webView.evaluateJavascript(js, null); else webView.loadUrl("javascript:" + js);
  }

  private static String hex (int color) {
    return String.format("#%06x", color & 0xffffff);
  }

  private JSONObject themeJson () throws Exception {
    JSONObject theme = new JSONObject();
    theme.put("bg_color", hex(Theme.getColor(ColorId.filling)));
    theme.put("secondary_bg_color", hex(Theme.getColor(ColorId.background)));
    theme.put("text_color", hex(Theme.getColor(ColorId.text)));
    theme.put("hint_color", hex(Theme.getColor(ColorId.textLight)));
    theme.put("link_color", hex(Theme.getColor(ColorId.textLink)));
    theme.put("button_color", hex(Theme.getColor(ColorId.fillingPositive)));
    theme.put("button_text_color", hex(Theme.getColor(ColorId.fillingPositiveContent)));
    theme.put("header_bg_color", hex(Theme.getColor(ColorId.headerBackground)));
    theme.put("accent_text_color", hex(Theme.getColor(ColorId.textLink)));
    theme.put("section_bg_color", hex(Theme.getColor(ColorId.filling)));
    theme.put("section_header_text_color", hex(Theme.getColor(ColorId.textLink)));
    theme.put("subtitle_text_color", hex(Theme.getColor(ColorId.textLight)));
    theme.put("destructive_text_color", hex(Theme.getColor(ColorId.textNegative)));
    theme.put("bottom_bar_bg_color", hex(Theme.getColor(ColorId.filling)));
    theme.put("section_separator_color", hex(Theme.getColor(ColorId.separator)));
    return theme;
  }

  private void onEvent (String type, @Nullable String raw) {
    JSONObject data;
    try {
      data = raw != null && !raw.isEmpty() ? new JSONObject(raw) : new JSONObject();
    } catch (Throwable t) {
      data = new JSONObject();
    }
    try {
      switch (type) {
        case "web_app_close":
          navigateBack();
          break;
        case "web_app_request_theme":
          sendEvent("theme_changed", new JSONObject().put("theme_params", themeJson()));
          break;
        case "web_app_request_viewport": {
          int height = webView != null ? (int) (webView.getHeight() / Screen.density()) : 0;
          sendEvent("viewport_changed", new JSONObject().put("height", height).put("is_expanded", true).put("is_state_stable", true));
          break;
        }
        case "web_app_setup_main_button":
          setupMainButton(data);
          break;
        case "web_app_setup_back_button":
          backButtonVisible = data.optBoolean("is_visible");
          break;
        case "web_app_setup_settings_button":
          settingsButtonVisible = data.optBoolean("is_visible");
          break;
        case "web_app_open_link": {
          // security audit #3: only web links, and only right after a touch (no silent openings of any app)
          String link = data.optString("url");
          String scheme = android.net.Uri.parse(link).getScheme();
          boolean web = "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
          if (web && android.os.SystemClock.uptimeMillis() - tgx101LastTouch < 5000) {
            Intents.openUri(link);
          } else {
            Tgx101Diag.mark("mini app: open_link refused (" + (web ? "no touch" : "scheme " + scheme) + ")");
          }
          break;
        }
        case "web_app_open_tg_link": {
          // «https://t.me» + «@evil.com/…» would be a link to another host: only a path on t.me itself
          String path = data.optString("path_full");
          android.net.Uri link = android.net.Uri.parse("https://t.me" + path);
          if (path.startsWith("/") && !path.startsWith("//") && "t.me".equals(link.getHost())) {
            openTelegramLink(link.toString());
          } else {
            Tgx101Diag.mark("mini app: open_tg_link refused");
          }
          break;
        }
        case "web_app_open_popup":
          showPopup(data);
          break;
        case "web_app_data_send": {
          Args args = getArgumentsStrict();
          if (args.sendDataButtonText != null) {
            tdlib.send(new TdApi.SendWebAppData(args.botUserId, args.sendDataButtonText, data.optString("data")), tdlib.typedOkHandler());
            navigateBack();
          }
          break;
        }
        case "web_app_invoke_custom_method": {
          String requestId = data.optString("req_id");
          tdlib.send(new TdApi.SendWebAppCustomRequest(getArgumentsStrict().botUserId, data.optString("method"), data.optJSONObject("params") != null ? data.optJSONObject("params").toString() : "{}"), (result, error) -> UI.post(() -> {
            try {
              JSONObject answer = new JSONObject().put("req_id", requestId);
              if (result != null) {
                answer.put("result", new org.json.JSONTokener(result.result).nextValue());
              } else {
                answer.put("error", TD.toErrorString(error));
              }
              sendEvent("custom_method_invoked", answer);
            } catch (Throwable ignored) { }
          }));
          break;
        }
        case "web_app_request_phone":
          sendEvent("phone_requested", new JSONObject().put("status", "cancelled"));
          break;
        case "web_app_request_write_access":
          sendEvent("write_access_requested", new JSONObject().put("status", "cancelled"));
          break;
        case "web_app_open_invoice":
          UI.showToast(R.string.Tgx101WebAppNoPayments, Toast.LENGTH_SHORT);
          sendEvent("invoice_closed", new JSONObject().put("slug", data.optString("slug")).put("status", "failed"));
          break;
        case "web_app_read_text_from_clipboard":
          sendEvent("clipboard_text_received", new JSONObject().put("req_id", data.optString("req_id")));
          break;
        case "web_app_check_location": {
          // Telegram.WebApp.LocationManager: is the location available and allowed
          JSONObject result = new JSONObject();
          result.put("available", true);
          boolean consent = Settings.instance().tgx101WebAppLocationAllowed(getArgumentsStrict().botUserId);
          result.put("access_requested", consent);
          result.put("access_granted", consent && tgx101HasLocationPermission());
          sendEvent("location_checked", result);
          break;
        }
        case "web_app_request_location": {
          tgx101WithLocationConsent(allowed -> {
            if (allowed) tgx101RequestLocationAfterConsent(); else sendEvent("location_requested", new JSONObject());
          });
          break;
        }
        case "web_app_open_location_settings": {
          android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context().getPackageName(), null));
          context().startActivity(intent);
          break;
        }
        case "web_app_trigger_haptic_feedback":
          if (webView != null) org.thunderdog.challegram.tool.Tgx101Haptics.feedback(webView, android.view.HapticFeedbackConstants.KEYBOARD_TAP);
          break;
        default:
          break; // web_app_ready, web_app_expand, colours, swipes: nothing to do
      }
    } catch (Throwable t) {
      Tgx101Diag.mark("mini app: event " + type + " failed " + t.getClass().getSimpleName());
    }
  }

  private @Nullable String tgx101Origin;
  private long tgx101LastTouch;

  private static @Nullable String tgx101OriginOf (@Nullable String url) {
    if (url == null) return null;
    android.net.Uri uri = android.net.Uri.parse(url);
    if (uri.getScheme() == null || uri.getHost() == null) return null;
    return uri.getScheme().toLowerCase(java.util.Locale.ROOT) + "://" + uri.getHost().toLowerCase(java.util.Locale.ROOT) + (uri.getPort() != -1 ? ":" + uri.getPort() : "");
  }

  /** Security audit #1: asks once per bot «Allow X to know your location?», remembers «Allow» */
  private void tgx101WithLocationConsent (me.vkryl.core.lambda.RunnableBool after) {
    long botId = getArgumentsStrict().botUserId;
    if (Settings.instance().tgx101WebAppLocationAllowed(botId)) {
      after.runWithBool(true);
      return;
    }
    String bot = TD.getUserName(botId, tdlib.cache().user(botId));
    final boolean[] answered = {false};
    showOptions(Lang.getString(R.string.Tgx101WebAppLocationAsk, bot), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Tgx101WebAppLocationAllow), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_location_on_24, R.drawable.baseline_cancel_24}, (v, id) -> {
      answered[0] = true;
      boolean allow = id == R.id.btn_done;
      if (allow) Settings.instance().setTgx101WebAppLocationAllowed(botId);
      Tgx101Diag.mark("mini app: location for the bot " + (allow ? "allowed" : "refused"));
      after.runWithBool(allow);
      return true;
    });
  }

  private void tgx101RequestLocationAfterConsent () {
    if (!tgx101HasLocationPermission()) {
      context().requestLocationPermission(false, false, () -> sendEvent("location_requested", new JSONObject()), (code, permissions, grantResults, grantCount) -> {
        if (grantCount > 0) tgx101SendLocation(); else sendEvent("location_requested", new JSONObject());
      });
    } else {
      tgx101SendLocation();
    }
  }

  private boolean tgx101HasLocationPermission () {
    return android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M
      || context().checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
      || context().checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
  }

  /** LocationManager.getLocation: one fix from the system (GPS or network), then «location_requested» with it */
  @android.annotation.SuppressLint("MissingPermission")
  private void tgx101SendLocation () {
    android.location.LocationManager lm = (android.location.LocationManager) context().getSystemService(android.content.Context.LOCATION_SERVICE);
    android.location.Location last = null;
    if (lm != null) {
      for (String provider : lm.getProviders(true)) {
        android.location.Location l = lm.getLastKnownLocation(provider);
        if (l != null && (last == null || l.getTime() > last.getTime())) last = l;
      }
    }
    if (last != null && System.currentTimeMillis() - last.getTime() < 2 * 60 * 1000L) {
      tgx101SendLocationResult(last);
      return;
    }
    if (lm == null) {
      sendEvent("location_requested", new JSONObject());
      return;
    }
    final android.location.Location fallback = last;
    String provider = lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ? android.location.LocationManager.GPS_PROVIDER : android.location.LocationManager.NETWORK_PROVIDER;
    final boolean[] done = {false};
    android.location.LocationListener listener = new android.location.LocationListener() {
      @Override public void onLocationChanged (android.location.Location location) {
        if (done[0]) return;
        done[0] = true;
        lm.removeUpdates(this);
        tgx101SendLocationResult(location);
      }
      @Override public void onStatusChanged (String p, int status, android.os.Bundle extras) { }
      @Override public void onProviderEnabled (String p) { }
      @Override public void onProviderDisabled (String p) { }
    };
    try {
      lm.requestLocationUpdates(provider, 0, 0, listener, android.os.Looper.getMainLooper());
    } catch (Throwable t) {
      Tgx101Diag.mark("mini app: location request failed " + t.getClass().getSimpleName());
    }
    UI.post(() -> {
      if (done[0]) return;
      done[0] = true;
      lm.removeUpdates(listener);
      if (fallback != null) tgx101SendLocationResult(fallback); else sendEvent("location_requested", new JSONObject());
    }, 15000);
  }

  private void tgx101SendLocationResult (android.location.Location location) {
    try {
      JSONObject result = new JSONObject();
      result.put("available", true);
      result.put("latitude", location.getLatitude());
      result.put("longitude", location.getLongitude());
      if (location.hasAltitude()) result.put("altitude", location.getAltitude());
      if (location.hasBearing()) result.put("course", location.getBearing());
      if (location.hasSpeed()) result.put("speed", location.getSpeed());
      if (location.hasAccuracy()) result.put("horizontal_accuracy", location.getAccuracy());
      Tgx101Diag.mark("mini app: location sent");
      sendEvent("location_requested", result);
    } catch (Throwable t) {
      Tgx101Diag.mark("mini app: location result failed " + t.getClass().getSimpleName());
    }
  }

  private void setupMainButton (JSONObject data) {
    boolean visible = data.optBoolean("is_visible") && !data.optString("text").isEmpty();
    mainButton.setVisibility(visible ? View.VISIBLE : View.GONE);
    if (!visible) {
      ((ViewGroup.MarginLayoutParams) webView.getLayoutParams()).bottomMargin = 0;
      webView.requestLayout();
      return;
    }
    int color = parseColor(data.optString("color"), Theme.getColor(ColorId.fillingPositive));
    int textColor = parseColor(data.optString("text_color"), Theme.getColor(ColorId.fillingPositiveContent));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(color);
    bg.setCornerRadius(Screen.dp(12f));
    mainButton.setBackground(bg);
    mainButton.setTextColor(textColor);
    mainButton.setText(data.optBoolean("is_progress_visible") ? "…" : data.optString("text"));
    mainButton.setEnabled(data.optBoolean("is_active", true));
    mainButton.setAlpha(mainButton.isEnabled() ? 1f : .6f);
    ((ViewGroup.MarginLayoutParams) webView.getLayoutParams()).bottomMargin = Screen.dp(72f);
    webView.requestLayout();
  }

  private static int parseColor (String value, int fallback) {
    try {
      return value != null && value.startsWith("#") ? android.graphics.Color.parseColor(value) : fallback;
    } catch (Throwable t) {
      return fallback;
    }
  }

  private void showPopup (JSONObject data) {
    JSONArray buttons = data.optJSONArray("buttons");
    int count = buttons != null ? Math.min(buttons.length(), 3) : 0;
    android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(context(), Theme.dialogTheme());
    String title = data.optString("title");
    if (!title.isEmpty()) b.setTitle(title);
    b.setMessage(data.optString("message"));
    final boolean[] answered = new boolean[1];
    for (int i = 0; i < count; i++) {
      JSONObject button = buttons.optJSONObject(i);
      if (button == null) continue;
      String id = button.optString("id");
      String kind = button.optString("type", "default");
      String text = "ok".equals(kind) ? Lang.getString(R.string.OK) : "close".equals(kind) ? Lang.getString(R.string.Tgx101WebAppClose) : "cancel".equals(kind) ? Lang.getString(R.string.Cancel) : button.optString("text");
      android.content.DialogInterface.OnClickListener listener = (dialog, which) -> {
        answered[0] = true;
        try {
          sendEvent("popup_closed", new JSONObject().put("button_id", id));
        } catch (Throwable ignored) { }
      };
      if (i == 0) b.setPositiveButton(text, listener); else if (i == 1) b.setNegativeButton(text, listener); else b.setNeutralButton(text, listener);
    }
    if (Build.VERSION.SDK_INT >= 17) b.setOnDismissListener(dialog -> {
      if (!answered[0]) sendEvent("popup_closed", new JSONObject());
    });
    showAlert(b);
  }

  private void openTelegramLink (String url) {
    tdlib.ui().openUrl(this, url, new org.thunderdog.challegram.telegram.TdlibUi.UrlOpenParameters());
  }
}

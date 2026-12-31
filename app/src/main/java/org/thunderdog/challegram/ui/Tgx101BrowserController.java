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
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;

import me.vkryl.android.widget.FrameLayoutFix;

/**
 * TGx101 (user 2026-12-09 «ссылки на сайтах в эталоне тоже сворачиваются», mockup «Встроенный браузер»): links open in
 * the app's own browser (the system WebView) — ✕, the page's title and address, ⌄ folds it into the bird next to the mini
 * apps, ⋮; back, forward, reload, share at the bottom. «Open in Chrome» for what a WebView can't do (passwords, Google
 * sign-in).
 */
public class Tgx101BrowserController extends ViewController<String> implements Menu, MoreDelegate, Tgx101Foldable {
  private static final String DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

  /** the built-in browser takes http(s) links that are not Telegram's */
  public static boolean open (BaseActivity context, Uri uri) {
    String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(java.util.Locale.ROOT) : "";
    if (!scheme.equals("http") && !scheme.equals("https")) return false;
    if (context.navigation() == null || context.currentTdlib() == null) return false;
    if (Tgx101OpenWith.routeLink(context, uri, () -> openHere(context, uri))) return true;
    return openHere(context, uri);
  }

  private static boolean openHere (BaseActivity context, Uri uri) {
    Tdlib tdlib = context.currentTdlib();
    if (tdlib == null || context.navigation() == null) return false;
    Tgx101BrowserController c = new Tgx101BrowserController(context, tdlib);
    c.setArguments(uri.toString());
    context.navigation().navigateTo(c);
    Tgx101Diag.mark("browser: opened " + uri.getHost());
    return true;
  }

  public Tgx101BrowserController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private WebView webView;
  private DoubleHeaderView headerCell;
  private View progress;
  private ImageView backButton, forwardButton;
  private LinearLayout findBar;
  private EditText findInput;
  private boolean closed, folding, pinned, desktop;
  @Nullable private Bitmap icon;
  private String title = "";

  @Override
  public int getId () {
    return R.id.controller_tgx101Browser;
  }

  // (user 2026-12-13 «из нашего браузера не должен работать свайп назад, только жест или стрелка/крестик»): a swipe over
  // the page belongs to the page (its own sideways scrolling, galleries, maps) — the browser closes only by the system back
  // gesture or its arrow / cross
  @Override
  protected boolean swipeNavigationEnabled () {
    return false;
  }

  @Override
  public boolean canSlideBackFrom (org.thunderdog.challegram.navigation.NavigationController navigationController, float x, float y) {
    return false;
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
      if (Tgx101Bird.canFold()) header.addButton(menu, R.id.btn_tgx101MiniAppFold, R.drawable.baseline_keyboard_arrow_down_24, 49f, this, getHeaderIconColorId());
      header.addMoreButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.btn_tgx101MiniAppFold) {
      fold();
    } else if (id == R.id.menu_btn_more) {
      // (user 2026-12-13 19:07): a page an app takes too — «Open in the app» asks again (the site's remembered choice forgotten)
      boolean app = false;
      try {
        app = !Tgx101OpenWith.linkApps(context, Uri.parse(currentUrl())).isEmpty();
      } catch (Throwable ignored) { }
      java.util.List<Integer> ids = new java.util.ArrayList<>(java.util.Arrays.asList(
        R.id.btn_tgx101MiniAppPin, R.id.btn_copyLink, R.id.btn_search, R.id.btn_tgx101BrowserDesktop, R.id.btn_share, R.id.btn_openLink));
      java.util.List<String> titles = new java.util.ArrayList<>(java.util.Arrays.asList(
        Lang.getString(pinned ? R.string.Tgx101MiniAppUnpin : R.string.Tgx101MiniAppPin),
        Lang.getString(R.string.CopyLink),
        Lang.getString(R.string.Tgx101BrowserFind),
        Lang.getString(desktop ? R.string.Tgx101BrowserMobile : R.string.Tgx101BrowserDesktop),
        Lang.getString(R.string.Tgx101BrowserSendToChat),
        Lang.getString(R.string.Tgx101BrowserOpenChrome)));
      if (app) {
        ids.add(R.id.btn_tgx101BrowserInApp);
        titles.add(Lang.getString(R.string.Tgx101BrowserOpenInApp));
      }
      int[] idArray = new int[ids.size()];
      for (int i = 0; i < idArray.length; i++) idArray[i] = ids.get(i);
      showMore(idArray, titles.toArray(new String[0]), 0);
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    String url = currentUrl();
    if (id == R.id.btn_tgx101MiniAppPin) {
      pinned = !pinned;
      UI.showToast(pinned ? R.string.Tgx101MiniAppPinnedHint : R.string.Tgx101MiniAppUnpinnedHint, android.widget.Toast.LENGTH_SHORT);
    } else if (id == R.id.btn_copyLink) {
      UI.copyText(url, R.string.CopiedLink);
    } else if (id == R.id.btn_search) {
      showFind(true);
    } else if (id == R.id.btn_tgx101BrowserDesktop) {
      desktop = !desktop;
      WebSettings s = webView.getSettings();
      s.setUserAgentString(desktop ? DESKTOP_UA : null);
      s.setUseWideViewPort(true);
      s.setLoadWithOverviewMode(desktop);
      webView.reload();
    } else if (id == R.id.btn_share) {
      ShareController c = new ShareController(context, tdlib);
      c.setArguments(new ShareController.Args(url).setShare(url, null));
      c.show();
    } else if (id == R.id.btn_openLink) {
      openOutside(url);
    } else if (id == R.id.btn_tgx101BrowserInApp) {
      Uri uri = Uri.parse(url);
      Tgx101OpenWith.forgetSite(uri.getHost());
      Tgx101OpenWith.routeLink(context, uri, () -> { }); // the browser picked: it stays here, now remembered
    }
  }

  private void openOutside (String url) {
    Tgx101OpenWith.openLink(this, url);
  }

  private void openOutsideSystem (String url) {
    try {
      Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      context().startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    } catch (Throwable t) {
      UI.showToast(R.string.NoAppToOpen, android.widget.Toast.LENGTH_SHORT);
    }
  }

  private String currentUrl () {
    String u = webView != null ? webView.getUrl() : null;
    return u != null ? u : getArgumentsStrict();
  }

  @SuppressLint("SetJavaScriptEnabled")
  @Override
  protected View onCreateView (Context context) {
    headerCell = new DoubleHeaderView(context());
    headerCell.setThemedTextColor(this);
    headerCell.initWithMargin(Screen.dp(49f) * 2, true);
    String start = getArgumentsStrict();
    Uri u = Uri.parse(start);
    headerCell.setTitle(u.getHost() != null ? u.getHost() : start);
    headerCell.setSubtitle(addressLine(start));

    FrameLayoutFix contentView = new FrameLayoutFix(context);
    contentView.setBackgroundColor(Theme.getColor(ColorId.filling));
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    int barH = Screen.dp(48f);
    webView = new WebView(context);
    WebSettings settings = webView.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    settings.setDatabaseEnabled(true);
    settings.setSupportZoom(true);
    settings.setBuiltInZoomControls(true);
    settings.setDisplayZoomControls(false);
    settings.setUseWideViewPort(true);
    settings.setAllowFileAccess(false);
    settings.setAllowContentAccess(false);
    settings.setGeolocationEnabled(false);
    if (Build.VERSION.SDK_INT >= 21) {
      // (audit 2026-12-13): an https page loads nothing over plain http, and no third-party cookies (tracking across sites)
      settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
      CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false);
    }
    webView.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading (WebView view, WebResourceRequest request) {
        if (!request.isForMainFrame() && "http".equalsIgnoreCase(request.getUrl().getScheme())) return false; // a frame inside the page
        return handleLink(request.getUrl(), Build.VERSION.SDK_INT >= 24 && request.hasGesture());
      }

      @SuppressWarnings("deprecation")
      @Override
      public boolean shouldOverrideUrlLoading (WebView view, String url) {
        return handleLink(Uri.parse(url), false); // Android below 7: no way to know a tap made it — asked
      }

      @Override
      public void onPageStarted (WebView view, String url, Bitmap favicon) {
        if (favicon != null) icon = favicon;
        updateAddress(url);
      }

      @Override
      public void onPageFinished (WebView view, String url) {
        updateAddress(url);
      }
    });
    webView.setWebChromeClient(new WebChromeClient() {
      @Override
      public void onProgressChanged (WebView view, int newProgress) {
        setProgress(newProgress);
      }

      @Override
      public void onReceivedTitle (WebView view, String t) {
        if (t != null && !t.isEmpty() && !t.startsWith("http")) {
          title = t;
          headerCell.setTitle(t);
        }
      }

      @Override
      public void onReceivedIcon (WebView view, Bitmap favicon) {
        icon = favicon;
      }
    });
    // a file to download goes to the system (the browser), the WebView can't keep it
    webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> openOutsideSystem(url));
    contentView.addView(webView, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP, 0, 0, 0, barH));

    progress = new View(context);
    progress.setBackgroundColor(Theme.getColor(ColorId.textLink));
    progress.setPivotX(0);
    contentView.addView(progress, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(2f), Gravity.TOP));

    // the find bar, over the page's top
    findBar = new LinearLayout(context);
    findBar.setOrientation(LinearLayout.HORIZONTAL);
    findBar.setGravity(Gravity.CENTER_VERTICAL);
    findBar.setBackgroundColor(Theme.getColor(ColorId.filling));
    findBar.setPadding(Screen.dp(12f), 0, Screen.dp(4f), 0);
    findBar.setVisibility(View.GONE);
    findInput = new org.thunderdog.challegram.widget.Tgx101Field(context);
    findInput.setSingleLine(true);
    findInput.setInputType(InputType.TYPE_CLASS_TEXT);
    findInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    findInput.setHint(Lang.getString(R.string.Tgx101BrowserFind));
    findInput.setTextColor(Theme.textAccentColor());
    findInput.setHintTextColor(Theme.textDecentColor());
    findInput.setBackground(null);
    findInput.setOnEditorActionListener((v, actionId, event) -> {
      webView.findAllAsync(findInput.getText().toString());
      return true;
    });
    findInput.addTextChangedListener(new android.text.TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int a, int b, int c) { }
      @Override public void onTextChanged (CharSequence s, int a, int b, int c) { webView.findAllAsync(s.toString()); }
      @Override public void afterTextChanged (android.text.Editable s) { }
    });
    findBar.addView(findInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    findBar.addView(barButton(context, R.drawable.baseline_keyboard_arrow_up_24, R.string.Tgx101AccPrevious, v -> webView.findNext(false)), new LinearLayout.LayoutParams(Screen.dp(44f), ViewGroup.LayoutParams.MATCH_PARENT));
    findBar.addView(barButton(context, R.drawable.baseline_keyboard_arrow_down_24, R.string.Tgx101AccNext, v -> webView.findNext(true)), new LinearLayout.LayoutParams(Screen.dp(44f), ViewGroup.LayoutParams.MATCH_PARENT));
    findBar.addView(barButton(context, R.drawable.baseline_close_24, R.string.Tgx101ShareCloseLeave, v -> showFind(false)), new LinearLayout.LayoutParams(Screen.dp(44f), ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(findBar, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f), Gravity.TOP));

    // back, forward, reload, share
    LinearLayout bar = new LinearLayout(context);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setBackgroundColor(Theme.getColor(ColorId.filling));
    backButton = barButton(context, R.drawable.baseline_arrow_back_24, R.string.Tgx101AccBack, v -> { if (webView.canGoBack()) webView.goBack(); });
    forwardButton = barButton(context, R.drawable.baseline_arrow_forward_24, R.string.Tgx101AccForward, v -> { if (webView.canGoForward()) webView.goForward(); });
    bar.addView(backButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    bar.addView(forwardButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    bar.addView(barButton(context, R.drawable.baseline_replay_24, R.string.Tgx101AccReload, v -> webView.reload()), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    bar.addView(barButton(context, R.drawable.tgx101_share_links_24, R.string.Share, v -> onMoreItemPressed(R.id.btn_share)), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    // (user 2026-12-09 «пятую кнопку „Открыть в браузере“… стрелка хорошо»)
    bar.addView(barButton(context, R.drawable.baseline_launch_24, R.string.OpenInBrowser, v -> openOutside(currentUrl())), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    View line = new View(context);
    line.setBackgroundColor(Theme.separatorColor());
    contentView.addView(line, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)), Gravity.BOTTOM, 0, 0, 0, barH));
    contentView.addView(bar, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, barH, Gravity.BOTTOM));
    updateNav();

    webView.loadUrl(start);
    return contentView;
  }

  private ImageView barButton (Context context, int icon, int description, View.OnClickListener l) {
    ImageView v = new ImageView(context);
    v.setContentDescription(Lang.getString(description));
    v.setScaleType(ImageView.ScaleType.CENTER);
    v.setImageResource(icon);
    v.setColorFilter(Theme.iconColor());
    addThemeFilterListener(v, ColorId.icon);
    v.setOnClickListener(l);
    Views.setClickable(v);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(v);
    return v;
  }

  private void showFind (boolean show) {
    findBar.setVisibility(show ? View.VISIBLE : View.GONE);
    if (show) {
      findInput.requestFocus();
      UI.showKeyboardDelayed(findInput);
    } else {
      webView.clearMatches();
      findInput.setText("");
      org.thunderdog.challegram.tool.Keyboard.hide(findInput);
    }
  }

  private void setProgress (int p) {
    if (progress == null) return;
    progress.setScaleX(p / 100f);
    progress.animate().alpha(p >= 100 ? 0f : 1f).setDuration(p >= 100 ? 300 : 0).start();
  }

  private static String addressLine (String url) {
    Uri u = Uri.parse(url);
    String host = u.getHost() != null ? u.getHost() : url;
    if (host.startsWith("www.")) host = host.substring(4);
    return host;
  }

  private void updateAddress (String url) {
    if (url == null || headerCell == null) return;
    headerCell.setSubtitle(addressLine(url));
    updateNav();
  }

  private void updateNav () {
    if (backButton == null || webView == null) return;
    backButton.setAlpha(webView.canGoBack() ? 1f : .35f);
    forwardButton.setAlpha(webView.canGoForward() ? 1f : .35f);
  }

  /** a link inside the page: pages stay here, Telegram's go to the app, the rest to their apps */
  private boolean handleLink (Uri uri, boolean tapped) {
    String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(java.util.Locale.ROOT) : "";
    boolean telegram = org.thunderdog.challegram.data.TD.isTelegramMeHost(uri) || scheme.equals("tg");
    if (!telegram && scheme.equals("http") && webView != null && !"localhost".equals(uri.getHost()) && !"127.0.0.1".equals(uri.getHost())) {
      // (2026-12-31) an old http address (short links often end in one) is closed in the app and showed an error: its https twin is opened
      final String twin = "https" + uri.toString().substring(4);
      UI.post(() -> { if (webView != null) webView.loadUrl(twin); });
      return true;
    }
    if (!telegram && (scheme.equals("http") || scheme.equals("https"))) return false;
    // (audit 2026-12-13): a page may go to a link by itself (a script, a redirect) — what leaves the browser (Telegram's own
    // links, other apps) goes at once only after a tap on the page; otherwise the person is asked first
    if (!tapped) {
      final String url = uri.toString();
      showOptions(Lang.getString(R.string.OpenLinkConfirm, url), new int[] {R.id.btn_open, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Open), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL},
        new int[] {R.drawable.baseline_open_in_browser_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
          if (id == R.id.btn_open) openOutside(uri, telegram, scheme);
          return true;
        });
      return true;
    }
    openOutside(uri, telegram, scheme);
    return true;
  }

  private void openOutside (Uri uri, boolean telegram, String scheme) {
    if (telegram) {
      tdlib.ui().openUrl(this, uri.toString(), null);
      return;
    }
    try {
      Intent intent = scheme.equals("intent") ? Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME) : new Intent(Intent.ACTION_VIEW, uri);
      intent.addCategory(Intent.CATEGORY_BROWSABLE);
      intent.setComponent(null);
      intent.setSelector(null);
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      context().startActivity(intent);
    } catch (Throwable t) {
      Tgx101Diag.mark("browser: no app for " + scheme);
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    // (user 2026-12-13 «крестик в браузере полностью закрывает его, сейчас нужно два-три раза нажать»): the header's ✕
    // closes the browser at once — the pages behind are for the system back and the bar's arrow
    if (fromTop) {
      return super.performOnBackPressed(fromTop, commit);
    }
    if (findBar != null && findBar.getVisibility() == View.VISIBLE) {
      if (commit) showFind(false);
      return true;
    }
    if (webView != null && webView.canGoBack()) {
      if (commit) webView.goBack();
      return true;
    }
    // TGx101 (user 2026-12-09 «возвращаешься жестом назад… должно тоже сохраняться в птичку»): the system back folds it
    // into the bird, the header's ✕ closes it
    if (!fromTop && Tgx101Bird.canFold()) {
      if (commit) fold();
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  @Override
  public View getViewForApplyingOffsets () {
    return webView;
  }

  // folding into the bird

  private void fold () {
    if (closed || folding) return;
    folding = true;
    Tgx101MiniApps.add(this);
    if (webView != null) webView.onPause();
    navigateBack();
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (webView != null) webView.onResume();
  }

  @Override
  public long tgx101BotUserId () {
    return 0;
  }

  @Override
  public String tgx101Title () {
    return title.isEmpty() ? addressLine(currentUrl()) : title;
  }

  @Nullable
  @Override
  public String tgx101Address () {
    return addressLine(currentUrl());
  }

  @Nullable
  @Override
  public Bitmap tgx101Icon () {
    return icon;
  }

  @Override
  public boolean tgx101IsPinned () {
    return pinned;
  }

  @Override
  public void tgx101CloseFolded () {
    folding = false;
    destroy();
  }

  @Override
  public void tgx101UnfoldIt () {
    Tgx101Diag.mark("browser: unfolded");
    folding = false;
    Tgx101MiniApps.remove(this);
    context().navigation().navigateTo(this);
  }

  @Override
  public void destroy () {
    if (folding) return;
    Tgx101MiniApps.remove(this);
    super.destroy();
    closed = true;
    if (webView != null) webView.destroy();
  }
}

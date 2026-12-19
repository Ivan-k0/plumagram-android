package org.thunderdog.challegram.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-12-07 15:01 «открыть с помощью… список программ… галочка "Запомнить выбор"… дальше сразу в выбранной
 * программе, а не во встроенном просмотрщике»): PDF and text files. The choice lists the built-in viewer and every app that
 * opens the type; with «Remember» ticked the next file of that kind goes straight where it was chosen.
 */
public final class Tgx101OpenWith {
  public static final String KIND_PDF = "pdf", KIND_TEXT = "text";
  private static final String KEY = "tgx101_open_with_";

  private Tgx101OpenWith () { }

  /** the remembered app's package for the kind, null — the built-in viewer */
  @Nullable
  public static String remembered (String kind) {
    String pkg = Settings.instance().getString(KEY + kind, null);
    if (pkg == null || pkg.isEmpty()) return null;
    try {
      org.thunderdog.challegram.tool.UI.getContext().getPackageManager().getPackageInfo(pkg, 0);
      return pkg;
    } catch (Throwable t) {
      Settings.instance().remove(KEY + kind); // the app is gone: back to the built-in viewer
      return null;
    }
  }

  /** PDF or text by the name / type, null — neither */
  @Nullable
  public static String kindOf (@Nullable String fileName, @Nullable String mimeType) {
    String ext = fileName != null && fileName.lastIndexOf('.') != -1 ? fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT) : "";
    if ("pdf".equals(ext) || "application/pdf".equals(mimeType)) return KIND_PDF;
    if ((!ext.isEmpty() && org.thunderdog.challegram.tool.TGMimeType.isPlainTextExtension(ext)) || (mimeType != null && !mimeType.isEmpty() && org.thunderdog.challegram.tool.TGMimeType.isPlainTextMimeType(mimeType))) return KIND_TEXT;
    return null;
  }

  public static String mimeOf (String kind, @Nullable String mimeType) {
    if (KIND_PDF.equals(kind)) return "application/pdf";
    return mimeType == null || mimeType.isEmpty() || !mimeType.startsWith("text/") ? "text/plain" : mimeType;
  }

  private static boolean skipOnce;

  /** the next open goes to the built-in viewer even with an app remembered (it was picked in the choice) */
  public static void skipRememberedOnce () {
    skipOnce = true;
  }

  /** opens the file in the remembered app; false — none remembered (or it failed), the built-in viewer goes on */
  public static boolean openRemembered (BaseActivity context, File file, String kind, String mimeType) {
    if (skipOnce) {
      skipOnce = false;
      return false;
    }
    String pkg = remembered(kind);
    if (pkg == null) return false;
    boolean ok = launch(context, file, mimeType, pkg);
    Tgx101Diag.mark("open with: " + kind + " straight to the remembered app " + (ok ? "" : "— failed, built-in viewer"));
    return ok;
  }

  private static boolean launch (BaseActivity context, File file, String mimeType, String pkg) {
    Uri uri = U.contentUriFromFile(file);
    if (uri == null) return false;
    Intent intent = new Intent(Intent.ACTION_VIEW);
    intent.setDataAndType(uri, mimeType);
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    intent.setPackage(pkg);
    try {
      context.startActivity(intent);
      return true;
    } catch (Throwable t) {
      return false;
    }
  }

  /** the choice: the built-in viewer ({@code builtIn}, null — not offered) and the apps, with «Remember the choice» */
  public static void choose (ViewController<?> c, File file, String kind, String mimeType, @Nullable Runnable builtIn) {
    BaseActivity context = c.context();
    Uri uri = U.contentUriFromFile(file);
    PackageManager pm = context.getPackageManager();
    List<ResolveInfo> apps = new ArrayList<>();
    if (uri != null) {
      Intent probe = new Intent(Intent.ACTION_VIEW);
      probe.setDataAndType(uri, mimeType);
      try {
        for (ResolveInfo info : pm.queryIntentActivities(probe, 0)) {
          if (info.activityInfo == null || context.getPackageName().equals(info.activityInfo.packageName)) continue;
          boolean seen = false;
          for (ResolveInfo other : apps) {
            if (other.activityInfo.packageName.equals(info.activityInfo.packageName)) { seen = true; break; }
          }
          if (!seen) apps.add(info);
        }
      } catch (Throwable ignored) { }
    }
    String current = remembered(kind);

    LinearLayout list = new LinearLayout(context);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(0, Screen.dp(4f), 0, Screen.dp(4f));
    CheckBox remember = new CheckBox(context);
    final AlertDialog[] dialog = new AlertDialog[1];

    if (builtIn != null) {
      addRow(list, context.getApplicationInfo().loadIcon(pm), Lang.getString(R.string.Tgx101OpenBuiltIn), current == null, v -> {
        if (remember.isChecked()) Settings.instance().remove(KEY + kind);
        Tgx101Diag.mark("open with: " + kind + " — built-in" + (remember.isChecked() ? ", remembered" : ""));
        if (dialog[0] != null) dialog[0].dismiss();
        builtIn.run();
      });
    }
    for (ResolveInfo info : apps) {
      final String pkg = info.activityInfo.packageName;
      addRow(list, info.loadIcon(pm), String.valueOf(info.loadLabel(pm)), pkg.equals(current), v -> {
        if (dialog[0] != null) dialog[0].dismiss();
        if (!launch(context, file, mimeType, pkg)) {
          org.thunderdog.challegram.tool.UI.showToast(R.string.NoAppToOpen, android.widget.Toast.LENGTH_SHORT);
          return;
        }
        if (remember.isChecked()) Settings.instance().putString(KEY + kind, pkg);
        Tgx101Diag.mark("open with: " + kind + " — another app" + (remember.isChecked() ? ", remembered" : ""));
      });
    }
    if (apps.isEmpty()) {
      TextView none = new TextView(context);
      none.setText(Lang.getString(R.string.NoAppToOpen));
      none.setTextColor(Theme.getColor(ColorId.textLight));
      none.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      none.setPadding(Screen.dp(24f), Screen.dp(12f), Screen.dp(24f), Screen.dp(12f));
      list.addView(none);
    }

    remember.setText(Lang.getString(R.string.Tgx101OpenRemember));
    remember.setTextColor(Theme.getColor(ColorId.text));
    remember.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    rp.leftMargin = Screen.dp(18f);
    rp.topMargin = Screen.dp(6f);
    list.addView(remember, rp);

    ScrollView scroll = new ScrollView(context);
    scroll.addView(list);
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.Tgx101OpenWith));
    b.setView(scroll);
    b.setNegativeButton(Lang.getString(R.string.Cancel), null);
    dialog[0] = c.showAlert(b);
    Tgx101Diag.mark("open with: " + kind + " choice, " + apps.size() + " app(s), remembered " + (current != null ? "an app" : "none"));
  }

  // TGx101 (user 2026-12-09 «как поменять браузер, если я выбрал один… запомнить выбор… и в поиск по картинке… и PDF»,
  // variants «А без удержания» and «В»): links «in the browser» and the image search get the same choice with «Remember»;
  // Settings › Interface › «Open with» shows and changes every remembered choice
  public static final String KIND_LINK = "link", KIND_IMAGE_SEARCH = "image_search";
  /** the image search's «another app» — the system's own list each time */
  public static final String OTHER = "*other";

  public static final class Option {
    public final String pkg;
    public final CharSequence label;
    @Nullable public final android.graphics.drawable.Drawable icon;

    public Option (String pkg, CharSequence label, @Nullable android.graphics.drawable.Drawable icon) {
      this.pkg = pkg;
      this.label = label;
      this.icon = icon;
    }
  }

  public interface Picked {
    /** {@code pkg} null — the built-in viewer */
    void onPicked (@Nullable String pkg);
  }

  /** the remembered app for a link or the image search (OTHER included), null — ask */
  @Nullable
  public static String rememberedChoice (String kind) {
    String pkg = Settings.instance().getString(KEY + kind, null);
    if (OTHER.equals(pkg)) return pkg;
    return remembered(kind);
  }

  public static void forget (String kind) {
    Settings.instance().remove(KEY + kind);
  }

  /** the apps that can do the kind's job */
  public static List<Option> options (android.content.Context context, String kind) {
    List<Option> out = new ArrayList<>();
    PackageManager pm = context.getPackageManager();
    if (KIND_IMAGE_SEARCH.equals(kind)) {
      String google = org.thunderdog.challegram.mediaview.Tgx101ImageSearch.googlePackage(context);
      if (google != null) out.add(new Option(google, "Google Lens", iconOf(pm, google)));
      if (org.thunderdog.challegram.mediaview.Tgx101ImageSearch.has(context, org.thunderdog.challegram.mediaview.Tgx101ImageSearch.BING)) {
        out.add(new Option(org.thunderdog.challegram.mediaview.Tgx101ImageSearch.BING, "Bing", iconOf(pm, org.thunderdog.challegram.mediaview.Tgx101ImageSearch.BING)));
      }
      out.add(new Option(OTHER, Lang.getString(R.string.Tgx101ImageSearchOther), null));
      return out;
    }
    Intent probe = new Intent(Intent.ACTION_VIEW);
    if (KIND_LINK.equals(kind)) {
      probe.setData(Uri.parse("https://example.com/"));
      probe.addCategory(Intent.CATEGORY_BROWSABLE);
    } else {
      probe.setDataAndType(Uri.parse("content://" + context.getPackageName() + ".probe/file"), mimeOf(kind, null));
    }
    try {
      int flags = android.os.Build.VERSION.SDK_INT >= 23 ? PackageManager.MATCH_ALL : 0;
      for (ResolveInfo info : pm.queryIntentActivities(probe, flags)) {
        if (info.activityInfo == null || context.getPackageName().equals(info.activityInfo.packageName)) continue;
        boolean seen = false;
        for (Option o : out) {
          if (o.pkg.equals(info.activityInfo.packageName)) { seen = true; break; }
        }
        if (!seen) out.add(new Option(info.activityInfo.packageName, info.loadLabel(pm), info.loadIcon(pm)));
      }
    } catch (Throwable ignored) { }
    return out;
  }

  @Nullable
  private static android.graphics.drawable.Drawable iconOf (PackageManager pm, String pkg) {
    try {
      return pm.getApplicationIcon(pkg);
    } catch (Throwable t) {
      return null;
    }
  }

  /** the label of the remembered choice, for the settings */
  public static String choiceName (android.content.Context context, String kind) {
    String pkg = KIND_LINK.equals(kind) || KIND_IMAGE_SEARCH.equals(kind) ? rememberedChoice(kind) : remembered(kind);
    if (pkg == null) {
      return Lang.getString(KIND_LINK.equals(kind) || KIND_IMAGE_SEARCH.equals(kind) ? R.string.Tgx101OpenAsk : R.string.Tgx101OpenBuiltIn);
    }
    if (OTHER.equals(pkg)) return Lang.getString(R.string.Tgx101ImageSearchOther);
    for (Option o : options(context, kind)) {
      if (o.pkg.equals(pkg)) return String.valueOf(o.label);
    }
    try {
      PackageManager pm = context.getPackageManager();
      return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
    } catch (Throwable t) {
      return pkg;
    }
  }

  /**
   * the choice with «Remember» ({@code settings} false), or the settings' choice ({@code settings} true: no tick, the pick
   * is remembered, the first row — «Ask every time» for links and the image search, the built-in viewer for files)
   */
  public static void pick (ViewController<?> c, String kind, String title, boolean settings, @Nullable Picked picked) {
    BaseActivity context = c.context();
    List<Option> apps = options(context, kind);
    boolean files = !KIND_LINK.equals(kind) && !KIND_IMAGE_SEARCH.equals(kind);
    String current = files ? remembered(kind) : rememberedChoice(kind);
    LinearLayout list = new LinearLayout(context);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(0, Screen.dp(4f), 0, Screen.dp(4f));
    CheckBox remember = new CheckBox(context);
    final AlertDialog[] dialog = new AlertDialog[1];
    if (settings) {
      android.graphics.drawable.Drawable first = files ? context.getApplicationInfo().loadIcon(context.getPackageManager()) : null;
      addRow(list, first, Lang.getString(files ? R.string.Tgx101OpenBuiltIn : R.string.Tgx101OpenAsk), current == null, v -> {
        forget(kind);
        Tgx101Diag.mark("open with: " + kind + " — settings: " + (files ? "built-in" : "ask"));
        if (dialog[0] != null) dialog[0].dismiss();
        if (picked != null) picked.onPicked(null);
      });
    }
    for (Option o : apps) {
      addRow(list, o.icon != null ? o.icon : androidx.core.content.ContextCompat.getDrawable(context, R.drawable.baseline_more_horiz_24), String.valueOf(o.label), o.pkg.equals(current), v -> {
        if (dialog[0] != null) dialog[0].dismiss();
        if (settings || remember.isChecked()) Settings.instance().putString(KEY + kind, o.pkg);
        Tgx101Diag.mark("open with: " + kind + " — an app" + (settings ? ", from the settings" : remember.isChecked() ? ", remembered" : ""));
        if (picked != null) picked.onPicked(o.pkg);
      });
    }
    if (apps.isEmpty()) {
      TextView none = new TextView(context);
      none.setText(Lang.getString(R.string.NoAppToOpen));
      none.setTextColor(Theme.getColor(ColorId.textLight));
      none.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      none.setPadding(Screen.dp(24f), Screen.dp(12f), Screen.dp(24f), Screen.dp(12f));
      list.addView(none);
    }
    if (!settings) {
      remember.setText(Lang.getString(R.string.Tgx101OpenRemember));
      remember.setTextColor(Theme.getColor(ColorId.text));
      remember.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      rp.leftMargin = Screen.dp(18f);
      rp.topMargin = Screen.dp(6f);
      list.addView(remember, rp);
      TextView hint = new TextView(context);
      hint.setText(Lang.getString(R.string.Tgx101OpenRememberHint));
      hint.setTextColor(Theme.getColor(ColorId.textLight));
      hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      hint.setPadding(Screen.dp(24f), Screen.dp(2f), Screen.dp(24f), Screen.dp(6f));
      list.addView(hint);
    }
    ScrollView scroll = new ScrollView(context);
    scroll.addView(list);
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(title);
    b.setView(scroll);
    b.setNegativeButton(Lang.getString(R.string.Cancel), null);
    dialog[0] = c.showAlert(b);
    Tgx101Diag.mark("open with: " + kind + " choice" + (settings ? " (settings)" : "") + ", " + apps.size() + " option(s)");
  }

  /** a link in the browser: straight to the remembered one, otherwise the choice */
  public static void openLink (ViewController<?> c, String url) {
    String pkg = rememberedChoice(KIND_LINK);
    if (pkg != null && launchLink(c.context(), url, pkg)) return;
    pick(c, KIND_LINK, Lang.getString(R.string.Tgx101BrowserOpenChrome), false, p -> {
      if (p != null && !launchLink(c.context(), url, p)) {
        org.thunderdog.challegram.tool.UI.showToast(R.string.NoAppToOpen, android.widget.Toast.LENGTH_SHORT);
      }
    });
  }

  private static boolean launchLink (android.content.Context context, String url, String pkg) {
    try {
      Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      intent.setPackage(pkg);
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      context.startActivity(intent);
      return true;
    } catch (Throwable t) {
      return false;
    }
  }

  private static final String HERE = "*here";

  /**
   * (user voice 2026-12-13 19:07 «ссылки, которые должны открываться в приложениях, теперь открываются в нашем браузере…
   * давать на выбор… и если запоминаешь, где открываются такие ссылки, то должно открываться в приложении»): a link that an
   * installed app (not a browser) takes — YouTube, a shop, maps — goes there or to the built-in browser by the choice made
   * for its site; with none made yet, the choice is asked (remembered by default).
   * @return true — taken here (the app opened, or the choice is shown and {@code here} runs if the browser is picked)
   */
  public static boolean routeLink (BaseActivity context, Uri uri, Runnable here) {
    String host = uri.getHost();
    if (host == null) return false;
    host = host.toLowerCase(java.util.Locale.ROOT);
    if (host.startsWith("www.")) host = host.substring(4);
    List<Option> apps = linkApps(context, uri);
    if (apps.isEmpty()) return false;
    final String key = KEY + "site_" + host;
    String saved = Settings.instance().getString(key, null);
    if (HERE.equals(saved)) return false;
    if (saved != null) {
      for (Option o : apps) {
        if (o.pkg.equals(saved) && launchLink(context, uri.toString(), o.pkg)) {
          Tgx101Diag.mark("link: " + host + " straight to its remembered app");
          return true;
        }
      }
      Settings.instance().remove(key); // the app is gone: ask again
    }
    // (user 2026-12-16 «Ссылки на приложения»): with no choice remembered for the site, the rule from Settings › Interface
    final int rule = appLinks();
    if (rule == APP_LINKS_AS_LINK) return false;
    if (rule == APP_LINKS_APP) {
      for (Option o : apps) {
        if (launchLink(context, uri.toString(), o.pkg)) {
          Tgx101Diag.mark("link: " + host + " — its app, by the rule");
          return true;
        }
      }
      return false;
    }
    ViewController<?> c = context.navigation() != null ? context.navigation().getCurrentStackItem() : null;
    if (c == null) return false;
    final String site = host;
    // (user 2026-12-16 «это окно, галочка, допотопная, сделай более современной»): a sheet from the bottom as «Share» — the
    // apps as big icons, PlumaGram among them, a switch «Always open this way» instead of the old tick; a swipe or a tap
    // outside closes it with nothing opened
    final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    final androidx.appcompat.widget.SwitchCompat[] always = new androidx.appcompat.widget.SwitchCompat[1];
    h[0] = Tgx101Sheet.show(c, null, body -> {
      body.addView(Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101OpenSiteTitle, site)));
      TextView address = new TextView(context);
      address.setText(uri.toString());
      address.setSingleLine(true);
      address.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
      address.setTextColor(Theme.textDecentColor());
      address.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      address.setPadding(Screen.dp(20f), 0, Screen.dp(20f), Screen.dp(10f));
      body.addView(address);
      android.widget.GridLayout grid = new android.widget.GridLayout(context);
      grid.setColumnCount(4);
      grid.setPadding(Screen.dp(8f), 0, Screen.dp(8f), Screen.dp(6f));
      for (Option o : apps) {
        grid.addView(appTile(context, o.icon, String.valueOf(o.label), v -> {
          h[0].dismiss();
          if (!launchLink(context, uri.toString(), o.pkg)) {
            org.thunderdog.challegram.tool.UI.showToast(R.string.NoAppToOpen, android.widget.Toast.LENGTH_SHORT);
            here.run();
            return;
          }
          if (always[0].isChecked()) rememberSite(site, o.pkg);
          Tgx101Diag.mark("link: " + site + " — an app" + (always[0].isChecked() ? ", remembered" : ""));
        }));
      }
      grid.addView(appTile(context, context.getApplicationInfo().loadIcon(context.getPackageManager()), Lang.getString(R.string.Tgx101LinksPlumaGram), v -> {
        h[0].dismiss();
        if (always[0].isChecked()) rememberSite(site, HERE);
        Tgx101Diag.mark("link: " + site + " — the built-in browser" + (always[0].isChecked() ? ", remembered" : ""));
        here.run();
      }));
      body.addView(grid);
      LinearLayout row = new LinearLayout(context);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(android.view.Gravity.CENTER_VERTICAL);
      row.setPadding(Screen.dp(20f), Screen.dp(4f), Screen.dp(16f), Screen.dp(8f));
      row.setMinimumHeight(Screen.dp(52f));
      TextView label = new TextView(context);
      label.setText(Lang.getString(R.string.Tgx101OpenAlways));
      label.setTextColor(Theme.textAccentColor());
      label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      always[0] = new androidx.appcompat.widget.SwitchCompat(context);
      always[0].setChecked(false);
      row.addView(always[0]);
      row.setOnClickListener(v -> always[0].toggle());
      body.addView(row);
    });
    Tgx101Diag.mark("link: " + host + " — " + apps.size() + " app(s) take it, the choice shown");
    return true;
  }

  private static View appTile (android.content.Context context, @Nullable android.graphics.drawable.Drawable icon, String label, View.OnClickListener click) {
    LinearLayout tile = new LinearLayout(context);
    tile.setOrientation(LinearLayout.VERTICAL);
    tile.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    tile.setPadding(Screen.dp(4f), Screen.dp(8f), Screen.dp(4f), Screen.dp(8f));
    org.thunderdog.challegram.tool.Views.setClickable(tile);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(tile);
    tile.setOnClickListener(click);
    android.widget.ImageView image = new android.widget.ImageView(context);
    image.setImageDrawable(icon);
    tile.addView(image, new LinearLayout.LayoutParams(Screen.dp(52f), Screen.dp(52f)));
    TextView name = new TextView(context);
    name.setText(label);
    name.setTextColor(Theme.textAccentColor());
    name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
    name.setGravity(android.view.Gravity.CENTER);
    name.setMaxLines(2);
    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    np.topMargin = Screen.dp(6f);
    tile.addView(name, np);
    android.widget.GridLayout.LayoutParams gp = new android.widget.GridLayout.LayoutParams(android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED), android.os.Build.VERSION.SDK_INT >= 21 ? android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f) : android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED)); // a weight only on Android 5+
    // Android 4: no weights in a GridLayout — a quarter of the screen's width less the sheet's sides
    gp.width = android.os.Build.VERSION.SDK_INT >= 21 ? 0 : (Screen.currentWidth() - Screen.dp(16f)) / 4;
    tile.setLayoutParams(gp);
    return tile;
  }

  // «Links to apps» (Settings › Interface): what a link an installed app takes does when its site has no choice remembered
  public static final int APP_LINKS_ASK = 0, APP_LINKS_APP = 1, APP_LINKS_AS_LINK = 2;
  private static final String KEY_APP_LINKS = "tgx101_app_links", KEY_SITES = KEY + "sites";

  public static int appLinks () {
    return Settings.instance().getInt(KEY_APP_LINKS, APP_LINKS_ASK);
  }

  public static void setAppLinks (int mode) {
    Settings.instance().putInt(KEY_APP_LINKS, mode);
  }

  private static void rememberSite (String host, String value) {
    Settings.instance().putString(KEY + "site_" + host, value);
    String sites = Settings.instance().getString(KEY_SITES, "");
    if (!(" " + sites + " ").contains(" " + host + " ")) Settings.instance().putString(KEY_SITES, (sites + " " + host).trim());
  }

  public static boolean hasRememberedSites () {
    for (String host : Settings.instance().getString(KEY_SITES, "").split(" ")) {
      if (!host.isEmpty() && Settings.instance().getString(KEY + "site_" + host, null) != null) return true;
    }
    return false;
  }

  public static void forgetAllSites () {
    for (String host : Settings.instance().getString(KEY_SITES, "").split(" ")) {
      if (!host.isEmpty()) Settings.instance().remove(KEY + "site_" + host);
    }
    Settings.instance().remove(KEY_SITES);
    Tgx101Diag.mark("link: every remembered site forgotten");
  }

  /** the site's choice is forgotten: the next link asks again (the browser's menu) */
  public static void forgetSite (String host) {
    if (host == null) return;
    host = host.toLowerCase(java.util.Locale.ROOT);
    if (host.startsWith("www.")) host = host.substring(4);
    Settings.instance().remove(KEY + "site_" + host);
  }

  /** the apps that take this very link and are not browsers (a browser takes any site) */
  public static List<Option> linkApps (android.content.Context context, Uri uri) {
    List<Option> out = new ArrayList<>();
    PackageManager pm = context.getPackageManager();
    java.util.Set<String> browsers = new java.util.HashSet<>();
    for (Option o : options(context, KIND_LINK)) browsers.add(o.pkg);
    try {
      Intent probe = new Intent(Intent.ACTION_VIEW, uri);
      probe.addCategory(Intent.CATEGORY_BROWSABLE);
      for (ResolveInfo info : pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)) {
        if (info.activityInfo == null) continue;
        String pkg = info.activityInfo.packageName;
        if (context.getPackageName().equals(pkg) || browsers.contains(pkg)) continue;
        boolean seen = false;
        for (Option o : out) {
          if (o.pkg.equals(pkg)) { seen = true; break; }
        }
        if (!seen) out.add(new Option(pkg, info.loadLabel(pm), info.loadIcon(pm)));
      }
    } catch (Throwable ignored) { }
    return out;
  }

  private static void addRow (LinearLayout list, @Nullable android.graphics.drawable.Drawable icon, String name, boolean current, View.OnClickListener onClick) {
    LinearLayout row = new LinearLayout(list.getContext());
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(24f), 0, Screen.dp(20f), 0);
    org.thunderdog.challegram.tool.Views.setClickable(row);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);
    row.setOnClickListener(onClick);
    ImageView iconView = new ImageView(list.getContext());
    iconView.setImageDrawable(icon);
    row.addView(iconView, new LinearLayout.LayoutParams(Screen.dp(36f), Screen.dp(36f)));
    TextView text = new TextView(list.getContext());
    text.setText(name);
    text.setTextColor(Theme.getColor(ColorId.text));
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    text.setSingleLine(true);
    text.setEllipsize(android.text.TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    tp.leftMargin = Screen.dp(16f);
    row.addView(text, tp);
    if (current) {
      ImageView check = new ImageView(list.getContext());
      check.setImageResource(R.drawable.baseline_check_24);
      check.setColorFilter(Theme.getColor(ColorId.iconActive));
      row.addView(check, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
    }
    list.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));
  }
}

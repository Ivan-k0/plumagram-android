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

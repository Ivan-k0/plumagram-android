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
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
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
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.util.Locale;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.collection.IntList;
import org.thunderdog.challegram.util.StringList;

/**
 * TGx101 (user 2026-12-06 «делай выделение текста и пдф»): a PDF opens right in the app — see {@link Tgx101PdfView}.
 * ⋮ — open in another app, share the file, copy all the text. Over a selection: Copy · Select all · Share.
 */
@androidx.annotation.RequiresApi(Build.VERSION_CODES.LOLLIPOP)
public final class Tgx101PdfController extends ViewController<Tgx101PdfController.Args> implements Menu, MoreDelegate {
  public static final class Args {
    final String title, path, mimeType;

    public Args (String title, String path, String mimeType) {
      this.title = title;
      this.path = path;
      this.mimeType = mimeType;
    }
  }

  public static boolean canOpen (@Nullable String extension, @Nullable String mimeType) {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP &&
      ("pdf".equalsIgnoreCase(extension) || (mimeType != null && "application/pdf".equals(mimeType.toLowerCase(Locale.ROOT))));
  }

  public Tgx101PdfController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101Pdf;
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_tgx101Pdf; // its own: the text viewer's header kept the ☀ (Xiaomi check 2026-12-06)
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  @Override
  protected boolean allowMenuReuse () {
    return false; // TGx101: the header buttons are this screen's own (kept in fields, clicks to this instance) — a reopened screen would get the closed one's
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_tgx101Pdf) {
      // TGx101 (user 2026-12-06 «тёмный режим добавь в шапку рядом с три точки, как в газете»): ☾ turns the pages dark, ☀ back
      darkButton = header.addButton(menu, R.id.btn_tgx101PdfDark, darkIcon(), 49f, this, getHeaderIconColorId());
      header.addMoreButton(menu, this);
    }
  }

  private org.thunderdog.challegram.navigation.HeaderButton darkButton;

  private int darkIcon () {
    return (pdfView != null ? pdfView.isDark() : org.thunderdog.challegram.theme.Theme.isDark()) ? R.drawable.tgx101_sun_24 : R.drawable.baseline_brightness_2_24;
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.btn_tgx101PdfDark) {
      onMoreItemPressed(id);
      return;
    }
    if (id == R.id.menu_btn_more) {
      IntList ids = new IntList(3);
      StringList strings = new StringList(3);
      ids.append(R.id.btn_openLink);
      strings.append(R.string.Tgx101OpenWith);
      ids.append(R.id.btn_share);
      strings.append(R.string.Share);
      if (Build.VERSION.SDK_INT >= 35) {
        ids.append(R.id.btn_copyText);
        strings.append(R.string.Tgx101PdfCopyAll);
      }
      if (pdfView != null && pdfView.getPageCount() > 0) { // TGx101 (user 2026-12-06 «лёгкий PDF»)
        ids.append(R.id.btn_rotate);
        strings.append(R.string.Tgx101PdfRotatePage);
        ids.append(R.id.btn_delete);
        strings.append(R.string.Tgx101PdfDeletePage);
        if (pdfView.hasPageEdits()) {
          ids.append(R.id.btn_saveFile);
          strings.append(R.string.Tgx101PdfSaveEdited);
          ids.append(R.id.btn_discard);
          strings.append(R.string.Tgx101PdfUndoPages);
        }
        ids.append(R.id.btn_tgx101PdfImages);
        strings.append(R.string.Tgx101PdfSaveImages);
        if (Build.VERSION.SDK_INT >= 35) {
          ids.append(R.id.btn_tgx101PdfText);
          strings.append(R.string.Tgx101PdfSaveText);
        }
      }
      showMore(ids.get(), strings.get(), 0);
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    Args args = getArgumentsStrict();
    File file = new File(args.path);
    if (id == R.id.btn_openLink) {
      Tgx101OpenWith.choose(this, file, Tgx101OpenWith.KIND_PDF, "application/pdf", () -> { }); // the built-in: stay here
    } else if (id == R.id.btn_share) {
      shareFile(file);
    } else if (id == R.id.btn_tgx101PdfDark && pdfView != null) {
      boolean dark = !pdfView.isDark();
      pdfView.setDark(dark);
      if (darkButton != null) darkButton.setImageResource(darkIcon());
    } else if (id == R.id.btn_rotate && pdfView != null) {
      pdfView.rotatePage(pdfView.getCurrentPage());
    } else if (id == R.id.btn_delete && pdfView != null) {
      if (!pdfView.removePage(pdfView.getCurrentPage())) UI.showToast(R.string.Tgx101PdfLastPage, Toast.LENGTH_SHORT);
    } else if (id == R.id.btn_discard && pdfView != null) {
      pdfView.resetPageEdits();
    } else if (id == R.id.btn_saveFile && pdfView != null) {
      tgx101SaveEdited();
    } else if (id == R.id.btn_tgx101PdfImages && pdfView != null) {
      UI.showToast(R.string.Tgx101FileWorking, Toast.LENGTH_SHORT);
      pdfView.exportImages(Tgx101FileExport.freshFolder(), Tgx101FileExport.baseName(tgx101Name()), files -> {
        if (files == null || files.isEmpty()) UI.showToast(R.string.Error, Toast.LENGTH_SHORT);
        else Tgx101FileExport.offer(this, files, "image/jpeg");
      });
    } else if (id == R.id.btn_tgx101PdfText && pdfView != null) {
      pdfView.loadAllText(text -> {
        if (text == null || text.trim().isEmpty()) {
          UI.showToast(R.string.Tgx101PdfNoText, Toast.LENGTH_SHORT);
          return;
        }
        File out = new File(Tgx101FileExport.freshFolder(), Tgx101FileExport.withSuffix(tgx101Name(), Lang.getString(R.string.Tgx101FileTextSuffix), "txt"));
        try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(out), java.nio.charset.StandardCharsets.UTF_8)) {
          w.write(text);
        } catch (Throwable t) {
          UI.showToast(R.string.Error, Toast.LENGTH_SHORT);
          return;
        }
        Tgx101FileExport.offer(this, java.util.Collections.singletonList(out), "text/plain");
      });
    } else if (id == R.id.btn_copyText && pdfView != null) {
      pdfView.loadAllText(text -> {
        if (text == null) UI.showToast(R.string.Tgx101PdfNoText, Toast.LENGTH_SHORT);
        else UI.copyText(text, R.string.CopiedText);
      });
    }
  }

  private void shareFile (File file) {
    Uri uri = U.contentUriFromFile(file);
    if (uri == null) return;
    Intent intent = new Intent(Intent.ACTION_SEND);
    intent.setType("application/pdf");
    intent.putExtra(Intent.EXTRA_STREAM, uri);
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try {
      context.startActivity(Intent.createChooser(intent, Lang.getString(R.string.Share)));
    } catch (Throwable ignored) { }
  }

  private DoubleHeaderView headerCell;
  private Tgx101PdfView pdfView;
  private LinearLayout selectionBar;
  private boolean failed;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  /** TGx101: goes down under the player's bar (user 2026-12-25: a playing track covered the search field of the settings) */
  @Override
  protected boolean tgx101PadUnderPlayer () {
    return true;
  }

  @Override
  protected View onCreateView (Context context) {
    Args args = getArgumentsStrict();
    headerCell = new DoubleHeaderView(context);
    headerCell.setThemedTextColor(this);
    headerCell.initWithMargin(Screen.dp(49f) * 2, true); // TGx101 (user 2026-12-16 14:15, photo): two buttons on the right — ☀ and ⋮; with room for one the name ran under ☀
    headerCell.setTitle(args.title != null ? args.title : new File(args.path).getName());
    headerCell.setSubtitle(Lang.getString(R.string.LoadingInformation));

    FrameLayoutFix wrap = new FrameLayoutFix(context);
    pdfView = new Tgx101PdfView(context, new Tgx101PdfView.Listener() {
      @Override
      public void onOpened (int pageCount) {
        onPageChanged(0, pageCount);
      }

      @Override
      public void onFailed (Throwable t) {
        if (failed || isDestroyed()) return;
        failed = true;
        // a locked (password) or broken file: the phone's own apps may still open it
        UI.showToast(R.string.Tgx101PdfCantOpen, Toast.LENGTH_SHORT);
        Intents.openFileAsType(context(), new File(args.path), "application/pdf");
        navigateBack();
      }

      @Override
      public void onPageChanged (int page, int pageCount) {
        headerCell.setSubtitle(Lang.getString(R.string.Tgx101PdfPageOf, page + 1, pageCount));
      }

      @Override
      public void onSelection (@Nullable String text, float anchorTop, float anchorBottom) {
        placeSelectionBar(text, anchorTop, anchorBottom);
      }

      @Override
      public void onLink (String url) {
        UI.openUrl(url);
      }

      @Override
      public void onNoTextHere () {
        UI.showToast(Build.VERSION.SDK_INT < 35 ? R.string.Tgx101PdfSelectNeedsNewAndroid : R.string.Tgx101PdfNoText, Toast.LENGTH_SHORT);
      }
    });
    pdfView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    wrap.addView(pdfView);

    selectionBar = new LinearLayout(context);
    selectionBar.setOrientation(LinearLayout.HORIZONTAL);
    selectionBar.setVisibility(View.GONE);
    int pad = Screen.dp(4f);
    selectionBar.setPadding(pad, pad, pad, pad);
    selectionBar.setElevation(Screen.dp(6f));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(Screen.dp(14f));
    bg.setColor(Theme.fillingColor());
    bg.setStroke(Math.max(1, Screen.dp(.5f)), Theme.separatorColor());
    selectionBar.setBackground(bg);
    selectionBar.addView(barButton(context, R.string.Copy, v -> {
      String text = pdfView.selectedText();
      if (text != null) UI.copyText(text, R.string.CopiedText);
      pdfView.clearSelection();
    }));
    selectionBar.addView(barButton(context, R.string.Tgx101EditorSelectAll, v -> pdfView.selectAllOnPage()));
    selectionBar.addView(barButton(context, R.string.Share, v -> {
      String text = pdfView.selectedText();
      if (text != null) Intents.shareText(text);
    }));
    selectionBar.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    wrap.addView(selectionBar);

    pdfView.setDark(org.thunderdog.challegram.theme.Theme.isDark()); // TGx101 (user 2026-12-16 14:16 «цвет просмотрщика по умолчанию — цвет темы приложения»): every PDF opens in the app's theme, ☀ changes it for this one
    float[] place = Tgx101FilePlace.load(args.path);
    if (place != null) pdfView.setPlace((int) place[0], place[1]);
    pdfView.open(new File(args.path));
    return wrap;
  }

  private TextView barButton (Context context, int textRes, View.OnClickListener onClick) {
    TextView t = new TextView(context);
    t.setText(Lang.getString(textRes));
    t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    t.setTextColor(Theme.getColor(ColorId.text));
    t.setPadding(Screen.dp(12f), Screen.dp(9f), Screen.dp(12f), Screen.dp(9f));
    t.setGravity(Gravity.CENTER);
    t.setOnClickListener(onClick);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(t);
    return t;
  }

  private void placeSelectionBar (@Nullable String text, float anchorTop, float anchorBottom) {
    if (text == null) {
      selectionBar.setVisibility(View.GONE);
      return;
    }
    selectionBar.setVisibility(View.VISIBLE);
    selectionBar.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
    float h = selectionBar.getMeasuredHeight(), gap = Screen.dp(12f);
    float y = anchorTop - h - gap;
    if (y < gap) y = anchorBottom + gap + Screen.dp(18f); // under the handles when there's no room above
    y = Math.max(gap, Math.min(pdfView.getHeight() - h - gap, y));
    selectionBar.setTranslationY(y);
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (pdfView != null && pdfView.hasSelection()) {
      if (commit) pdfView.clearSelection();
      return true;
    }
    if (pdfView != null && pdfView.hasPageEdits()) { // pages turned or taken out: keep them?
      if (commit) {
        showOptions(Lang.getString(R.string.Tgx101FileKeepChanges), new int[] {R.id.btn_saveFile, R.id.btn_discard}, new String[] {Lang.getString(R.string.Tgx101PdfSaveEdited), Lang.getString(R.string.Tgx101PdfUndoPages)}, (v, id) -> {
          if (id == R.id.btn_saveFile) tgx101SaveEdited();
          else if (id == R.id.btn_discard) pdfView.resetPageEdits();
          return true;
        });
      }
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  @Override
  protected boolean swipeNavigationEnabled () {
    // TGx101 (user 2026-12-06 «тут не должны работать свайпы назад, только системный жест»): the finger pans the page
    return false;
  }

  private String tgx101Name () {
    Args args = getArgumentsStrict();
    return args.title != null ? args.title : new File(args.path).getName();
  }

  private void tgx101SaveEdited () {
    UI.showToast(R.string.Tgx101PdfPicturesNote, Toast.LENGTH_LONG);
    File out = new File(Tgx101FileExport.freshFolder(), Tgx101FileExport.withSuffix(tgx101Name(), Lang.getString(R.string.Tgx101FileEditedSuffix), "pdf"));
    pdfView.exportPdf(out, files -> {
      if (files == null) {
        UI.showToast(R.string.Error, Toast.LENGTH_SHORT);
        return;
      }
      pdfView.resetPageEdits(); // saved: the original shows again, Back no longer asks
      Tgx101FileExport.offer(this, files, "application/pdf");
    });
  }

  /** TGx101 (user 2026-12-06 «если я был далеко — вышел — потом открыл файл и место сохранилось») */
  private void tgx101SavePlace () {
    float[] place = pdfView != null && !failed ? pdfView.getPlace() : null;
    if (place != null) Tgx101FilePlace.save(getArgumentsStrict().path, place[0], place[1]);
  }

  @Override
  public void onBlur () {
    super.onBlur();
    tgx101SavePlace();
  }

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    tgx101SavePlace();
  }

  @Override
  public void destroy () {
    tgx101SavePlace();
    super.destroy();
    if (pdfView != null) pdfView.close();
  }
}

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
import android.text.Layout;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import me.vkryl.android.widget.FrameLayoutFix;

/**
 * TGx101 (user 2026-12-05 01:39 «нужно делать выделение текста внутри приложения»): a text file's words, free to select —
 * the system's handles and its bar (copy, share, translate…), any piece, not only a whole line. Opened from the text
 * viewer's ⋮ or by holding a line (then it starts at that line).
 */
public final class Tgx101SelectTextController extends ViewController<Tgx101SelectTextController.Args> {
  /** longer texts would make the system's selection slow: they're cut, the viewer keeps the whole */
  private static final int MAX_CHARS = 300_000;

  public static final class Args {
    final String title, text;
    final int line;

    public Args (String title, String text, int line) {
      this.title = title;
      this.text = text;
      this.line = line;
    }
  }

  public Tgx101SelectTextController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101SelectText;
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  private DoubleHeaderView headerCell;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  protected View onCreateView (Context context) {
    Args args = getArgumentsStrict();
    headerCell = new DoubleHeaderView(context);
    headerCell.setThemedTextColor(this);
    headerCell.initWithMargin(Screen.dp(49f), true);
    headerCell.setTitle(args.title != null ? args.title : Lang.getString(R.string.SelectText));
    headerCell.setSubtitle(Lang.getString(R.string.Tgx101TextSelectHint));

    String text = args.text.length() > MAX_CHARS ? args.text.substring(0, MAX_CHARS) + "\n…" : args.text;
    ScrollView scroll = createSelectableView(context, text);
    if (args.line > 0) scrollToLine(scroll, text, args.line);

    FrameLayoutFix wrap = new FrameLayoutFix(context);
    org.thunderdog.challegram.support.ViewSupport.setThemedBackground(wrap, ColorId.filling, this);
    wrap.addView(scroll);
    return wrap;
  }

  /** (user 2026-12-06 «почему при нажатии мне открывается доп экран а не выделяет текст сразу?»): the text viewer shows
   * a text up to this long as this selectable view itself — a hold selects a word right away; longer ones keep the line list */
  public static final int INLINE_MAX_CHARS = 100_000;

  /** the text, free to select with the system's handles and bar («Копировать» first), in its own scroll */
  public static ScrollView createSelectableView (Context context, String text) {
    ScrollView scroll = new ScrollView(context);
    scroll.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    scroll.setFillViewport(true);
    TextView view = new TextView(context);
    view.setText(text);
    view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    view.setTextColor(Theme.getColor(ColorId.text));
    view.setHighlightColor(me.vkryl.core.ColorUtils.alphaColor(.28f, Theme.getColor(ColorId.textLink)));
    view.setLineSpacing(Screen.dp(2f), 1f);
    int pad = Screen.dp(16f);
    view.setPadding(pad, pad, pad, pad);
    view.setTextIsSelectable(true);
    // (Xiaomi check 2026-12-06): MIUI fills the selection bar with «Google» and a search first and «Копировать» ended in ⋮.
    // Copy goes first; the assistant's guess goes (its search stays further on)
    view.setCustomSelectionActionModeCallback(new android.view.ActionMode.Callback() {
      @Override public boolean onCreateActionMode (android.view.ActionMode mode, android.view.Menu menu) { return true; }
      @Override public boolean onPrepareActionMode (android.view.ActionMode mode, android.view.Menu menu) {
        if (android.os.Build.VERSION.SDK_INT >= 26) menu.removeItem(android.R.id.textAssist);
        android.view.MenuItem copy = menu.findItem(android.R.id.copy);
        if (copy != null && copy.getOrder() != 0) {
          CharSequence title = copy.getTitle();
          menu.removeItem(android.R.id.copy);
          menu.add(android.view.Menu.NONE, android.R.id.copy, 0, title).setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        }
        return true;
      }
      @Override public boolean onActionItemClicked (android.view.ActionMode mode, android.view.MenuItem item) { return false; }
      @Override public void onDestroyActionMode (android.view.ActionMode mode) { }
    });
    scroll.addView(view, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return scroll;
  }

  /** scrolls to the start of line {@code line} (0-based) */
  public static void scrollToLine (ScrollView scroll, String text, int line) {
    TextView view = (TextView) scroll.getChildAt(0);
    view.post(() -> {
      Layout layout = view.getLayout();
      if (layout == null) return;
      int offset = 0;
      for (int i = 0; i < line && offset >= 0 && offset < text.length(); i++) {
        int next = text.indexOf('\n', offset);
        offset = next < 0 ? -1 : next + 1;
      }
      if (offset >= 0) scroll.scrollTo(0, layout.getLineTop(layout.getLineForOffset(offset)));
    });
  }

  public static void open (ViewController<?> c, String title, String text, int line) {
    if (text == null || text.isEmpty()) return;
    Tgx101SelectTextController s = new Tgx101SelectTextController(c.context(), c.tdlib());
    s.setArguments(new Args(title, text, line));
    UI.navigateTo(s);
  }
}

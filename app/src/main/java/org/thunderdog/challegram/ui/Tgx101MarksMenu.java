/*
 * This file is a part of PlumaGram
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
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101Marks;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * TGx101 «Закладки» (user 2026-12-30): the button «down» held in a chat with bookmarks — «To the bottom» or one of them.
 * They stand as in the chat: older above, the bottom of the chat at the finger.
 */
final class Tgx101MarksMenu extends Tgx101HoldMenu {
  private static final int SHOWN = 6;

  private final MessagesController chat;
  private final List<Tgx101Marks.Mark> marks;
  private final Runnable toBottom;

  static boolean show (MessagesController c, View anchor, Runnable toBottom) {
    List<Tgx101Marks.Mark> marks = c.tgx101Marks();
    if (marks.isEmpty()) return false;
    new Tgx101MarksMenu(c, anchor, marks, toBottom);
    return true;
  }

  private Tgx101MarksMenu (MessagesController c, View anchor, List<Tgx101Marks.Mark> marks, Runnable toBottom) {
    super(c, anchor, true, null);
    this.chat = c;
    this.marks = marks;
    this.toBottom = toBottom;
    open();
  }

  @Override
  protected void mainPage () {
    if (marks.size() > SHOWN) {
      row(R.drawable.baseline_more_horiz_24, 0, Lang.getString(R.string.Tgx101MarksAll, marks.size()), false, () -> dismissThen(() -> sheet(chat)), null);
      separator();
    }
    for (Tgx101Marks.Mark mark : marks.subList(Math.max(0, marks.size() - SHOWN), marks.size())) {
      row(content(c.context(), mark, null), Settings.tgx101MenuRow(52f), () -> dismissThen(() -> chat.tgx101GoToMark(mark)));
    }
    separator();
    row(R.drawable.baseline_arrow_downward_24, 0, Lang.getString(R.string.Tgx101MarksBottom), false, () -> dismissThen(toBottom), null);
  }

  private static LinearLayout content (Context context, Tgx101Marks.Mark mark, Runnable remove) {
    LinearLayout r = new LinearLayout(context);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(Screen.dp(16f), 0, remove != null ? Screen.dp(2f) : Screen.dp(14f), 0); // the cross as far from its edge as the flag from the other
    ImageView icon = new ImageView(context);
    icon.setImageResource(Tgx101MessageMenu.outlined(R.drawable.tgx101_flag_24));
    icon.setColorFilter(Theme.getColor(ColorId.icon));
    r.addView(icon, new LinearLayout.LayoutParams(Screen.dp(20f), Screen.dp(20f)));
    LinearLayout texts = new LinearLayout(context);
    texts.setOrientation(LinearLayout.VERTICAL);
    TextView words = Tgx101SavedHomeController.text(context, 15f, Theme.textAccentColor(), false);
    Settings.tgx101MenuText(words, 15f);
    words.setText(org.thunderdog.challegram.emoji.Emoji.instance().replaceEmoji(TextUtils.isEmpty(mark.text) ? Lang.getString(R.string.Message) : mark.text));
    TextView when = Tgx101SavedHomeController.text(context, 12f, Theme.textDecentColor(), false);
    Settings.tgx101MenuText(when, 12f);
    when.setText(Lang.getMessageTimestamp(mark.date, TimeUnit.SECONDS));
    for (TextView t : new TextView[] {words, when}) {
      t.setSingleLine(true);
      t.setEllipsize(TextUtils.TruncateAt.END);
      t.setGravity(Lang.gravity());
      texts.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    tp.leftMargin = Screen.dp(14f);
    r.addView(texts, tp);
    // (user 2026-12-31 «крестик не отцентрован»): the icons stand against the letters, not against the lines with the air of the font
    android.graphics.Paint.FontMetricsInt a = words.getPaint().getFontMetricsInt(), b = when.getPaint().getFontMetricsInt();
    android.graphics.Rect cap = new android.graphics.Rect();
    words.getPaint().getTextBounds("H", 0, 1, cap);
    final int first = a.bottom - a.top, second = b.bottom - b.top;
    texts.setTranslationY((first + second) / 2f - (-a.top - cap.height() + first - b.top) / 2f);
    if (remove != null) {
      ImageView cross = new ImageView(context);
      cross.setImageResource(Tgx101MessageMenu.outlined(R.drawable.baseline_close_24));
      cross.setColorFilter(Theme.textDecentColor());
      cross.setScaleType(ImageView.ScaleType.CENTER);
      cross.setContentDescription(Lang.getString(R.string.Tgx101MarkRemove));
      Views.setClickable(cross);
      cross.setOnClickListener(v -> remove.run());
      r.addView(cross, new LinearLayout.LayoutParams(Screen.dp(48f), Screen.dp(48f)));
    }
    return r;
  }

  /** All of them, with crosses: from ⋮ of the chat and from the menu above */
  static void sheet (MessagesController c) {
    final List<Tgx101Marks.Mark> marks = c.tgx101Marks();
    if (marks.isEmpty() || c.isDestroyed()) return;
    final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    h[0] = Tgx101Sheet.show(c, null, body -> {
      body.addView(Tgx101Sheet.title(c.context(), Lang.getString(R.string.Tgx101Marks)));
      for (int i = marks.size() - 1; i >= 0; i--) { // the newest first: the list opens at its top
        final Tgx101Marks.Mark mark = marks.get(i);
        final LinearLayout[] row = new LinearLayout[1];
        row[0] = content(c.context(), mark, () -> {
          Tgx101Marks.remove(c.tdlib(), c.getChatId(), mark.messageId);
          marks.remove(mark);
          body.removeView(row[0]);
          if (marks.isEmpty()) h[0].dismiss();
        });
        row[0].setMinimumHeight(Screen.dp(56f));
        Views.setClickable(row[0]);
        org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row[0]);
        row[0].setOnClickListener(v -> {
          h[0].dismiss();
          UI.post(() -> c.tgx101GoToMark(mark), 180);
        });
        body.addView(row[0], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      }
    });
  }
}

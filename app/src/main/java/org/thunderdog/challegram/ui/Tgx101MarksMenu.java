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
import android.widget.FrameLayout;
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
import org.thunderdog.challegram.tool.Strings;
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
    r.setPadding(Screen.dp(remove != null ? 18f : 16f), 0, Screen.dp(remove != null ? 6f : 14f), 0); // the cross stands under the end of the title's line
    if (remove == null) { // in the card the flag is by its title
      ImageView icon = new ImageView(context);
      icon.setImageResource(Tgx101MessageMenu.outlined(R.drawable.tgx101_flag_24));
      icon.setColorFilter(Theme.getColor(ColorId.icon));
      r.addView(icon, new LinearLayout.LayoutParams(Screen.dp(20f), Screen.dp(20f)));
    }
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
    tp.leftMargin = remove == null ? Screen.dp(14f) : 0;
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
    Tgx101ChoiceDrop.list(c, R.drawable.tgx101_flag_24, Lang.getString(R.string.Tgx101Marks), (rows, count, close) -> {
      count.setText(Strings.buildCounter(marks.size()));
      for (int i = marks.size() - 1; i >= 0; i--) { // the newest first: the list opens at its top
        final Tgx101Marks.Mark mark = marks.get(i);
        final FrameLayout holder = new FrameLayout(c.context()); // the row with the line over it, folds as one
        final LinearLayout row = content(c.context(), mark, () -> {
          if (!marks.remove(mark)) return;
          Tgx101Marks.remove(c.tdlib(), c.getChatId(), mark.messageId);
          if (marks.isEmpty()) {
            close.run();
            return;
          }
          count.setText(Strings.buildCounter(marks.size()));
          fold(rows, holder);
        });
        row.setMinimumHeight(Settings.tgx101MenuRow(58f));
        Views.setClickable(row);
        org.thunderdog.challegram.support.Tgx101PressBubble.set(row);
        row.setOnClickListener(v -> {
          close.run();
          UI.post(() -> { if (!c.isDestroyed()) c.tgx101GoToMark(mark); }, 180);
        });
        holder.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (rows.getChildCount() > 0) holder.addView(line(c.context()));
        rows.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      }
    });
  }

  private static View line (Context context) {
    View line = new View(context);
    line.setBackgroundColor(Theme.separatorColor());
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)), Gravity.TOP);
    lp.leftMargin = lp.rightMargin = Screen.dp(18f);
    line.setLayoutParams(lp);
    return line;
  }

  /** the row taken away closes up, the rest move to its place */
  private static void fold (LinearLayout rows, FrameLayout holder) {
    if (rows.getChildAt(0) == holder && rows.getChildCount() > 1) { // the next one is the first now: no line over it
      FrameLayout next = (FrameLayout) rows.getChildAt(1);
      if (next.getChildCount() > 1) next.getChildAt(1).setVisibility(View.INVISIBLE);
    }
    final int height = holder.getHeight();
    for (int i = 0; i < ((ViewGroup) holder.getChildAt(0)).getChildCount(); i++) ((ViewGroup) holder.getChildAt(0)).getChildAt(i).setEnabled(false);
    holder.getChildAt(0).setEnabled(false);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(1f, 0f);
    a.setDuration(org.thunderdog.challegram.widget.PopupLayout.TGX101_MENU_OUT_MS);
    a.setInterpolator(org.thunderdog.challegram.widget.PopupLayout.TGX101_DIM_CURVE);
    a.addUpdateListener(v -> {
      final float left = (float) v.getAnimatedValue();
      holder.setAlpha(Math.max(0f, left * 2f - 1f));
      holder.getLayoutParams().height = Math.round(height * left);
      holder.requestLayout();
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        rows.removeView(holder);
      }
    });
    a.start();
  }
}

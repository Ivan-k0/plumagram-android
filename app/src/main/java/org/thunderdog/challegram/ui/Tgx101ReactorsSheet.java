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
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.AvatarView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * TGx101 (user 2026-11-28 20:24, photo of the old window «Нужно дорабатывать менюшку. Сделай более современно»; mockup
 * claude.ai/artifact/81oxSTwSaoB9j2LX4AwaTW, variant А chosen 2026-11-29): who reacted — a card over the chat: «Reactions
 * · N» and a cross, chips «All N / ❤️ 2 / 🔥 1…», rows of an avatar, the name, when, and the reaction on the right. A tap
 * on a person opens their profile.
 */
final class Tgx101ReactorsSheet {
  private Tgx101ReactorsSheet () { }

  private static final int PAGE = 50;

  /**
   * (user 2026-11-29 «посмотри, как открывается, как переключается между реакциями — пока всё выглядит плохо»; recording
   * 08:14: the card came up empty — the title and chips — and a moment later jumped up as the rows arrived; each chip gave
   * the card its own height, the chips moved from under the finger): the first page is asked first and the card opens
   * with it, whole; the rows' place has one height for every chip (all the reactions', up to six rows, then it scrolls)
   */
  static void show (ViewController<?> c, TGMessage message, @Nullable TdApi.ReactionType start) {
    TdApi.ReactionType first = null;
    TdApi.MessageReaction[] kinds = message.getMessage().interactionInfo != null && message.getMessage().interactionInfo.reactions != null
      ? message.getMessage().interactionInfo.reactions.reactions : new TdApi.MessageReaction[0];
    if (start != null) for (TdApi.MessageReaction r : kinds) if (sameType(r.type, start)) first = r.type;
    final TdApi.ReactionType firstType = first;
    c.tdlib().client().send(new TdApi.GetMessageAddedReactions(message.getChatId(), message.getSmallestId(), firstType, "", PAGE), result -> UI.post(() -> {
      if (c.isDestroyed()) return;
      if (result.getConstructor() != TdApi.AddedReactions.CONSTRUCTOR) {
        org.thunderdog.challegram.Tgx101Diag.mark("reactors: list not given — " + result);
        UI.showError(result);
        return;
      }
      open(c, message, firstType, (TdApi.AddedReactions) result);
    }));
  }

  private static final float ROW_DP = 58f;
  private static final int MAX_ROWS = 6;

  private static void open (ViewController<?> c, TGMessage message, @Nullable TdApi.ReactionType start, TdApi.AddedReactions firstPage) {
    Context context = c.context();
    Tdlib tdlib = c.tdlib();
    TdApi.MessageReaction[] reactions = message.getMessage().interactionInfo != null && message.getMessage().interactionInfo.reactions != null
      ? message.getMessage().interactionInfo.reactions.reactions : new TdApi.MessageReaction[0];
    int total = 0;
    for (TdApi.MessageReaction r : reactions) total += r.totalCount;
    final int totalCount = total;
    org.thunderdog.challegram.Tgx101Diag.mark("reactors: card for " + message.getMessage().chatId + "/" + message.getSmallestId() + ", " + reactions.length + " kinds, " + totalCount + " in all");

    Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    h[0] = Tgx101Sheet.show(c, null, body -> {
      // «Reactions · N» and a cross
      LinearLayout head = new LinearLayout(context);
      head.setOrientation(LinearLayout.HORIZONTAL);
      head.setGravity(Gravity.CENTER_VERTICAL);
      head.setPadding(Screen.dp(20f), 0, Screen.dp(8f), 0);
      TextView title = text(context, 18f, Theme.getColor(ColorId.text), true);
      title.setText(TextUtils.concat(Lang.getString(R.string.Tgx101ReactorsTitle), colored(" · " + totalCount, Theme.getColor(ColorId.textLight))));
      head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      ImageView close = new ImageView(context);
      close.setImageResource(Tgx101MessageMenu.outlined(R.drawable.baseline_close_24));
      close.setColorFilter(Theme.getColor(ColorId.icon));
      close.setScaleType(ImageView.ScaleType.CENTER);
      close.setContentDescription(Lang.getString(R.string.Tgx101ReactorsClose));
      Views.setClickable(close);
      org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(close, Screen.dp(22f), c);
      close.setOnClickListener(v -> h[0].dismiss());
      head.addView(close, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
      body.addView(head);

      // the rows, filled per chip, in a place of one height for every chip
      LinearLayout rows = new LinearLayout(context);
      rows.setOrientation(LinearLayout.VERTICAL);
      rows.setPadding(0, Screen.dp(6f), 0, Screen.dp(4f));
      android.widget.ScrollView rowsScroll = new android.widget.ScrollView(context);
      rowsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
      rowsScroll.setVerticalScrollBarEnabled(false);
      rowsScroll.addView(rows, new android.widget.ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      int places = Math.max(1, Math.min(MAX_ROWS, Math.max(totalCount, firstPage.totalCount)));
      final int rowsHeight = Screen.dp(ROW_DP) * places + Screen.dp(10f) + (totalCount > MAX_ROWS ? Screen.dp(ROW_DP) / 2 : 0); // a half row peeks: there is more

      // chips: «All N», then each reaction with its count
      HorizontalScrollView chipScroll = new HorizontalScrollView(context);
      chipScroll.setHorizontalScrollBarEnabled(false);
      chipScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
      LinearLayout chips = new LinearLayout(context);
      chips.setOrientation(LinearLayout.HORIZONTAL);
      chips.setPadding(Screen.dp(12f), Screen.dp(4f), Screen.dp(12f), Screen.dp(8f));
      chipScroll.addView(chips);
      final List<View> chipViews = new ArrayList<>();
      final List<TextView> chipLabels = new ArrayList<>();
      final List<TdApi.ReactionType> chipTypes = new ArrayList<>();
      chipTypes.add(null);
      for (TdApi.MessageReaction r : reactions) chipTypes.add(r.type);
      final Runnable[] select = new Runnable[1];
      for (int i = 0; i < chipTypes.size(); i++) {
        TdApi.ReactionType type = chipTypes.get(i);
        // (user 2026-11-29: «капли не подходят», mockup variant 3 «реакции крупно»): a tile — the reaction large (a custom or
        // premium emoji as its own picture), the count small under it; «All» as a word; the picked one a soft accent square
        LinearLayout chip = new LinearLayout(context);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        if (type != null) {
          chip.addView(reactionIcon(c, tdlib, type, 24f), new LinearLayout.LayoutParams(Screen.dp(30f), Screen.dp(30f)));
        } else {
          TextView all = text(context, 15f, Theme.getColor(ColorId.text), true);
          all.setText(Lang.getString(R.string.Tgx101ReactorsAll));
          all.setGravity(Gravity.CENTER);
          chip.addView(all, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(30f)));
          chipLabels.add(all);
        }
        TextView label = text(context, 12f, Theme.getColor(ColorId.textLight), false);
        label.setText(String.valueOf(type == null ? totalCount : reactions[i - 1].totalCount));
        label.setGravity(Gravity.CENTER);
        chip.addView(label);
        if (type != null) chipLabels.add(label);
        chip.setTag(label);
        Views.setClickable(chip);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(Screen.dp(64f), Screen.dp(58f));
        cp.rightMargin = Screen.dp(4f);
        chips.addView(chip, cp);
        chipViews.add(chip);
        final int index = i;
        chip.setOnClickListener(v -> {
          if (chip.isSelected()) return;
          paintChips(chipViews, chipLabels, index);
          rowsScroll.scrollTo(0, 0);
          load(c, tdlib, message, chipTypes.get(index), rows, "", h);
        });
      }
      body.addView(chipScroll);

      View line = new View(context);
      line.setBackgroundColor(Theme.separatorColor());
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)));
      lp.leftMargin = lp.rightMargin = Screen.dp(16f);
      body.addView(line, lp);
      body.addView(rowsScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowsHeight));

      int first = 0;
      if (start != null) {
        for (int i = 1; i < chipTypes.size(); i++) if (sameType(chipTypes.get(i), start)) first = i;
      }
      paintChips(chipViews, chipLabels, first);
      fill(c, tdlib, message, chipTypes.get(first), rows, firstPage, false, h); // the card opens with its rows
      if (first > 0) {
        final int scrollTo = first;
        chipScroll.post(() -> chipScroll.smoothScrollTo(Math.max(0, chipViews.get(scrollTo).getLeft() - Screen.dp(16f)), 0));
      }
    });
  }

  /** a page of who reacted (with {@code type}, or all); the first page replaces the rows, fading from the old ones */
  private static void load (ViewController<?> c, Tdlib tdlib, TGMessage message, @Nullable TdApi.ReactionType type, LinearLayout rows, String offset, Tgx101Sheet.Handle[] h) {
    final Object token = new Object();
    if (offset.isEmpty()) {
      rows.setTag(token);
      rows.animate().cancel();
      rows.animate().alpha(0f).setDuration(90).start(); // the old ones go while the new are asked
    }
    final Object current = rows.getTag();
    tdlib.client().send(new TdApi.GetMessageAddedReactions(message.getChatId(), message.getSmallestId(), type, offset, PAGE), result -> UI.post(() -> {
      if (rows.getTag() != current || c.isDestroyed()) return; // another chip was picked meanwhile
      if (result.getConstructor() != TdApi.AddedReactions.CONSTRUCTOR) {
        org.thunderdog.challegram.Tgx101Diag.mark("reactors: list not given — " + result);
        rows.animate().alpha(1f).setDuration(120).start();
        return;
      }
      fill(c, tdlib, message, type, rows, (TdApi.AddedReactions) result, !offset.isEmpty(), h);
    }));
  }

  private static void fill (ViewController<?> c, Tdlib tdlib, TGMessage message, @Nullable TdApi.ReactionType type, LinearLayout rows, TdApi.AddedReactions added, boolean append, Tgx101Sheet.Handle[] h) {
    if (!append) rows.removeAllViews();
    else if (rows.getChildCount() > 0) rows.removeViewAt(rows.getChildCount() - 1); // «Show more»
    for (TdApi.AddedReaction r : added.reactions) rows.addView(row(c, tdlib, r, h));
    if (!added.nextOffset.isEmpty()) {
      TextView more = text(c.context(), 15f, Theme.getColor(ColorId.textLink), false);
      more.setText(Lang.getString(R.string.Tgx101ReactorsShowMore));
      more.setGravity(Gravity.CENTER);
      Views.setClickable(more);
      more.setOnClickListener(v -> load(c, tdlib, message, type, rows, added.nextOffset, h));
      rows.addView(more, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f)));
    }
    if (!append) {
      rows.animate().cancel();
      rows.animate().alpha(1f).setDuration(140).start();
    }
  }

  private static View row (ViewController<?> c, Tdlib tdlib, TdApi.AddedReaction r, Tgx101Sheet.Handle[] h) {
    Context context = c.context();
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(20f), Screen.dp(8f), Screen.dp(20f), Screen.dp(8f));
    Views.setClickable(row);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);

    AvatarView avatar = new AvatarView(context);
    avatar.setMessageSender(tdlib, r.senderId);
    row.addView(avatar, new LinearLayout.LayoutParams(Screen.dp(42f), Screen.dp(42f)));

    LinearLayout words = new LinearLayout(context);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView name = text(context, 16f, Theme.getColor(ColorId.text), true);
    name.setText(tdlib.senderName(r.senderId));
    name.setSingleLine(true);
    name.setEllipsize(TextUtils.TruncateAt.END);
    words.addView(name);
    TextView when = text(context, 13f, Theme.getColor(ColorId.textLight), false);
    when.setText(Lang.getRelativeTimestamp(r.date, TimeUnit.SECONDS));
    when.setSingleLine(true);
    words.addView(when);
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    wp.leftMargin = Screen.dp(14f);
    wp.rightMargin = Screen.dp(10f);
    row.addView(words, wp);

    row.addView(reactionIcon(c, tdlib, r.type, 24f), new LinearLayout.LayoutParams(Screen.dp(30f), Screen.dp(30f)));

    row.setOnClickListener(v -> {
      h[0].dismiss();
      tdlib.ui().openSenderProfile(c, r.senderId, new TdlibUi.UrlOpenParameters());
    });
    return row;
  }

  private static void paintChips (List<View> chips, List<TextView> labels, int selected) {
    for (int i = 0; i < chips.size(); i++) {
      boolean on = i == selected;
      int accent = Theme.getColor(ColorId.textLink);
      if (on) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Screen.dp(14f));
        bg.setColor(me.vkryl.core.ColorUtils.alphaColor(.14f, accent));
        chips.get(i).setBackground(bg);
      } else {
        chips.get(i).setBackground(null);
      }
      chips.get(i).setSelected(on);
      // «All» and every count turn the accent when picked
      if (i == 0) labels.get(0).setTextColor(on ? accent : Theme.getColor(ColorId.text));
      Object count = chips.get(i).getTag();
      if (count instanceof TextView) ((TextView) count).setTextColor(on ? accent : Theme.getColor(ColorId.textLight));
    }
  }

  /** the reaction itself: an emoji as text; a custom (premium) emoji as its own picture; a paid one ⭐ */
  private static View reactionIcon (ViewController<?> c, Tdlib tdlib, TdApi.ReactionType type, float emojiSp) {
    Context context = c.context();
    if (!(type instanceof TdApi.ReactionTypeCustomEmoji)) {
      TextView t = text(context, emojiSp, Theme.getColor(ColorId.text), false);
      t.setText(emojiOf(type));
      t.setGravity(Gravity.CENTER);
      return t;
    }
    org.thunderdog.challegram.component.sticker.StickerSmallView v = new org.thunderdog.challegram.component.sticker.StickerSmallView(context, 0) {
      @Override
      public boolean onTouchEvent (android.view.MotionEvent e) {
        return false; // only a picture: the chip / row takes the touch (no sticker preview)
      }
    };
    v.init(tdlib);
    v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override
      public void onViewAttachedToWindow (View view) {
        v.attach();
      }

      @Override
      public void onViewDetachedFromWindow (View view) {
        v.detach();
      }
    });
    // the custom emoji's own sticker at full size (a reaction's «center» sticker is drawn at half its size, for the
    // flight over the screen); TDLib has it cached, so it comes at once
    long id = ((TdApi.ReactionTypeCustomEmoji) type).customEmojiId;
    tdlib.client().send(new TdApi.GetCustomEmojiStickers(new long[] {id}), result -> UI.post(() -> {
      if (result.getConstructor() != TdApi.Stickers.CONSTRUCTOR || ((TdApi.Stickers) result).stickers.length == 0) return;
      TdApi.Sticker sticker = ((TdApi.Stickers) result).stickers[0];
      v.setSticker(new org.thunderdog.challegram.component.sticker.TGStickerObj(tdlib, sticker, null, sticker.fullType).setReactionType(type));
    }));
    return v;
  }

  /** a reaction as text: its emoji; a custom one ✨, a paid one ⭐ */
  private static String emojiOf (TdApi.ReactionType type) {
    if (type instanceof TdApi.ReactionTypeEmoji) return ((TdApi.ReactionTypeEmoji) type).emoji;
    if (type instanceof TdApi.ReactionTypePaid) return "⭐";
    return "✨";
  }

  private static boolean sameType (TdApi.ReactionType a, TdApi.ReactionType b) {
    if (a == null || b == null || a.getConstructor() != b.getConstructor()) return false;
    if (a instanceof TdApi.ReactionTypeEmoji) return ((TdApi.ReactionTypeEmoji) a).emoji.equals(((TdApi.ReactionTypeEmoji) b).emoji);
    if (a instanceof TdApi.ReactionTypeCustomEmoji) return ((TdApi.ReactionTypeCustomEmoji) a).customEmojiId == ((TdApi.ReactionTypeCustomEmoji) b).customEmojiId;
    return true;
  }

  private static CharSequence colored (String s, int color) {
    android.text.SpannableString span = new android.text.SpannableString(s);
    span.setSpan(new android.text.style.ForegroundColorSpan(color), 0, s.length(), 0);
    span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.NORMAL), 0, s.length(), 0);
    return span;
  }

  private static TextView text (Context context, float sp, int color, boolean medium) {
    TextView t = new TextView(context);
    t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sp);
    t.setTextColor(color);
    t.setTypeface(medium ? org.thunderdog.challegram.tool.Fonts.getRobotoMedium() : org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    return t;
  }
}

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
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101Birthdays;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.AvatarView;
import org.thunderdog.challegram.widget.EmojiTextView;

import java.util.List;

/** TGx101 (user 2026-11-19, mockup «Дни рождения»): the bar over the chats, the window with the people and the way to a gift or the chat */
final class Tgx101BirthdayBar extends LinearLayout {
  static final float HEIGHT_DP = 54f;

  private final ViewController<?> controller;
  private final Tdlib tdlib;
  private final Runnable follow;
  private final LinearLayout avatars;
  private final EmojiTextView title;
  private final TextView subtitle;
  private final ImageView close;
  private final android.view.ViewTreeObserver.OnPreDrawListener preDraw;

  /** @param follow puts the bar where the list is, before every frame */
  Tgx101BirthdayBar (ViewController<?> controller, Runnable follow, Runnable onClose) {
    super(controller.context());
    this.controller = controller;
    this.tdlib = controller.tdlib();
    this.follow = follow;
    this.preDraw = () -> {
      this.follow.run();
      return true;
    };
    Context context = controller.context();
    setOrientation(HORIZONTAL);
    setGravity(Gravity.CENTER_VERTICAL);
    setPadding(Screen.dp(12f), 0, 0, 0);
    avatars = new LinearLayout(context);
    addView(avatars, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(32f)));
    LinearLayout texts = new LinearLayout(context);
    texts.setOrientation(VERTICAL);
    title = new EmojiTextView(context);
    text(title, 15f, true);
    subtitle = new TextView(context);
    text(subtitle, 13f, false);
    texts.addView(title);
    texts.addView(subtitle);
    LayoutParams lp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    lp.leftMargin = Screen.dp(10f);
    addView(texts, lp);
    close = new ImageView(context);
    close.setScaleType(ImageView.ScaleType.CENTER);
    close.setImageResource(R.drawable.baseline_close_18);
    close.setContentDescription(Lang.getString(R.string.Tgx101BirdCloseOne));
    Views.setClickable(close);
    close.setOnClickListener(v -> onClose.run());
    addView(close, new LayoutParams(Screen.dp(48f), ViewGroup.LayoutParams.MATCH_PARENT));
    Views.setClickable(this);
    setOnClickListener(v -> open());
    updateColors();
  }

  private static void text (TextView view, float size, boolean bold) {
    view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
    view.setTypeface(bold ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
    view.setSingleLine(true);
    view.setEllipsize(TextUtils.TruncateAt.END);
  }

  void updateColors () {
    setBackgroundColor(Tgx101Birthdays.softColor());
    title.setTextColor(Theme.textAccentColor());
    subtitle.setTextColor(Theme.textDecentColor());
    close.setColorFilter(Theme.iconColor());
  }

  private String shown = "";

  void bind (List<TdApi.CloseBirthdayUser> today) {
    List<TdApi.CloseBirthdayUser> tomorrow = Tgx101Birthdays.on(tdlib, 1);
    title.setText(Tgx101Birthdays.CAKE + " " + Lang.getString(R.string.Tgx101BirthdayBar, names(today)));
    subtitle.setText(tomorrow.isEmpty() ? Lang.getString(R.string.Tgx101BirthdayTap) : Lang.getString(R.string.Tgx101BirthdayTomorrow, names(tomorrow)));
    StringBuilder ids = new StringBuilder();
    for (TdApi.CloseBirthdayUser user : today) ids.append(user.userId).append(',');
    if (shown.contentEquals(ids)) return;
    shown = ids.toString();
    clearAvatars();
    int count = Math.min(3, today.size());
    for (int i = 0; i < count; i++) {
      LayoutParams lp = new LayoutParams(Screen.dp(32f), Screen.dp(32f));
      if (i > 0) lp.leftMargin = -Screen.dp(9f);
      avatars.addView(avatar(getContext(), tdlib, today.get(i).userId, 13f), lp);
    }
  }

  private String names (List<TdApi.CloseBirthdayUser> users) {
    StringBuilder b = new StringBuilder(tdlib.cache().userFirstName(users.get(0).userId));
    if (users.size() > 1) b.append(", ").append(tdlib.cache().userFirstName(users.get(1).userId));
    if (users.size() > 2) b.append(" +").append(users.size() - 2);
    return b.toString();
  }

  private static AvatarView avatar (Context context, Tdlib tdlib, long userId, float letters) {
    AvatarView view = new AvatarView(context);
    view.setLettersSizeDp(letters);
    view.setUser(tdlib, userId, false);
    return view;
  }

  private void clearAvatars () {
    for (int i = 0; i < avatars.getChildCount(); i++) ((AvatarView) avatars.getChildAt(i)).performDestroy();
    avatars.removeAllViews();
  }

  void destroy () {
    clearAvatars();
    shown = "";
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    getViewTreeObserver().addOnPreDrawListener(preDraw);
  }

  @Override
  protected void onDetachedFromWindow () {
    getViewTreeObserver().removeOnPreDrawListener(preDraw);
    super.onDetachedFromWindow();
  }

  /** as in the reference: one person — the gift at once, several — the window with everyone */
  private void open () {
    List<TdApi.CloseBirthdayUser> today = Tgx101Birthdays.on(tdlib, 0);
    if (today.isEmpty()) return;
    long userId = today.get(0).userId;
    if (today.size() > 1) showPeople(controller);
    else if (Tgx101Birthdays.takesPremium(tdlib.cache().userFull(userId))) Tgx101PremiumController.showGiftOptions(controller, userId);
    else greet(controller, userId); // takes no Premium — can still be congratulated
  }

  static void gift (ViewController<?> c, long userId) {
    if (Tgx101Birthdays.takesPremium(c.tdlib().cache().userFull(userId))) {
      Tgx101PremiumController.showGiftOptions(c, userId);
    } else {
      UI.showToast(R.string.Tgx101BirthdayNoGifts, Toast.LENGTH_SHORT);
    }
  }

  static void greet (ViewController<?> c, long userId) {
    Tgx101Birthdays.greetUserId = userId;
    c.tdlib().ui().openPrivateChat(c, userId, new TdlibUi.ChatOpenParameters().keepStack());
  }

  private static void showPeople (ViewController<?> c) {
    Context context = c.context();
    Tdlib tdlib = c.tdlib();
    java.util.ArrayList<AvatarView> views = new java.util.ArrayList<>();
    Tgx101Sheet.Handle[] sheet = new Tgx101Sheet.Handle[1];
    sheet[0] = Tgx101Sheet.show(c, () -> {
      for (AvatarView view : views) view.performDestroy();
    }, body -> {
      body.addView(Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101Birthdays)));
      LinearLayout list = new LinearLayout(context);
      list.setOrientation(VERTICAL);
      int[] offsets = {0, 1, -1}, names = {R.string.Today, R.string.Tomorrow, R.string.Yesterday};
      for (int i = 0; i < offsets.length; i++) {
        List<TdApi.CloseBirthdayUser> users = Tgx101Birthdays.on(tdlib, offsets[i]);
        if (users.isEmpty()) continue;
        TextView section = new TextView(context);
        text(section, 13f, true);
        section.setText(Lang.getString(names[i]));
        section.setTextColor(Theme.getColor(ColorId.textLink));
        section.setPadding(Screen.dp(20f), Screen.dp(8f), Screen.dp(20f), Screen.dp(2f));
        list.addView(section);
        for (TdApi.CloseBirthdayUser user : users) {
          AvatarView avatar = avatar(context, tdlib, user.userId, 15f);
          views.add(avatar);
          list.addView(person(c, user, offsets[i], avatar, () -> sheet[0].dismiss()));
        }
      }
      android.widget.ScrollView scroll = new android.widget.ScrollView(context); // many people, a phone on its side
      scroll.setVerticalScrollBarEnabled(false);
      scroll.addView(list);
      body.addView(scroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    });
  }

  private static View person (ViewController<?> c, TdApi.CloseBirthdayUser user, int offset, AvatarView avatar, Runnable dismiss) {
    Context context = c.context();
    LinearLayout row = new LinearLayout(context);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(20f), Screen.dp(6f), Screen.dp(12f), Screen.dp(6f));
    row.addView(avatar, new LayoutParams(Screen.dp(40f), Screen.dp(40f)));
    LinearLayout texts = new LinearLayout(context);
    texts.setOrientation(VERTICAL);
    EmojiTextView name = new EmojiTextView(context);
    text(name, 16f, false);
    name.setText(c.tdlib().cache().userName(user.userId));
    name.setTextColor(Theme.textAccentColor());
    TextView date = new TextView(context);
    text(date, 13f, false);
    int age = offset == 0 ? Tgx101Birthdays.age(user.birthdate) : 0;
    date.setText(age > 0 ? Lang.plural(R.string.age, age) : Lang.getBirthdate(new TdApi.Birthdate(user.birthdate.day, user.birthdate.month, 0), false, false));
    date.setTextColor(Theme.textDecentColor());
    texts.addView(name);
    texts.addView(date);
    LayoutParams lp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    lp.leftMargin = Screen.dp(12f);
    lp.rightMargin = Screen.dp(8f);
    row.addView(texts, lp);
    if (offset <= 0) {
      row.addView(button(context, Lang.getString(R.string.Tgx101BirthdayGreet), true, v -> {
        dismiss.run();
        greet(c, user.userId);
      }));
    }
    View.OnClickListener gift = v -> {
      dismiss.run();
      gift(c, user.userId);
    };
    TextView present = button(context, "\uD83C\uDF81", false, gift);
    present.setContentDescription(Lang.getString(R.string.Tgx101BirthdayGift));
    row.addView(present);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);
    Views.setClickable(row);
    row.setOnClickListener(gift);
    return row;
  }

  /** a rounded button of the mockup; at least 40 dp to press */
  static TextView button (Context context, String text, boolean primary, View.OnClickListener click) {
    EmojiTextView view = new EmojiTextView(context);
    text(view, 14f, true);
    view.setText(text);
    view.setGravity(Gravity.CENTER);
    int accent = Theme.getColor(ColorId.fillingPositive);
    view.setTextColor(primary ? Theme.getColor(ColorId.fillingPositiveContent) : Theme.getColor(ColorId.textLink));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(primary ? accent : me.vkryl.core.ColorUtils.alphaColor(.14f, accent));
    bg.setCornerRadius(Screen.dp(20f));
    view.setBackgroundDrawable(bg);
    view.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    Views.setClickable(view);
    view.setOnClickListener(click);
    LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(40f));
    lp.leftMargin = Screen.dp(6f);
    view.setLayoutParams(lp);
    return view;
  }

  /** the two buttons under the pink row of a profile */
  static View profileButtons (ViewController<?> c, me.vkryl.core.lambda.Future<Long> userId) {
    Context context = c.context();
    LinearLayout row = new LinearLayout(context);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(10f), 0, Screen.dp(16f), 0);
    org.thunderdog.challegram.support.ViewSupport.setThemedBackground(row, ColorId.filling, c);
    for (int i = 0; i < 2; i++) {
      boolean greet = i == 0;
      TextView button = button(context, greet ? Lang.getString(R.string.Tgx101BirthdayGreet) : "\uD83C\uDF81  " + Lang.getString(R.string.Tgx101BirthdayGift), greet, v -> {
        if (greet) greet(c, userId.getValue()); else gift(c, userId.getValue());
      });
      LayoutParams lp = new LayoutParams(0, Screen.dp(40f), 1f);
      lp.leftMargin = Screen.dp(6f);
      row.addView(button, lp);
    }
    row.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(BUTTONS_DP)));
    return row;
  }

  static final float BUTTONS_DP = 60f;

  /** The card over the message field: four emoji, each goes with one tap. It goes by itself, as the reference's hint does */
  static class Card extends LinearLayout {
    private static final long SHOW_MS = 8000;
    final long userId;
    private final boolean stays;
    private boolean hiding;
    private final Runnable hide = this::hide;

    Card (Context context, String name, long userId, boolean low, boolean stays, me.vkryl.core.lambda.RunnableData<String> send) {
      super(context);
      this.userId = userId;
      this.stays = stays;
      setOrientation(VERTICAL);
      setGravity(Gravity.CENTER_HORIZONTAL);
      setPadding(Screen.dp(16f), Screen.dp(12f), Screen.dp(16f), Screen.dp(14f));
      setClickable(true); // a tap between the emoji doesn't go through to the messages
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(Theme.tgx101WindowColor());
      bg.setStroke(Math.max(1, Screen.dp(.5f)), Theme.tgx101WindowEdge(Theme.isDark()));
      bg.setCornerRadius(Screen.dp(16f));
      setBackgroundDrawable(bg);
      if (!low) addView(emoji(context, Tgx101Birthdays.CAKE, 34f));
      EmojiTextView title = new EmojiTextView(context);
      text(title, 15f, true);
      title.setText(Lang.getString(R.string.Tgx101BirthdayToday, name));
      title.setTextColor(Theme.textAccentColor());
      title.setSingleLine(false); // a long name goes on
      title.setMaxLines(2);
      title.setGravity(Gravity.CENTER);
      title.setPadding(0, Screen.dp(4f), 0, 0);
      addView(title, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      TextView hint = new TextView(context);
      text(hint, 13f, false);
      hint.setSingleLine(false);
      hint.setMaxLines(2);
      hint.setGravity(Gravity.CENTER);
      hint.setText(Lang.getString(R.string.Tgx101BirthdayCardHint));
      hint.setTextColor(Theme.textDecentColor());
      addView(hint, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      LinearLayout row = new LinearLayout(context);
      row.setPadding(0, Screen.dp(8f), 0, 0);
      for (String emoji : new String[] {"\uD83C\uDF89", Tgx101Birthdays.CAKE, "\uD83E\uDD73", "\uD83C\uDF81"}) {
        View view = emoji(context, emoji, 26f);
        GradientDrawable cell = new GradientDrawable();
        cell.setColor(Tgx101Birthdays.softColor());
        cell.setCornerRadius(Screen.dp(12f));
        view.setBackgroundDrawable(cell);
        Views.setClickable(view);
        view.setOnClickListener(v -> {
          if (hiding) return; // a second tap on its way out would send one more
          hide();
          send.runWithData(emoji);
        });
        LayoutParams lp = new LayoutParams(Screen.dp(48f), Screen.dp(48f));
        lp.leftMargin = lp.rightMargin = Screen.dp(4f);
        row.addView(view, lp);
      }
      addView(row, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      setAlpha(0f);
      animate().alpha(1f).setDuration(180);
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      if (!stays && !hiding) postDelayed(hide, SHOW_MS);
    }

    private static EmojiTextView emoji (Context context, String emoji, float size) {
      EmojiTextView view = new EmojiTextView(context);
      view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
      view.setText(emoji);
      view.setTextColor(Theme.textAccentColor());
      view.setGravity(Gravity.CENTER);
      return view;
    }

    void hide () {
      if (hiding) return;
      hiding = true;
      removeCallbacks(hide);
      animate().alpha(0f).setDuration(140).withEndAction(this::remove);
    }

    void remove () {
      hiding = true;
      removeCallbacks(hide);
      ViewGroup parent = (ViewGroup) getParent();
      if (parent != null) parent.removeView(this);
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      removeCallbacks(hide);
    }
  }
}

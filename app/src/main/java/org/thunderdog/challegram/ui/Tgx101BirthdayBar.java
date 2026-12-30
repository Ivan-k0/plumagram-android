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
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.SweepGradient;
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
/* (user 2026-12-29 «почему плашка красная», variant А): a calm tone of the theme; with «the pinned and the player in the
 * header's colour» — the header's own colour between two quiet lines */
final class Tgx101BirthdayBar extends LinearLayout {
  static final float HEIGHT_DP = 62f;

  private final ViewController<?> controller;
  private final Tdlib tdlib;
  private final Runnable follow;
  private final Ring avatars;
  private final EmojiTextView title;
  private final TextView subtitle;
  private final Tgx101LiveSticker present;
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
    setWillNotDraw(false);
    avatars = new Ring(context);
    addView(avatars, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(46f)));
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
    present = new Tgx101LiveSticker(context);
    addView(present, new LayoutParams(Screen.dp(34f), Screen.dp(34f)));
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
    int list = Theme.fillingColor(), header = Theme.getColor(ColorId.headerBackground);
    oneColor = org.thunderdog.challegram.unsorted.Settings.instance().tgx101PinnedHeader() || list == header; // as the player's bar and the pinned one
    int text = oneColor ? Theme.headerTextColor() : Theme.textAccentColor(); // a light theme's header is dark
    line.setColor(me.vkryl.core.ColorUtils.alphaColor(.12f, text));
    setBackgroundColor(oneColor ? header : me.vkryl.core.ColorUtils.compositeColor(list, me.vkryl.core.ColorUtils.alphaColor(.06f, Theme.textAccentColor())));
    title.setTextColor(text);
    int second = oneColor ? me.vkryl.core.ColorUtils.alphaColor(.7f, text) : Theme.textDecentColor();
    subtitle.setTextColor(second);
    close.setColorFilter(oneColor ? second : Theme.iconColor());
  }

  private boolean oneColor;
  private final Paint line = new Paint();

  @Override
  protected void onDraw (Canvas c) {
    super.onDraw(c);
    if (!oneColor) return;
    int thick = Math.max(1, Screen.dp(.5f));
    c.drawRect(0, 0, getWidth(), thick, line);
    c.drawRect(0, getHeight() - thick, getWidth(), getHeight(), line);
  }

  /** the festive ring around one person's avatar: turns once when it comes, then stands still */
  private static final class Ring extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF oval = new android.graphics.RectF();
    private float turn;
    private android.animation.ValueAnimator animator;

    Ring (Context context) {
      super(context);
      setGravity(Gravity.CENTER_VERTICAL);
      setWillNotDraw(false);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(Screen.dp(2f));
      paint.setShader(new SweepGradient(0, 0, new int[] {0xff62aef5, 0xffa58bf2, 0xfff2c879, 0xff62aef5}, null));
    }

    void turnOnce () {
      if (animator != null) animator.cancel();
      animator = android.animation.ValueAnimator.ofFloat(0f, 360f);
      animator.setDuration(1600);
      animator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
      animator.addUpdateListener(a -> {
        turn = (float) a.getAnimatedValue();
        invalidate();
      });
      animator.start();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      if (animator != null) animator.cancel();
    }

    @Override
    protected void onDraw (Canvas c) {
      super.onDraw(c);
      if (getChildCount() != 1) return;
      float radius = getHeight() / 2f - Screen.dp(1f);
      c.save();
      c.translate(getWidth() / 2f, getHeight() / 2f);
      c.rotate(turn);
      oval.set(-radius, -radius, radius, radius);
      c.drawOval(oval, paint);
      c.restore();
    }
  }

  private String shown = "";

  void bind (List<TdApi.CloseBirthdayUser> today) {
    List<TdApi.CloseBirthdayUser> tomorrow = Tgx101Birthdays.on(tdlib, 1);
    title.setText(Lang.getString(R.string.Tgx101BirthdayBar, names(today)));
    subtitle.setText(tomorrow.isEmpty() ? Lang.getString(R.string.Tgx101BirthdayTap) : Lang.getString(R.string.Tgx101BirthdayTomorrow, names(tomorrow)));
    StringBuilder ids = new StringBuilder();
    for (TdApi.CloseBirthdayUser user : today) ids.append(user.userId).append(',');
    if (shown.contentEquals(ids)) return;
    shown = ids.toString();
    clearAvatars();
    int count = Math.min(3, today.size());
    for (int i = 0; i < count; i++) {
      int side = Screen.dp(count == 1 ? 38f : 34f);
      LayoutParams lp = new LayoutParams(side, side);
      if (count == 1) lp.leftMargin = lp.rightMargin = Screen.dp(4f); // the ring's room
      else if (i > 0) lp.leftMargin = -Screen.dp(10f);
      avatars.addView(avatar(getContext(), tdlib, today.get(i).userId, 14f), lp);
    }
    avatars.turnOnce();
    present.setEmoji(tdlib, "\uD83C\uDF81", 2);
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
    else if (Tgx101Birthdays.takesGifts(tdlib.cache().userFull(userId))) Tgx101GiftSheet.open(controller, userId);
    else greet(controller, userId); // takes no gifts — can still be congratulated
  }

  static void gift (ViewController<?> c, long userId) {
    if (Tgx101Birthdays.takesGifts(c.tdlib().cache().userFull(userId))) {
      Tgx101GiftSheet.open(c, userId);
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

  /** the two buttons under the birthday row of a profile */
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

    Card (Context context, Tdlib tdlib, String name, long userId, boolean low, boolean stays, me.vkryl.core.lambda.RunnableData<String> send) {
      super(context);
      this.userId = userId;
      this.stays = stays;
      setOrientation(VERTICAL);
      setGravity(Gravity.CENTER_HORIZONTAL);
      setPadding(Screen.dp(16f), Screen.dp(12f), Screen.dp(16f), Screen.dp(14f));
      setClickable(true); // a tap between the emoji doesn't go through to the messages
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(Theme.tgx101WindowColor());
      bg.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
      bg.setCornerRadius(Screen.dp(22f));
      setBackgroundDrawable(bg);
      Tgx101LiveSticker cake = low ? null : new Tgx101LiveSticker(context).setEmoji(tdlib, Tgx101Birthdays.CAKE, 2);
      if (cake != null) {
        cake.setOnClickListener(v -> cake.play());
        addView(cake, new LayoutParams(Screen.dp(84f), Screen.dp(84f)));
        pop(cake, 60, .3f, -14f);
      }
      EmojiTextView title = new EmojiTextView(context);
      text(title, 17f, true);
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
      row.setPadding(0, Screen.dp(12f), 0, 0);
      row.setClipToPadding(false);
      row.setClipChildren(false);
      setClipChildren(false);
      int order = 0;
      for (String emoji : new String[] {"\uD83C\uDF89", Tgx101Birthdays.CAKE, "\uD83E\uDD73", "\uD83C\uDF81"}) {
        Tgx101LiveSticker view = new Tgx101LiveSticker(context).setEmoji(tdlib, emoji, 1);
        view.setContentDescription(emoji);
        view.setBackgroundDrawable(Tgx101GiftSheet.plate(18f));
        view.setPadding(Screen.dp(9f), Screen.dp(9f), Screen.dp(9f), Screen.dp(9f)); // after the background: it brings its own
        pop(view, 140 + 60 * order++, 0f, 0f);
        Views.setClickable(view);
        view.setOnClickListener(v -> {
          if (hiding) return; // a second tap on its way out would send one more
          hide();
          send.runWithData(emoji);
        });
        LayoutParams lp = new LayoutParams(Screen.dp(54f), Screen.dp(54f));
        lp.leftMargin = lp.rightMargin = Screen.dp(5f);
        row.addView(view, lp);
      }
      addView(row, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      setAlpha(0f);
      setScaleX(.94f);
      setScaleY(.94f);
      animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f));
    }

    private static void pop (View view, long delay, float from, float turn) {
      view.setScaleX(from);
      view.setScaleY(from);
      view.setRotation(turn);
      view.animate().scaleX(1f).scaleY(1f).rotation(0f).setStartDelay(delay).setDuration(340).setInterpolator(new android.view.animation.OvershootInterpolator(1.8f));
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      if (!stays && !hiding) postDelayed(hide, SHOW_MS);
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

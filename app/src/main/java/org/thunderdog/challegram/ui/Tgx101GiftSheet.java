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
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.Tgx101Birthdays;
import org.thunderdog.challegram.data.Tgx101Stars;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.AvatarView;
import org.thunderdog.challegram.widget.EmojiTextView;

import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-12-29, mockup «Окно подарка»): a gift for a person — Premium for Stars and Telegram's gifts, with their
 * own animations. Nothing is paid by a tap on a gift: it opens a second window with the price on the button.
 */
final class Tgx101GiftSheet {
  private static final int SPAN = 3, FEW = SPAN * 2;

  /** either Premium for some months or a gift */
  private static final class Present {
    final @Nullable TdApi.PremiumGiftPaymentOption premium;
    final @Nullable TdApi.Gift gift;

    Present (@Nullable TdApi.PremiumGiftPaymentOption premium, @Nullable TdApi.Gift gift) {
      this.premium = premium;
      this.gift = gift;
    }

    long price () {
      return premium != null ? premium.starCount : gift.starCount;
    }

    @Nullable TdApi.Sticker sticker () {
      return premium != null ? premium.sticker : gift.sticker;
    }
  }

  private final ViewController<?> c;
  private final Tdlib tdlib;
  private final Context context;
  private final long userId;
  private final long balance; // −1: not known
  private final List<Present> premium = new ArrayList<>(), all = new ArrayList<>(), birthday = new ArrayList<>();
  private final AvatarView avatar;
  private Tgx101Sheet.Handle sheet;
  private final boolean today;
  private boolean onlyBirthday;
  private boolean sending;

  private static int asked; // main thread

  /** asks for everything first: the window opens whole, at its full height; tapped again while it loads — still one window */
  static void open (ViewController<?> c, long userId) {
    int request = ++asked;
    Tdlib tdlib = c.tdlib();
    tdlib.send(new TdApi.GetUserFullInfo(userId), (info, infoError) ->
      tdlib.send(new TdApi.GetPremiumGiftPaymentOptions(), (options, optionsError) ->
        tdlib.send(new TdApi.GetAvailableGifts(), (gifts, giftsError) ->
          Tgx101Stars.requestBalance(tdlib, balance -> {
            if (request != asked || c.isDestroyed() || !c.isFocused()) return;
            Tgx101GiftSheet sheet = new Tgx101GiftSheet(c, userId, balance, info, options, gifts);
            if (sheet.premium.isEmpty() && sheet.all.isEmpty()) {
              if (optionsError != null && giftsError != null) UI.showError(optionsError);
              else UI.showToast(R.string.Tgx101PremiumGiftUnavailable, Toast.LENGTH_LONG);
            } else {
              sheet.show();
            }
          }))));
  }

  private Tgx101GiftSheet (ViewController<?> c, long userId, long balance, @Nullable TdApi.UserFullInfo info, @Nullable TdApi.PremiumGiftPaymentOptions options, @Nullable TdApi.AvailableGifts gifts) {
    this.c = c;
    this.tdlib = c.tdlib();
    this.context = c.context();
    this.userId = userId;
    this.balance = balance;
    this.avatar = new AvatarView(context);
    TdApi.AcceptedGiftTypes takes = info != null && info.giftSettings != null ? info.giftSettings.acceptedGiftTypes : null;
    if (options != null && (takes == null || takes.premiumSubscription)) {
      for (TdApi.PremiumGiftPaymentOption option : options.options) if (option.starCount > 0) premium.add(new Present(option, null));
    }
    if (gifts != null) for (TdApi.AvailableGift available : gifts.gifts) {
      TdApi.Gift gift = available.gift;
      boolean limited = gift.overallLimits != null;
      if (gift.auctionInfo != null || gift.nextSendDate != 0 || gift.isPremium && !tdlib.hasPremium()
        || limited && gift.overallLimits.remainingCount <= 0 || gift.userLimits != null && gift.userLimits.remainingCount <= 0
        || takes != null && !(limited ? takes.limitedGifts : takes.unlimitedGifts)) continue; // can't be sent to this person now
      Present present = new Present(null, gift);
      all.add(present);
      if (gift.isForBirthday) birthday.add(present);
    }
    today = Tgx101Birthdays.isToday(tdlib, userId) || info != null && Tgx101Birthdays.isToday(info.birthdate);
    if (today && birthday.size() < FEW) { // two or three alone would leave the window empty: they come first among the rest
      all.removeAll(birthday);
      all.addAll(0, birthday);
    }
    onlyBirthday = today && birthday.size() >= FEW && birthday.size() < all.size();
    if (!onlyBirthday) birthday.clear(); // on other days there is nothing to choose between
  }

  private void show () {
    sheet = Tgx101Sheet.show(c, avatar::performDestroy, body -> {
      RecyclerView list = new RecyclerView(context);
      list.setOverScrollMode(View.OVER_SCROLL_NEVER);
      list.setPadding(Screen.dp(8f), 0, Screen.dp(8f), 0);
      list.setClipToPadding(false);
      list.setItemAnimator(null);
      GridLayoutManager manager = new GridLayoutManager(context, SPAN);
      manager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
        @Override
        public int getSpanSize (int position) {
          return position == 0 ? SPAN : 1;
        }
      });
      list.setLayoutManager(manager);
      GiftsAdapter adapter = new GiftsAdapter();
      adapter.header = header(adapter);
      list.setAdapter(adapter);
      // the list needs a height of its own inside the window's scroll: as much as its rows take, up to the window's limit
      adapter.header.measure(View.MeasureSpec.makeMeasureSpec(Screen.currentWidth() - Screen.dp(32f), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      int rows = (all.size() + SPAN - 1) / SPAN;
      int height = Math.min(Math.round(Screen.currentHeight() * .72f), adapter.header.getMeasuredHeight() + rows * Screen.dp(CELL_DP));
      body.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
    });
  }

  private static final float CELL_DP = 112f;

  private static int raised () {
    return me.vkryl.core.ColorUtils.compositeColor(Theme.tgx101WindowColor(), me.vkryl.core.ColorUtils.alphaColor(.07f, Theme.textAccentColor()));
  }

  static GradientDrawable plate (float radius) {
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(raised());
    bg.setCornerRadius(Screen.dp(radius));
    return bg;
  }

  private static EmojiTextView text (Context context, CharSequence text, float size, boolean bold, int color) {
    EmojiTextView view = new EmojiTextView(context);
    view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
    view.setTypeface(bold ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
    view.setTextColor(color);
    view.setGravity(Gravity.CENTER);
    view.setText(text);
    return view;
  }

  private View header (GiftsAdapter adapter) {
    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setGravity(Gravity.CENTER_HORIZONTAL);
    boolean low = Screen.currentHeight() < Screen.dp(480f); // a phone on its side
    FrameLayout top = new FrameLayout(context);
    top.addView(new Halo(context), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    avatar.setLettersSizeDp(26f);
    avatar.setUser(tdlib, userId, false);
    int side = Screen.dp(low ? 48f : 76f);
    top.addView(avatar, new FrameLayout.LayoutParams(side, side, Gravity.CENTER));
    column.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(low ? 64f : 122f)));
    TextView title = text(context, Lang.getString(R.string.Tgx101GiftFor, tdlib.cache().userFirstName(userId)), 19f, true, Theme.textAccentColor());
    title.setMaxLines(2);
    column.addView(title);
    if (balance >= 0) column.addView(text(context, Lang.getString(R.string.Tgx101GiftBalance, Tgx101Stars.formatStars(balance)), 13f, false, Theme.textDecentColor()));
    if (!(c instanceof MessagesController)) { // (user 2026-12-29): from here to the chat with the person; not when opened in it
      TextView chat = Tgx101BirthdayBar.button(context, Lang.getString(today ? R.string.Tgx101BirthdayGreet : R.string.OpenChat), true, v -> openChat());
      chat.setPadding(Screen.dp(24f), 0, Screen.dp(24f), 0);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(40f));
      lp.topMargin = Screen.dp(10f);
      column.addView(chat, lp);
      avatar.setOnClickListener(v -> openChat());
    }
    if (!premium.isEmpty()) {
      TextView name = text(context, "Telegram Premium", 14f, true, Theme.getColor(ColorId.textLink));
      name.setPadding(0, Screen.dp(12f), 0, Screen.dp(4f));
      column.addView(name);
      LinearLayout row = new LinearLayout(context);
      for (int i = 0; i < premium.size(); i++) {
        Cell cell = new Cell(context);
        cell.bind(premium.get(i));
        row.addView(cell, new LinearLayout.LayoutParams(0, Screen.dp(CELL_DP + 18f), 1f));
      }
      column.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    if (!birthday.isEmpty()) {
      LinearLayout tabs = new LinearLayout(context);
      tabs.setGravity(Gravity.CENTER);
      TextView[] views = new TextView[2];
      for (int i = 0; i < 2; i++) {
        final boolean first = i == 0;
        TextView tab = views[i] = text(context, Lang.getString(first ? R.string.Tgx101GiftTabBirthday : R.string.Tgx101GiftTabAll), 14f, true, 0);
        tab.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
        Views.setClickable(tab);
        tab.setOnClickListener(v -> {
          if (onlyBirthday == first) return;
          onlyBirthday = first;
          tabLook(views);
          adapter.notifyDataSetChanged();
        });
        tabs.addView(tab, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(40f)));
      }
      tabLook(views);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      lp.topMargin = Screen.dp(8f);
      lp.bottomMargin = Screen.dp(4f);
      column.addView(tabs, lp);
    }
    column.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return column;
  }

  private void openChat () {
    sheet.dismiss();
    if (today) Tgx101BirthdayBar.greet(c, userId);
    else tdlib.ui().openPrivateChat(c, userId, new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack());
  }

  private void tabLook (TextView[] views) {
    for (int i = 0; i < views.length; i++) {
      boolean on = onlyBirthday == (i == 0);
      int left = views[i].getPaddingLeft();
      views[i].setBackgroundDrawable(on ? plate(20f) : null);
      views[i].setPadding(left, 0, left, 0);
      views[i].setTextColor(on ? Theme.textAccentColor() : Theme.textDecentColor());
    }
  }

  private final class GiftsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    View header;

    private List<Present> shown () {
      return onlyBirthday ? birthday : all;
    }

    @Override
    public int getItemCount () {
      return 1 + shown().size();
    }

    @Override
    public int getItemViewType (int position) {
      return position == 0 ? 0 : 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
      View view = viewType == 0 ? header : new Cell(context);
      if (viewType != 0) view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(CELL_DP)));
      RecyclerView.ViewHolder holder = new RecyclerView.ViewHolder(view) { };
      if (viewType == 0) holder.setIsRecyclable(false); // one view for good
      return holder;
    }

    @Override
    public void onBindViewHolder (@NonNull RecyclerView.ViewHolder holder, int position) {
      if (position > 0) ((Cell) holder.itemView).bind(shown().get(position - 1));
    }
  }

  /** a gift on its plate: the animation, for Premium its months, the price */
  private final class Cell extends FrameLayout {
    private final LinearLayout plate;
    private final Tgx101LiveSticker sticker;
    private final TextView name;
    private final TextView price;
    private Present present;

    Cell (Context context) {
      super(context);
      setPadding(Screen.dp(4f), Screen.dp(4f), Screen.dp(4f), Screen.dp(4f));
      plate = new LinearLayout(context);
      plate.setOrientation(LinearLayout.VERTICAL);
      plate.setGravity(Gravity.CENTER);
      plate.setBackgroundDrawable(plate(16f));
      addView(plate, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      sticker = new Tgx101LiveSticker(context);
      plate.addView(sticker, new LinearLayout.LayoutParams(Screen.dp(62f), Screen.dp(62f)));
      name = text(context, "", 13f, true, Theme.textAccentColor());
      name.setSingleLine(true);
      plate.addView(name);
      price = price(context);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      lp.topMargin = Screen.dp(4f);
      plate.addView(price, lp);
      Views.setClickable(this);
      setOnClickListener(v -> confirm(present));
    }

    void bind (Present present) {
      if (this.present == present) return;
      this.present = present;
      sticker.setSticker(tdlib, present.sticker(), 1);
      name.setVisibility(present.premium != null ? VISIBLE : GONE);
      if (present.premium != null) name.setText(Lang.plural(R.string.xMonths, present.premium.monthCount));
      price.setText(Tgx101Stars.formatStars(present.price()));
      setContentDescription((present.premium != null ? "Telegram Premium, " + name.getText() : Lang.getString(R.string.Tgx101BirthdayGift)) + ", " + price.getText());
    }
  }

  private static TextView price (Context context) {
    TextView view = text(context, "", 12.5f, true, Theme.isDark() ? 0xfff6d27c : 0xff9a6a00);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.isDark() ? 0x26f3c65c : 0x33f3c65c);
    bg.setCornerRadius(Screen.dp(12f));
    view.setBackgroundDrawable(bg);
    view.setPadding(Screen.dp(9f), Screen.dp(2f), Screen.dp(9f), Screen.dp(2f));
    return view;
  }

  /** the second window: the gift large, and the button that pays */
  private void confirm (Present present) {
    Tgx101Sheet.Handle[] window = new Tgx101Sheet.Handle[1];
    window[0] = Tgx101Sheet.show(c, null, body -> {
      body.setGravity(Gravity.CENTER_HORIZONTAL);
      int side = Math.min(Screen.dp(150f), Screen.currentHeight() / 3);
      Tgx101LiveSticker sticker = new Tgx101LiveSticker(context).setSticker(tdlib, present.sticker(), 3);
      sticker.setOnClickListener(v -> sticker.play());
      body.addView(sticker, new LinearLayout.LayoutParams(side, side));
      if (present.premium != null) {
        body.addView(text(context, "Telegram Premium · " + Lang.plural(R.string.xMonths, present.premium.monthCount), 17f, true, Theme.textAccentColor()));
      }
      TextView to = text(context, Lang.getString(R.string.Tgx101GiftFor, tdlib.cache().userName(userId)), 15f, false, Theme.textDecentColor());
      to.setPadding(Screen.dp(20f), Screen.dp(4f), Screen.dp(20f), Screen.dp(14f));
      body.addView(to);
      TextView pay = Tgx101BirthdayBar.button(context, Lang.getString(R.string.Tgx101GiftSend, Tgx101Stars.formatStars(present.price())), true, v -> send(present, window[0]));
      pay.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f));
      lp.leftMargin = lp.rightMargin = Screen.dp(16f);
      body.addView(pay, lp);
    });
  }

  private void send (Present present, Tgx101Sheet.Handle window) {
    if (sending) return; // a second tap would pay twice
    if (balance >= 0 && present.price() > balance) {
      UI.showToast(Lang.getString(R.string.StarsNotEnough, Tgx101Stars.formatStars(present.price()), Tgx101Stars.formatStars(balance)), Toast.LENGTH_LONG);
      return;
    }
    sending = true;
    TdApi.FormattedText noText = new TdApi.FormattedText("", new TdApi.TextEntity[0]);
    TdApi.Function<TdApi.Ok> request = present.premium != null ?
      new TdApi.GiftPremiumWithStars(userId, present.premium.starCount, present.premium.monthCount, noText) :
      new TdApi.SendGift(present.gift.id, new TdApi.MessageSenderUser(userId), noText, false, false);
    tdlib.send(request, (ok, error) -> UI.post(() -> {
      sending = false;
      if (error != null) {
        UI.showToast(Lang.getString(R.string.StarsPayFailed, TD.toErrorString(error)), Toast.LENGTH_LONG);
        return;
      }
      window.dismiss();
      sheet.dismiss();
      UI.showToast(R.string.Tgx101GiftDone, Toast.LENGTH_SHORT);
      if (!c.isDestroyed() && c.isFocused()) {
        View anchor = c.getValue();
        c.context().performConfetti(anchor, anchor.getWidth() / 2, anchor.getHeight() / 2);
      }
    }));
  }

  /** stars flying from behind the avatar; after some seconds no new ones come and nothing is redrawn */
  private static final class Halo extends View {
    private static final int COUNT = 22;
    private static final long LIFE = 3400, SHOW = 9000;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path star = new Path();
    private long startedAt;

    Halo (Context context) {
      super(context);
      for (int i = 0; i < 10; i++) {
        double a = Math.PI * i / 5 - Math.PI / 2, r = i % 2 == 0 ? 1 : .45;
        float x = (float) (Math.cos(a) * r), y = (float) (Math.sin(a) * r);
        if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
      }
      star.close();
      paint.setColor(Theme.isDark() ? 0xfff3c65c : 0xffe5a823);
    }

    @Override
    protected void onDraw (Canvas c) {
      long now = SystemClock.uptimeMillis();
      if (startedAt == 0) startedAt = now;
      long passed = now - startedAt;
      boolean alive = false;
      for (int i = 0; i < COUNT; i++) {
        long at = passed + LIFE * i / COUNT; // the window opens with stars already on their way
        long born = at / LIFE * LIFE - LIFE * i / COUNT;
        if (born > SHOW) continue;
        alive = true;
        float t = at % LIFE / (float) LIFE;
        double angle = i * 2.4;
        float way = Screen.dp(30f) + Screen.dp(70f + i % 5 * 18f) * t;
        float size = Screen.dp(3f + i % 4 * 1.2f) * (1f - .6f * t);
        paint.setAlpha(Math.round(255 * Math.min(1f, Math.min(t / .15f, (1f - t) / .3f))));
        int save = c.save();
        c.translate(getWidth() / 2f + (float) Math.cos(angle) * way * 1.5f, getHeight() / 2f + (float) Math.sin(angle) * way * .62f);
        c.rotate(i * 40f + 60f * t);
        c.scale(size, size);
        c.drawPath(star, paint);
        c.restoreToCount(save);
      }
      if (alive) {
        if (android.os.Build.VERSION.SDK_INT >= 16) postInvalidateOnAnimation(); else invalidate();
      }
    }
  }
}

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
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101Stars;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.PopupLayout;

import java.util.ArrayList;
import java.util.HashMap;

import me.vkryl.core.ColorUtils;
import tgx.td.ChatId;

/**
 * TGx101 (user 2026-12-27, mockup «Платное сообщение каналу» approved): a chat that takes Stars for messages. The field is
 * the usual one with the price in its hint; the question with the whole sum comes before anything goes. Nothing is ever
 * paid without that «yes»: a message sent past the question (a photo, a voice) goes unpaid, the server returns it with
 * its price, and the same question is asked then.
 */
public final class Tgx101PaidMessages {
  private Tgx101PaidMessages () { }

  private static String key (Tdlib tdlib, long chatId) {
    return "tgx101_paid_ok_" + tdlib.myUserId() + "_" + chatId;
  }

  /** the price of one message the person agreed to in this chat for good; 0 — ask */
  private static long agreed (Tdlib tdlib, long chatId) {
    return Settings.instance().pmc().getLong(key(tdlib, chatId), 0);
  }

  /**
   * Asks and runs {@code onYes}, or runs it at once if the person said not to ask in this chat at this price or lower
   *
   * @param price for one message
   * @param count of messages
   */
  public static void ask (ViewController<?> c, long chatId, long price, int count, Runnable onYes) {
    Tdlib tdlib = c.tdlib();
    if (price <= agreed(tdlib, chatId)) {
      onYes.run();
      return;
    }
    final String key = key(tdlib, chatId);
    // the balance comes from the server: a second tap on «send» meanwhile must not bring a second question, each would be paid
    if (key.equals(asking) && (askingSince == Long.MAX_VALUE || SystemClock.uptimeMillis() - askingSince < 4000)) return;
    asking = key;
    askingSince = SystemClock.uptimeMillis();
    final boolean[] shown = {false};
    Runnable late = () -> { // no answer about the balance: the question matters more
      if (shown[0]) return;
      shown[0] = true;
      if (!c.isDestroyed()) show(c, chatId, price, count, -1, onYes);
    };
    UI.post(late, 600);
    Tgx101Stars.requestBalance(tdlib, balance -> {
      if (shown[0]) return;
      shown[0] = true;
      UI.cancel(late);
      if (!c.isDestroyed()) show(c, chatId, price, count, balance, onYes);
    });
  }

  private static String asking;
  private static long askingSince;

  // Messages the server returned with their price

  private static final HashMap<String, ArrayList<TdApi.Message>> returned = new HashMap<>();
  private static final HashMap<String, Long> resentAt = new HashMap<>();

  /** @return the price of one such message; 0 — it failed for another reason */
  public static long priceOf (@Nullable TdApi.Message message) {
    return message != null && message.sendingState instanceof TdApi.MessageSendingStateFailed ? ((TdApi.MessageSendingStateFailed) message.sendingState).requiredPaidMessageStarCount : 0;
  }

  public static void onReturned (Tdlib tdlib, TdApi.Message message) {
    if (priceOf(message) <= 0) return;
    UI.post(() -> {
      String key = key(tdlib, message.chatId);
      ArrayList<TdApi.Message> list = returned.get(key);
      if (list != null) {
        list.add(message); // the rest of an album
        return;
      }
      list = new ArrayList<>();
      list.add(message);
      returned.put(key, list);
      UI.post(() -> askReturned(tdlib, message.chatId, key), 350);
    });
  }

  private static void askReturned (Tdlib tdlib, long chatId, String key) {
    ArrayList<TdApi.Message> list = returned.remove(key);
    if (list == null) return;
    ViewController<?> c = UI.getCurrentStackItem();
    // in another chat by now: they stay there with the red mark, «send again» brings the question
    if (!(c instanceof MessagesController) || c.tdlib() != tdlib || ((MessagesController) c).getChatId() != chatId) return;
    long price = 0;
    long[] ids = new long[list.size()];
    for (int i = 0; i < ids.length; i++) {
      ids[i] = list.get(i).id;
      price = Math.max(price, priceOf(list.get(i)));
    }
    java.util.Arrays.sort(ids);
    Long at = resentAt.get(key);
    // paid a moment ago and returned again: don't go round in circles
    if (at != null && SystemClock.uptimeMillis() - at < 10000 && price <= agreed(tdlib, chatId)) {
      Tgx101Diag.mark("paid message: returned again, left as failed");
      return;
    }
    final long one = price;
    Tgx101Diag.mark("paid message: " + ids.length + " returned with the price " + one);
    ask(c, chatId, one, ids.length, () -> {
      resentAt.put(key, SystemClock.uptimeMillis());
      tdlib.client().send(new TdApi.ResendMessages(chatId, ids, null, one * ids.length), tdlib.messageHandler());
    });
  }

  // The window

  private static void show (ViewController<?> c, long chatId, long price, int count, long balance, Runnable onYes) {
    final Context context = c.context();
    final Tdlib tdlib = c.tdlib();
    final long total = price * count;
    final boolean enough = balance < 0 || balance >= total;
    Tgx101Diag.mark("paid message: asked, " + count + " × " + price + (enough ? "" : ", not enough on the balance"));
    final PopupLayout popup = new PopupLayout(context);
    popup.setDismissListener(p -> asking = null);
    askingSince = Long.MAX_VALUE; // till the window goes
    // a window of its own, as «Delete 1 message?»: it lies over the keyboard, which stays where it is, and the chat doesn't move
    popup.init(true);
    popup.setNeedFullScreen(true);

    final int accent = Theme.getColor(ColorId.fillingPositive);
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(Screen.dp(20f), Screen.dp(18f), Screen.dp(20f), Screen.dp(18f));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.tgx101WindowColor());
    bg.setCornerRadius(Screen.dp(22f));
    bg.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    card.setBackground(bg);
    card.setClickable(true);
    if (android.os.Build.VERSION.SDK_INT >= 21) card.setElevation(Screen.dp(10f));

    ImageView star = new ImageView(context);
    star.setImageResource(R.drawable.baseline_star_24);
    star.setColorFilter(0xfff7a81b);
    LinearLayout.LayoutParams starParams = new LinearLayout.LayoutParams(Screen.dp(54f), Screen.dp(54f));
    starParams.gravity = Gravity.CENTER_HORIZONTAL;
    card.addView(star, starParams);

    TextView title = text(context, Lang.getString(R.string.Tgx101PaidTitle, stars(total)), 18f, Theme.textAccentColor(), true);
    card.addView(title, wide(8f));

    StringBuilder b = new StringBuilder();
    if (count > 1) b.append(Lang.getString(R.string.Tgx101PaidEach, String.valueOf(count), Tgx101Stars.formatStars(price))).append('\n');
    if (enough) {
      b.append(ChatId.isUserChat(chatId) ? Lang.getString(R.string.Tgx101PaidToPerson, tdlib.chatTitle(chatId)) : Lang.getString(tdlib.isSupergroup(chatId) && isChannelChat(tdlib, chatId) ? R.string.Tgx101PaidToChannel : R.string.Tgx101PaidToGroup));
      if (balance >= 0) b.append('\n').append(Lang.getString(R.string.Tgx101PaidBalance, org.thunderdog.challegram.tool.Strings.buildCounter(balance)));
    } else {
      b.append(Lang.getString(R.string.StarsNotEnough, Tgx101Stars.formatStars(total), Tgx101Stars.formatStars(balance)));
    }
    card.addView(text(context, b.toString(), 14f, Theme.textDecentColor(), false), wide(6f));

    final boolean[] never = {false};
    if (enough) {
      LinearLayout row = new LinearLayout(context);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setMinimumHeight(Screen.dp(44f));
      final ImageView box = new ImageView(context);
      box.setImageResource(R.drawable.baseline_check_box_outline_blank_24);
      box.setColorFilter(Theme.textDecentColor());
      row.addView(box, new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f)));
      TextView label = text(context, Lang.getString(R.string.Tgx101PaidNever), 14f, Theme.textAccentColor(), false);
      label.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
      LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      labelParams.leftMargin = Screen.dp(10f);
      row.addView(label, labelParams);
      row.setOnClickListener(v -> {
        never[0] = !never[0];
        box.setImageResource(never[0] ? R.drawable.tgx101_check_box_24 : R.drawable.baseline_check_box_outline_blank_24);
        box.setColorFilter(never[0] ? accent : Theme.textDecentColor());
      });
      card.addView(row, wide(8f));
    }

    LinearLayout buttons = new LinearLayout(context);
    buttons.setOrientation(LinearLayout.HORIZONTAL);
    TextView cancel = button(context, Lang.getString(R.string.Cancel), ColorUtils.alphaColor(.08f, Theme.textAccentColor()), Theme.textAccentColor());
    cancel.setOnClickListener(v -> popup.hideWindow(true));
    buttons.addView(cancel, new LinearLayout.LayoutParams(0, Screen.dp(46f), 1f));
    TextView send = button(context, Lang.getString(enough ? R.string.Send : R.string.StarsOpenFragment), accent, Theme.getColor(ColorId.fillingPositiveContent));
    final boolean[] answered = {false};
    send.setOnClickListener(v -> {
      if (answered[0]) return; // a double tap pays once
      answered[0] = true;
      popup.hideWindow(true);
      if (!enough) {
        tdlib.ui().openUrl(c, Tgx101Stars.FRAGMENT_URL, null);
        return;
      }
      if (never[0]) Settings.instance().pmc().putLong(key(tdlib, chatId), price);
      Tgx101Diag.mark("paid message: yes, " + total + (never[0] ? ", not asked again at this price" : ""));
      onYes.run();
    });
    LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(0, Screen.dp(46f), enough ? 1f : 1.7f); // «Open Fragment» is long
    sendParams.leftMargin = Screen.dp(12f);
    buttons.addView(send, sendParams);
    card.addView(buttons, wide(12f));

    FrameLayout wrap = new FrameLayout(context);
    FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
    int side = Math.max(Screen.dp(24f), (Screen.currentWidth() - Screen.dp(400f)) / 2);
    cardParams.leftMargin = cardParams.rightMargin = side;
    wrap.addView(card, cardParams);
    wrap.setClickable(true);
    wrap.setOnClickListener(v -> popup.hideWindow(true)); // a tap outside: nothing is sent, the words stay
    // the app's other centred cards: the same dim, the same soft way in and out
    popup.tgx101SetStrongDim(true);
    popup.tgx101UseSheetBlur();
    popup.showAnimatedPopupView(wrap, new PopupLayout.AnimatedPopupProvider() {
      @Override
      public void prepareShowAnimation () {
        card.setAlpha(0f);
        card.setScaleX(.92f);
        card.setScaleY(.92f);
      }

      @Override
      public void launchShowAnimation (PopupLayout p) {
        p.animateRevealFactor(1f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(340).setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f)).withEndAction(p::onCustomShowComplete).start();
      }

      @Override
      public boolean launchHideAnimation (PopupLayout p, me.vkryl.android.animator.FactorAnimator originalAnimator) {
        p.animateRevealFactor(0f);
        card.animate().alpha(0f).scaleX(.98f).scaleY(.98f).setDuration(140).setInterpolator(me.vkryl.android.AnimatorUtils.LINEAR_INTERPOLATOR).withEndAction(p::onCustomHideAnimationComplete).start();
        return true;
      }
    });
  }

  /** «за 1 звезду», «за 2 звезды», «за 5 звёзд»: the mod's own strings have no plural forms */
  private static String stars (long n) {
    String language = Lang.locale().getLanguage();
    boolean slavic = "ru".equals(language) || "uk".equals(language);
    long ten = n % 10, hundred = n % 100;
    int res = slavic ? (ten == 1 && hundred != 11 ? R.string.Tgx101PaidStarsOne : ten >= 2 && ten <= 4 && (hundred < 12 || hundred > 14) ? R.string.Tgx101PaidStarsFew : R.string.Tgx101PaidStarsMany)
      : n == 1 ? R.string.Tgx101PaidStarsOne : R.string.Tgx101PaidStarsMany;
    return Lang.getString(res, org.thunderdog.challegram.tool.Strings.buildCounter(n));
  }

  private static boolean isChannelChat (Tdlib tdlib, long chatId) {
    TdApi.Supergroup supergroup = tdlib.chatToSupergroup(chatId);
    return supergroup != null && (supergroup.isDirectMessagesGroup || supergroup.isChannel);
  }

  private static LinearLayout.LayoutParams wide (float top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    p.topMargin = Screen.dp(top);
    return p;
  }

  private static TextView text (Context context, CharSequence s, float size, int color, boolean medium) {
    TextView t = new TextView(context);
    t.setText(s);
    t.setTextColor(color);
    t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
    t.setTypeface(medium ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
    t.setGravity(Gravity.CENTER);
    return t;
  }

  private static TextView button (Context context, String s, int fill, int textColor) {
    TextView b = text(context, s, 15f, textColor, true);
    b.setSingleLine(true);
    GradientDrawable d = new GradientDrawable();
    d.setColor(fill);
    d.setCornerRadius(Screen.dp(23f));
    b.setBackground(d);
    Views.setClickable((View) b);
    return b;
  }
}

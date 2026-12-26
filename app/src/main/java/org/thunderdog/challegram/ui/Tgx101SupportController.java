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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101Badges;
import org.thunderdog.challegram.data.Tgx101Stars;
import org.thunderdog.challegram.data.Tgx101Wallet;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.component.base.TogglerView;
import org.thunderdog.challegram.tool.Views;

import tgx.td.Td;

/**
 * TGx101 (user 2026-12-24, mockup «Поддержка PlumaGram»): what the money is for, the two badges, and the username to
 * put into the comment of a transfer — by it the badge is added. (user 2026-12-24 «сделаем кошелёк и звёзды»): the ways are
 * a USDT wallet, Boosty (user 2026-12-25: once, or $1 a month with a bird that grows) and paid reactions in the channel.
 */
public class Tgx101SupportController extends ViewController<Void> {
  private static final String CHANNEL = "plumagram";
  private static final String FEATHER_FROM = "$5", BIRD_FROM = "$10";

  private static final String BOOSTY = "https://boosty.to/tgx101", MONTHLY = "$1";

  private LinearLayout root;
  private long starsChatId, starsMessageId; // the channel's newest post that takes paid reactions; 0 — none, no line

  public Tgx101SupportController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101Support;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Tgx101Support);
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  /** TGx101: goes down under the player's bar (user 2026-12-25: a playing track covered the search field of the settings) */
  @Override
  protected boolean tgx101PadUnderPlayer () {
    return true;
  }

  @Override
  protected View onCreateView (Context context) {
    ScrollView scroll = new ScrollView(context);
    scroll.setFillViewport(true);
    ViewSupport.setThemedBackground(scroll, ColorId.background, this);
    root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(Screen.dp(12f), Screen.dp(2f), Screen.dp(12f), Screen.dp(16f));
    scroll.addView(root, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    Views.applyBottomInset(scroll, extraBottomInset);
    build();
    findStarsPost();
    return scroll;
  }

  /** The stars' line appears by itself once the channel takes paid reactions */
  private void findStarsPost () {
    tdlib.send(new TdApi.SearchPublicChat(CHANNEL), (chat, error) -> {
      if (error != null) return;
      tdlib.send(new TdApi.GetChatHistory(chat.id, 0, 0, 10, false), (history, error2) -> {
        if (error2 == null) checkStarsPost(history.messages, 0);
      });
    });
  }

  private void checkStarsPost (TdApi.Message[] posts, int index) {
    if (index >= posts.length || isDestroyed()) return;
    final TdApi.Message post = posts[index];
    tdlib.send(new TdApi.GetMessageAvailableReactions(post.chatId, post.id, 8), (available, error) -> {
      if (error != null || !hasPaid(available.topReactions) && !hasPaid(available.popularReactions)) {
        checkStarsPost(posts, index + 1); // a service message takes no reactions
        return;
      }
      UI.post(() -> {
        if (isDestroyed() || root == null) return;
        starsChatId = post.chatId;
        starsMessageId = post.id;
        build();
      });
    });
  }

  private static boolean hasPaid (TdApi.AvailableReaction[] reactions) {
    for (TdApi.AvailableReaction reaction : reactions) {
      if (reaction.type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR) return true;
    }
    return false;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    if (root != null) Views.applyBottomInset((ViewGroup) root.getParent(), extraBottomInset);
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (root != null && !areTemp) build();
  }

  private void build () {
    root.removeAllViews();

    LinearLayout main = card();
    main.setGravity(Gravity.CENTER_HORIZONTAL);
    main.setPadding(Screen.dp(16f), Screen.dp(20f), Screen.dp(16f), Screen.dp(16f));
    main.addView(icon(Tgx101Badges.BIRD, Theme.getColor(ColorId.textLink)), new LinearLayout.LayoutParams(Screen.dp(76f), Screen.dp(76f)));
    TextView about = text(R.string.Tgx101SupportText, 16f, Theme.textAccentColor());
    about.setGravity(Gravity.CENTER_HORIZONTAL);
    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    ap.topMargin = Screen.dp(12f);
    main.addView(about, ap);

    final String ton = Tgx101Wallet.ton(), trc20 = Tgx101Wallet.trc20();
    if (ton != null) wallet("TON", ton);
    if (trc20 != null) wallet("TRC20 (TRON)", trc20);
    LinearLayout boosty = card();
    boosty.addView(lines("Boosty", Lang.getString(R.string.Tgx101SupportBoosty, MONTHLY)));
    boosty.setOnClickListener(v -> UI.openUrl(BOOSTY));
    Views.setClickable(boosty);

    final TdApi.User me = tdlib.myUser();
    final boolean hasUsername = me != null && Td.hasUsername(me);
    LinearLayout copy = card();
    copy.addView(lines(Lang.getString(hasUsername ? R.string.Tgx101SupportCopy : R.string.Tgx101SupportCopyId), Lang.getString(R.string.Tgx101SupportCopyHint)));
    copy.setOnClickListener(v -> UI.copyText((hasUsername ? "@" + Td.primaryUsername(me) : "ID " + tdlib.myUserId()) + " " + Lang.getString(R.string.Tgx101SupportWord), R.string.CopiedText));
    Views.setClickable(copy);
    if (ton != null || trc20 != null) {
      if (!Tgx101Wallet.CONTACT.isEmpty()) {
        LinearLayout done = card();
        done.addView(lines(Lang.getString(R.string.Tgx101SupportDone), Lang.getString(R.string.Tgx101SupportDoneHint)));
        // the message only stands in the field of the chat, the person adds the link and sends it
        done.setOnClickListener(v -> {
          final String message = Lang.getString(R.string.Tgx101SupportDoneText, (hasUsername ? "@" + Td.primaryUsername(me) + ", " : "") + "ID " + tdlib.myUserId());
          tdlib.send(new TdApi.SearchPublicChat(Tgx101Wallet.CONTACT), (chat, error) -> UI.post(() -> {
            if (error != null) {
              UI.showError(error);
            } else if (!isDestroyed()) {
              tdlib.ui().openChat(this, chat, new TdlibUi.ChatOpenParameters().keepStack().fillDraft(new TdApi.FormattedText(message, new TdApi.TextEntity[0])));
            }
          }));
        });
        Views.setClickable(done);
      }
    }

    if (starsMessageId != 0) {
      LinearLayout stars = card();
      stars.addView(lines(Lang.getString(R.string.Tgx101SupportStars), Lang.getString(R.string.Tgx101SupportStarsHint)));
      stars.setOnClickListener(v -> Tgx101Stars.sendPaidReaction(this, starsChatId, starsMessageId)); // the amount is asked first
      Views.setClickable(stars);
    }

    LinearLayout badges = card();
    badges.addView(badge(Tgx101Badges.FEATHER, R.string.Tgx101SupportFeather, Lang.getString(R.string.Tgx101SupportFrom, FEATHER_FROM)));
    badges.addView(badge(Tgx101Badges.BIRD, R.string.Tgx101SupportBird, Lang.getString(R.string.Tgx101SupportFrom, BIRD_FROM)));

    LinearLayout growing = card();
    growing.addView(badge(Tgx101Badges.EGG, R.string.Tgx101SupportEgg, Lang.getString(R.string.Tgx101SupportEggFrom, MONTHLY)));
    growing.addView(badge(Tgx101Badges.CHICK, R.string.Tgx101SupportChick, Lang.getString(R.string.Tgx101SupportChickFrom)));
    growing.addView(badge(Tgx101Badges.FIREBIRD, R.string.Tgx101SupportFirebird, Lang.getString(R.string.Tgx101SupportFirebirdFrom)));

    final java.util.List<Integer> mine = Tgx101Badges.all(tdlib.myUserId());
    if (mine.size() > 1) addChoice(mine);

    LinearLayout show = card();
    show.setOrientation(LinearLayout.HORIZONTAL);
    show.setGravity(Gravity.CENTER_VERTICAL);
    final TogglerView toggler = new TogglerView(context);
    toggler.init(Tgx101Badges.isShown());
    toggler.setClickable(false);
    addThemeInvalidateListener(toggler);
    show.addView(lines(Lang.getString(R.string.Tgx101SupportShow), Lang.getString(R.string.Tgx101SupportShowHint)), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    show.addView(toggler, new LinearLayout.LayoutParams(Screen.dp(66f + (TogglerView.TGX101_M3 ? TogglerView.TGX101_M3_EXTRA_WIDTH : 0f)), Screen.dp(48f)));
    show.setOnClickListener(v -> Tgx101Badges.setShown(toggler.toggle(true)));
    Views.setClickable(show);

    TextView note = text(R.string.Tgx101SupportNote, 14f, Theme.textDecentColor());
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    np.setMargins(Screen.dp(16f), Screen.dp(12f), Screen.dp(16f), 0);
    root.addView(note, np);
  }

  private void wallet (String network, String address) {
    LinearLayout c = card();
    c.setGravity(Gravity.CENTER_HORIZONTAL);
    c.setPadding(Screen.dp(16f), Screen.dp(16f), Screen.dp(16f), Screen.dp(16f));
    TextView title = text(R.string.Tgx101SupportNetwork, 22f, Theme.textAccentColor());
    title.setText(Lang.getString(R.string.Tgx101SupportNetwork, network));
    title.setTypeface(Fonts.getRobotoMedium());
    title.setGravity(Gravity.CENTER);
    c.addView(title);
    TextView only = text(R.string.Tgx101SupportOnly, 14f, Theme.textDecentColor());
    only.setText(Lang.getString(R.string.Tgx101SupportOnly, network));
    only.setGravity(Gravity.CENTER);
    c.addView(only);
    android.graphics.Bitmap qr = Tgx101Proxies.makeQr(address, Screen.dp(200f));
    if (qr != null) {
      ImageView image = new ImageView(context);
      image.setImageBitmap(qr);
      LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(Screen.dp(200f), Screen.dp(200f));
      qp.topMargin = Screen.dp(12f);
      c.addView(image, qp);
    }
    TextView line = text(R.string.Tgx101SupportCopyAddress, 15f, Theme.textAccentColor());
    line.setText(address);
    line.setTypeface(android.graphics.Typeface.MONOSPACE);
    line.setGravity(Gravity.CENTER);
    line.setPadding(0, Screen.dp(12f), 0, Screen.dp(12f));
    c.addView(line);
    TextView copy = text(R.string.Tgx101SupportCopyAddress, 16f, 0xffffffff);
    copy.setTypeface(Fonts.getRobotoMedium());
    copy.setGravity(Gravity.CENTER);
    copy.setMinHeight(Screen.dp(48f));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(0xff2573b4);
    bg.setCornerRadius(Screen.dp(14f));
    copy.setBackground(bg);
    copy.setOnClickListener(v -> UI.copyText(address, R.string.CopiedText));
    Views.setClickable(copy);
    c.addView(copy, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  private LinearLayout card () {
    LinearLayout c = new LinearLayout(context);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setPadding(0, Screen.dp(4f), 0, Screen.dp(4f));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.fillingColor());
    bg.setCornerRadius(Screen.dp(14f));
    c.setBackground(bg);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = Screen.dp(10f);
    root.addView(c, lp);
    return c;
  }

  private TextView text (int string, float size, int color) {
    TextView t = new TextView(context);
    t.setText(Lang.getString(string));
    t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
    t.setTextColor(color);
    t.setTypeface(Fonts.getRobotoRegular());
    return t;
  }

  private ImageView icon (int badge, int color) {
    ImageView v = new ImageView(context);
    v.setImageResource(Tgx101Badges.icon(badge));
    v.setColorFilter(color);
    v.setScaleType(ImageView.ScaleType.FIT_CENTER);
    return v;
  }

  private LinearLayout lines (String title, String sub) {
    LinearLayout l = new LinearLayout(context);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(Screen.dp(16f), Screen.dp(9f), Screen.dp(16f), Screen.dp(9f));
    TextView a = new TextView(context);
    a.setText(title);
    a.setTypeface(Fonts.getRobotoRegular());
    a.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    a.setTextColor(Theme.textAccentColor());
    l.addView(a);
    TextView b = new TextView(context);
    b.setText(sub);
    b.setTypeface(Fonts.getRobotoRegular());
    b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    b.setTextColor(Theme.textDecentColor());
    l.addView(b);
    return l;
  }

  /** several badges: which one stands by one's own name */
  private void addChoice (java.util.List<Integer> mine) {
    LinearLayout choice = card();
    choice.addView(lines(Lang.getString(R.string.Tgx101SupportMine), Lang.getString(R.string.Tgx101SupportMineHint)));
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(Screen.dp(10f), 0, Screen.dp(10f), Screen.dp(12f));
    final long userId = tdlib.myUserId();
    final int[] titles = {0, R.string.Tgx101SupportFeather, R.string.Tgx101SupportBird, R.string.Tgx101SupportEgg, R.string.Tgx101SupportChick, R.string.Tgx101SupportFirebird};
    final int[] chosen = {Tgx101Badges.of(userId)};
    if (chosen[0] == Tgx101Badges.NONE) chosen[0] = mine.get(0); // the badges are switched off
    final android.graphics.Paint ring = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    for (final int badge : mine) {
      ImageView v = new ImageView(context) {
        @Override
        protected void onDraw (android.graphics.Canvas c) {
          if (chosen[0] == badge) {
            float r = Math.min(getWidth(), getHeight()) / 2f - Screen.dp(2f);
            ring.setStyle(android.graphics.Paint.Style.STROKE);
            ring.setStrokeWidth(Screen.dp(2f));
            ring.setColor(Theme.getColor(org.thunderdog.challegram.theme.ColorId.controlActive));
            c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, ring);
          }
          super.onDraw(c);
        }
      };
      Tgx101Badges.setIcon(v, badge, Theme.textAccentColor());
      v.setScaleType(ImageView.ScaleType.FIT_CENTER);
      v.setPadding(Screen.dp(11f), Screen.dp(11f), Screen.dp(11f), Screen.dp(11f));
      v.setContentDescription(Lang.getString(titles[badge]));
      v.setOnClickListener(x -> {
        chosen[0] = badge;
        Tgx101Badges.choose(userId, badge);
        for (int i = 0; i < row.getChildCount(); i++) row.getChildAt(i).invalidate();
      });
      row.addView(v, new LinearLayout.LayoutParams(0, Screen.dp(50f), 1f));
    }
    choice.addView(row);
  }

  private View badge (int badge, int title, String hint) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(16f), 0, 0, 0);
    ImageView icon = icon(badge, 0);
    Tgx101Badges.setIcon(icon, badge, Theme.textAccentColor());
    row.addView(icon, new LinearLayout.LayoutParams(Screen.dp(28f), Screen.dp(28f)));
    row.addView(lines(Lang.getString(title), hint), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    return row;
  }
}

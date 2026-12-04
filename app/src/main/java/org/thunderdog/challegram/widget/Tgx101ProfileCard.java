/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.text.TextUtils;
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
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-11-22, mockup «Музыка профиля»: «карточками»): the profile's music and the personal channel are
 * rounded cards, not plain rows — on the left a round accent ▶ (or the channel's avatar), the name in bold with the
 * grey line under it, on the right «ещё N ›» in the accent colour.
 */
public class Tgx101ProfileCard extends FrameLayout {
  /** the row's height: the card and the screen's filling around it */
  public static int rowHeight () {
    return Screen.dp(76f);
  }

  /** TGx101 (user 2026-12-04 «увеличить размер пузыря, чтобы обложка помещалась красиво»): the song's card is taller */
  public static int musicRowHeight () {
    return Screen.dp(92f);
  }

  /** The song's cover: a rounded square drawn by an image receiver (a picture of a list can't be a plain bitmap) */
  private static final class CoverView extends View {
    private final org.thunderdog.challegram.loader.ImageReceiver receiver;

    CoverView (Context context) {
      super(context);
      receiver = new org.thunderdog.challegram.loader.ImageReceiver(this, Screen.dp(10f));
    }

    void setImage (@Nullable org.thunderdog.challegram.loader.ImageFile file) {
      receiver.requestFile(file);
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      receiver.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      receiver.detach();
    }

    @Override
    protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
      super.onLayout(changed, left, top, right, bottom);
      receiver.setBounds(0, 0, getWidth(), getHeight());
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      if (receiver.needPlaceholder()) {
        receiver.drawPlaceholderRounded(c, Screen.dp(10f), ColorUtils.alphaColor(.12f, Theme.getColor(ColorId.text)));
      }
      receiver.draw(c);
    }
  }

  private final CoverView cover;
  private @Nullable org.thunderdog.challegram.player.Tgx101CoverTint.Colors coverColors;
  private int coverKey;

  private final LinearLayout card;
  private final FrameLayout lead;
  private final ImageView playIcon;
  private final AvatarView avatar;
  private final TextView titleView, subtitleView, moreView;

  public Tgx101ProfileCard (Context context) {
    super(context);
    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowHeight()));

    card = new LinearLayout(context);
    card.setOrientation(LinearLayout.HORIZONTAL);
    card.setGravity(Gravity.CENTER_VERTICAL);
    card.setPadding(Screen.dp(10f), 0, Screen.dp(12f), 0);
    FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    cardParams.leftMargin = cardParams.rightMargin = Screen.dp(12f);
    cardParams.topMargin = cardParams.bottomMargin = Screen.dp(8f);
    addView(card, cardParams);

    lead = new FrameLayout(context);
    int leadSize = Screen.dp(40f);
    card.addView(lead, new LinearLayout.LayoutParams(leadSize, leadSize));

    playIcon = new ImageView(context);
    playIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
    playIcon.setImageResource(R.drawable.baseline_play_arrow_36_white);
    int pad = Screen.dp(8f);
    playIcon.setPadding(pad, pad, pad, pad);
    lead.addView(playIcon, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    cover = new CoverView(context);
    cover.setVisibility(View.GONE);
    lead.addView(cover, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    avatar = new AvatarView(context);
    avatar.setVisibility(View.GONE);
    lead.addView(avatar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    LinearLayout texts = new LinearLayout(context);
    texts.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams textsParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    textsParams.leftMargin = Screen.dp(12f);
    textsParams.rightMargin = Screen.dp(8f);
    card.addView(texts, textsParams);

    titleView = new TextView(context);
    titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    titleView.setTypeface(Fonts.getRobotoMedium());
    titleView.setSingleLine(true);
    titleView.setEllipsize(TextUtils.TruncateAt.END);
    titleView.setGravity(Lang.gravity());
    texts.addView(titleView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    subtitleView = new TextView(context);
    subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    subtitleView.setTypeface(Fonts.getRobotoRegular());
    subtitleView.setSingleLine(true);
    subtitleView.setEllipsize(TextUtils.TruncateAt.END);
    subtitleView.setGravity(Lang.gravity());
    LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    subParams.topMargin = Screen.dp(1f);
    texts.addView(subtitleView, subParams);

    moreView = new TextView(context);
    moreView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    moreView.setTypeface(Fonts.getRobotoMedium());
    moreView.setSingleLine(true);
    card.addView(moreView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  /** The card's click goes to the row's own listener (by the row's id), so the profile handles it as before */
  @Override
  public void setOnClickListener (@Nullable OnClickListener l) {
    super.setOnClickListener(l);
    card.setOnClickListener(l == null ? null : v -> l.onClick(this));
  }

  @Override
  public void setOnLongClickListener (@Nullable OnLongClickListener l) {
    super.setOnLongClickListener(l);
    card.setOnLongClickListener(l == null ? null : v -> l.onLongClick(this));
  }

  /** A song card: ▶ on the left; {@code more} is «ещё N ›», or nothing */
  public void bindMusic (CharSequence title, CharSequence subtitle, @Nullable CharSequence more) {
    bindMusic(null, null, title, subtitle, more);
  }

  /**
   * TGx101 (user 2026-12-04, 4PDA: the profile's songs had no covers; «пузырь перекрашивается в тон обложки»): a song
   * with a cover shows it on the left, bigger, and the card takes the cover's colours; without one — the round ▶
   */
  public void bindMusic (@Nullable org.thunderdog.challegram.telegram.Tdlib tdlib, @Nullable TdApi.Audio audio, CharSequence title, CharSequence subtitle, @Nullable CharSequence more) {
    org.thunderdog.challegram.loader.ImageFile image = tdlib != null && audio != null ? org.thunderdog.challegram.data.TD.toImageFile(tdlib, org.thunderdog.challegram.player.Tgx101CoverTint.coverOf(audio)) : null;
    setLead(image != null ? Screen.dp(56f) : Screen.dp(40f));
    setRowHeight(image != null ? musicRowHeight() : rowHeight());
    int key = audio != null && audio.audio != null ? audio.audio.id : 0;
    if (image != null) {
      avatar.setVisibility(View.GONE);
      playIcon.setVisibility(View.GONE);
      cover.setVisibility(View.VISIBLE);
      if (key != coverKey) {
        coverKey = key;
        coverColors = null;
        cover.setImage(image);
        final int want = key;
        org.thunderdog.challegram.player.Tgx101CoverTint.requestForAudio(tdlib, audio, colors -> {
          if (coverKey == want) {
            coverColors = colors;
            applyColors();
          }
        });
      }
      bindTexts(title, subtitle, more);
      return;
    }
    coverKey = 0;
    coverColors = null;
    cover.setImage(null);
    cover.setVisibility(View.GONE);
    avatar.setVisibility(View.GONE);
    playIcon.setVisibility(View.VISIBLE);
    playIcon.setImageResource(R.drawable.baseline_play_arrow_36_white);
    bindTexts(title, subtitle, more);
  }

  /** The channel's card: its avatar on the left (a bullhorn on the accent circle when there is no channel yet) */
  public void bindChannel (Tdlib tdlib, @Nullable TdApi.Chat chat, CharSequence title, CharSequence subtitle, @Nullable CharSequence more) {
    setLead(Screen.dp(40f));
    setRowHeight(rowHeight());
    coverKey = 0;
    coverColors = null;
    cover.setImage(null);
    cover.setVisibility(View.GONE);
    if (chat != null) {
      playIcon.setVisibility(View.GONE);
      avatar.setVisibility(View.VISIBLE);
      avatar.setChat(tdlib, chat);
    } else {
      avatar.setVisibility(View.GONE);
      avatar.setChat(tdlib, null);
      playIcon.setVisibility(View.VISIBLE);
      playIcon.setImageResource(R.drawable.baseline_bullhorn_24);
    }
    bindTexts(title, subtitle, more);
  }

  private void bindTexts (CharSequence title, CharSequence subtitle, @Nullable CharSequence more) {
    titleView.setText(title);
    subtitleView.setText(subtitle);
    subtitleView.setVisibility(TextUtils.isEmpty(subtitle) ? View.GONE : View.VISIBLE);
    moreView.setText(more);
    moreView.setVisibility(TextUtils.isEmpty(more) ? View.GONE : View.VISIBLE);
    applyColors();
  }

  private void setRowHeight (int height) {
    ViewGroup.LayoutParams p = getLayoutParams();
    if (p != null && p.height != height) {
      p.height = height;
      setLayoutParams(p);
    }
  }

  private void setLead (int size) {
    ViewGroup.LayoutParams p = lead.getLayoutParams();
    if (p.width != size) {
      p.width = p.height = size;
      lead.setLayoutParams(p);
    }
  }

  /** Colours are read on every bind, so a theme change re-binds them with the list */
  private void applyColors () {
    setBackgroundColor(Theme.fillingColor());
    final boolean onCover = coverKey != 0;
    int accent = Theme.getColor(ColorId.textNeutral);
    int fill;
    if (onCover) {
      // TGx101 (user 2026-12-04, the reference's card): a deep shade of the cover under white words; dark grey till it's known
      fill = coverColors != null ? coverColors.deep() : 0xff3a3f45;
    } else {
      fill = ColorUtils.compositeColor(Theme.fillingColor(), ColorUtils.alphaColor(Theme.isDark() ? .16f : .10f, accent));
    }
    GradientDrawable shape = new GradientDrawable();
    shape.setColor(fill);
    shape.setCornerRadius(Screen.dp(14f));
    int ripple = onCover ? 0x33ffffff : ColorUtils.alphaColor(.18f, accent);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      card.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), shape, null));
    } else {
      card.setBackgroundDrawable(shape);
    }
    GradientDrawable circle = new GradientDrawable();
    circle.setShape(GradientDrawable.OVAL);
    circle.setColor(accent);
    playIcon.setBackgroundDrawable(circle);
    playIcon.setColorFilter(0xffffffff);
    titleView.setTextColor(onCover ? 0xffffffff : Theme.getColor(ColorId.text));
    subtitleView.setTextColor(onCover ? 0xb8ffffff : Theme.getColor(ColorId.textLight));
    moreView.setTextColor(onCover ? 0xdcffffff : accent);
  }

}

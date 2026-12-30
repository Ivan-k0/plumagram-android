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
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101Stars;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.mediaview.EditButton;
import org.thunderdog.challegram.mediaview.MediaView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.Tgx101Field;

import java.util.ArrayList;

import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.Future;

/**
 * TGx101 (user 2026-12-29, mockup «Платный пост» approved): the photo's preview before it is sent to a channel — «Make paid»
 * in the send button's menu asks the price, then the price stands on the photo and the button is golden. Nothing leaves
 * till that button is pressed.
 */
public final class Tgx101PaidPost {
  private static final int MAX_MEDIA = 10; // Telegram's limit for one paid post
  private static final int[] QUICK = {10, 50, 100, 500};

  private final ViewController<?> c;
  private final FrameLayout content;
  private final EditButton sendButton;
  private final View bar;
  private final long chatId;
  private final Future<ArrayList<ImageFile>> files;
  private final Future<MediaView> shown;
  private @Nullable LinearLayout badge;
  private @Nullable TextView badgeText;
  private long stars;

  /** @param shown the picture in sight, or null while it is being cropped, painted… */
  public Tgx101PaidPost (ViewController<?> c, FrameLayout content, EditButton sendButton, View bar, long chatId, Future<ArrayList<ImageFile>> files, Future<MediaView> shown) {
    this.c = c;
    this.content = content;
    this.sendButton = sendButton;
    this.bar = bar;
    this.chatId = chatId;
    this.files = files;
    this.shown = shown;
    fullInfo(); // asks for it now, so that it is there by the time the menu opens
  }

  private @Nullable TdApi.SupergroupFullInfo fullInfo () {
    Tdlib tdlib = c.tdlib();
    TdApi.Supergroup supergroup = tdlib != null ? tdlib.chatToSupergroup(chatId) : null;
    return supergroup != null && supergroup.isChannel ? tdlib.cache().supergroupFull(supergroup.id) : null;
  }

  /** Only the channels where Telegram allows paid posts */
  public boolean allowed () {
    TdApi.SupergroupFullInfo info = fullInfo();
    return info != null && info.hasPaidMediaAllowed;
  }

  /** The price goes with the files of this send. @return false — it can't be sent like this, the reason is said */
  public boolean putOn (ArrayList<ImageFile> list) {
    if (stars > 0 && list.size() > MAX_MEDIA) {
      tooMany();
      return false;
    }
    for (ImageFile file : list) {
      if (file instanceof ImageGalleryFile) ((ImageGalleryFile) file).tgx101PaidStars = stars;
    }
    return true;
  }

  private static void tooMany () {
    UI.showToast(Lang.getString(R.string.Tgx101PaidPostMany, String.valueOf(MAX_MEDIA)), Toast.LENGTH_LONG);
  }

  // The price's window

  public void choose () {
    final ArrayList<ImageFile> list = files.getValue();
    if (list.size() > MAX_MEDIA) {
      tooMany();
      return;
    }
    final long max = Math.max(1, c.tdlib().options().paidMediaMessageStarCountMax);
    final Tgx101Sheet.Handle[] handle = new Tgx101Sheet.Handle[1];
    final EditText[] field = new EditText[1];
    handle[0] = Tgx101Sheet.show(c, null, body -> {
      final Context context = c.context();
      body.setPadding(Screen.dp(18f), Screen.dp(8f), Screen.dp(18f), 0);
      body.addView(Tgx101SavedHomeController.text(context, 18f, Theme.textAccentColor(), true));
      ((TextView) body.getChildAt(0)).setText(Lang.getString(R.string.Tgx101PaidPostTitle));
      TextView info = Tgx101SavedHomeController.text(context, 14f, Theme.textDecentColor(), false);
      boolean video = list.size() == 1 && list.get(0) instanceof ImageGalleryFile && ((ImageGalleryFile) list.get(0)).isVideo();
      info.setText(Lang.getString(list.size() > 1 ? R.string.Tgx101PaidPostSeveral : video ? R.string.Tgx101PaidPostVideo : R.string.Tgx101PaidPostPhoto));
      info.setLineSpacing(Screen.dp(2f), 1f);
      body.addView(info, wide(6f, ViewGroup.LayoutParams.WRAP_CONTENT));

      final int accent = Theme.getColor(ColorId.fillingPositive);
      LinearLayout box = new LinearLayout(context);
      box.setOrientation(LinearLayout.HORIZONTAL);
      box.setGravity(Gravity.CENTER_VERTICAL);
      box.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
      GradientDrawable boxBg = new GradientDrawable();
      boxBg.setColor(0);
      boxBg.setCornerRadius(Screen.dp(14f));
      boxBg.setStroke(Screen.dp(2f), accent);
      box.setBackground(boxBg);
      box.addView(star(context), new LinearLayout.LayoutParams(Screen.dp(26f), Screen.dp(26f)));
      final EditText e = field[0] = new Tgx101Field(context);
      e.setBackground(null);
      e.setPadding(Screen.dp(10f), 0, 0, 0);
      e.setTextColor(Theme.textAccentColor());
      e.setHintTextColor(Theme.textDecentColor());
      e.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 22f);
      e.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      e.setInputType(InputType.TYPE_CLASS_NUMBER);
      e.setSingleLine(true);
      e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
      Tgx101SavedHomeController.cursor(e);
      // more than Telegram's limit can't be typed
      e.setFilters(new InputFilter[] {(source, start, end, dest, from, to) -> {
        String after = dest.subSequence(0, from).toString() + source.subSequence(start, end) + dest.subSequence(to, dest.length());
        return after.isEmpty() || (after.length() <= 9 && parse(after) >= 0 && parse(after) <= max) ? null : dest.subSequence(from, to);
      }});
      box.addView(e, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
      box.setOnClickListener(v -> Keyboard.show(e));
      body.addView(box, wide(14f, Screen.dp(54f)));

      LinearLayout quick = new LinearLayout(context);
      quick.setOrientation(LinearLayout.HORIZONTAL);
      final ArrayList<TextView> chips = new ArrayList<>();
      for (int amount : QUICK) {
        if (amount > max) continue;
        TextView chip = Tgx101SavedHomeController.text(context, 14f, Theme.textAccentColor(), false);
        chip.setText(String.valueOf(amount));
        chip.setTag(amount);
        chip.setGravity(Gravity.CENTER);
        Views.setClickable(chip);
        chip.setOnClickListener(v -> {
          e.setText(String.valueOf(amount));
          e.setSelection(e.length());
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Screen.dp(38f), 1f);
        if (!chips.isEmpty()) lp.leftMargin = Screen.dp(8f);
        quick.addView(chip, lp);
        chips.add(chip);
      }
      body.addView(quick, wide(12f, ViewGroup.LayoutParams.WRAP_CONTENT));

      final TextView set = Tgx101SavedHomeController.text(context, 16f, Theme.getColor(ColorId.fillingPositiveContent), true);
      set.setGravity(Gravity.CENTER);
      set.setBackground(filled(accent, 14f));
      Views.setClickable(set);
      final Runnable done = () -> {
        long value = parse(e.getText().toString());
        if (value <= 0) return;
        setStars(value);
        handle[0].dismiss();
      };
      set.setOnClickListener(v -> done.run());
      e.setOnEditorActionListener((v, action, event) -> {
        done.run();
        return true;
      });
      body.addView(set, wide(16f, Screen.dp(48f)));

      TextView cancel = Tgx101SavedHomeController.text(context, 15f, Theme.textDecentColor(), false);
      cancel.setText(Lang.getString(R.string.Cancel));
      cancel.setGravity(Gravity.CENTER);
      RippleSupport.setTransparentSelector(cancel);
      Views.setClickable(cancel);
      cancel.setOnClickListener(v -> handle[0].dismiss());
      body.addView(cancel, wide(4f, Screen.dp(44f)));

      final Runnable update = () -> {
        long value = parse(e.getText().toString());
        set.setText(Lang.getString(R.string.Tgx101PaidPostSet, Strings.buildCounter(Math.max(0, value))));
        set.setAlpha(value > 0 ? 1f : .5f);
        for (TextView chip : chips) {
          boolean on = value == (int) chip.getTag();
          chip.setBackground(filled(on ? ColorUtils.alphaColor(.2f, accent) : ColorUtils.alphaColor(.08f, Theme.textAccentColor()), 12f));
          chip.setTextColor(on ? Theme.getColor(ColorId.textNeutral) : Theme.textAccentColor());
        }
      };
      e.addTextChangedListener(new TextWatcher() {
        @Override
        public void beforeTextChanged (CharSequence s, int start, int count, int after) { }

        @Override
        public void onTextChanged (CharSequence s, int start, int before, int count) { }

        @Override
        public void afterTextChanged (Editable s) {
          update.run();
        }
      });
      e.setText(String.valueOf(Math.min(max, stars > 0 ? stars : 50)));
      e.setSelection(e.length());
      update.run();
    });
    if (field[0] != null) {
      field[0].requestFocus();
      field[0].postDelayed(() -> {
        if (!handle[0].popup.isWindowHidden()) Keyboard.show(field[0]);
      }, 120);
    }
  }

  /** @return -1 for what is no number */
  private static long parse (String s) {
    if (s.isEmpty()) return 0;
    for (int i = 0; i < s.length(); i++) if (s.charAt(i) < '0' || s.charAt(i) > '9') return -1;
    return s.length() > 18 ? Long.MAX_VALUE : Long.parseLong(s);
  }

  private static LinearLayout.LayoutParams wide (float top, int height) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
    p.topMargin = Screen.dp(top);
    return p;
  }

  private static GradientDrawable filled (int color, float radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(Screen.dp(radius));
    return d;
  }

  private static ImageView star (Context context) {
    ImageView v = new ImageView(context);
    v.setImageResource(R.drawable.baseline_star_24);
    v.setColorFilter(Tgx101Stars.GOLD);
    return v;
  }

  // The price on the photo

  private void setStars (long stars) {
    this.stars = stars;
    sendButton.tgx101SetColor(stars > 0 ? Tgx101Stars.GOLD : 0);
    if (stars <= 0) {
      if (badge != null) badge.setVisibility(View.GONE);
      return;
    }
    if (badge == null) buildBadge();
    badgeText.setText(Strings.buildCounter(stars));
    badge.setVisibility(View.VISIBLE);
  }

  private void buildBadge () {
    final Context context = c.context();
    final LinearLayout badge = this.badge = new LinearLayout(context);
    badge.setOrientation(LinearLayout.HORIZONTAL);
    badge.setGravity(Gravity.CENTER_VERTICAL);
    badge.setPadding(Screen.dp(12f), 0, 0, 0);
    badge.setBackground(filled(0xaa000000, 18f));
    badge.addView(star(context), new LinearLayout.LayoutParams(Screen.dp(18f), Screen.dp(18f)));
    badgeText = Tgx101SavedHomeController.text(context, 15f, 0xffffffff, true);
    badgeText.setPadding(Screen.dp(6f), 0, 0, 0);
    badge.addView(badgeText);
    ImageView remove = new ImageView(context);
    remove.setImageResource(R.drawable.baseline_close_18);
    remove.setColorFilter(0xffffffff);
    remove.setScaleType(ImageView.ScaleType.CENTER);
    remove.setContentDescription(Lang.getString(R.string.Tgx101PaidPostRemove));
    remove.setOnClickListener(v -> setStars(0));
    badge.addView(remove, new LinearLayout.LayoutParams(Screen.dp(38f), ViewGroup.LayoutParams.MATCH_PARENT));
    badge.setOnClickListener(v -> choose());
    FrameLayout.LayoutParams params = new me.vkryl.android.widget.FrameLayoutFix.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(36f), Gravity.TOP | Gravity.LEFT);
    params.leftMargin = Screen.dp(12f);
    content.addView(badge, params);
    // it stands on the photo's upper corner, whatever photo is in sight, and comes and goes with the bar below
    final ViewTreeObserver.OnPreDrawListener follow = () -> {
      MediaView view = shown.getValue();
      float alpha = view != null ? bar.getAlpha() : 0f;
      if (badge.getAlpha() != alpha) badge.setAlpha(alpha);
      badge.setEnabled(alpha > 0f);
      if (view != null) {
        Receiver r = view.getBaseCell().getReceiver();
        int top = Math.max(org.thunderdog.challegram.navigation.HeaderView.getSize(true), r != null ? view.getTop() + r.getTop() : 0) + Screen.dp(12f);
        if (badge.getTranslationY() != top) badge.setTranslationY(top);
      }
      return true;
    };
    badge.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override
      public void onViewAttachedToWindow (View v) {
        v.getViewTreeObserver().addOnPreDrawListener(follow);
      }

      @Override
      public void onViewDetachedFromWindow (View v) {
        v.getViewTreeObserver().removeOnPreDrawListener(follow);
      }
    });
    if (badge.getWindowToken() != null) badge.getViewTreeObserver().addOnPreDrawListener(follow);
  }
}

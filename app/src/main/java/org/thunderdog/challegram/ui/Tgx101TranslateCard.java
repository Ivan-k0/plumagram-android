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
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TranslationsManager;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.TranslationCounterDrawable;
import org.thunderdog.challegram.widget.EmojiTextView;
import org.thunderdog.challegram.widget.PopupLayout;

/**
 * A message's translation (user 2026-12-29: the old sheet came from below and stayed under the keyboard — «под пальцем, так же,
 * как и всякие разные менюшечки наши… поверх клавиатуры… тень какая-то, или ободочек»): a window of its own over the keyboard,
 * the screen dimmed behind, a card with a light edge and a shadow, so that it stands out on a dark chat. It stands where «Delete
 * the message?» does, in the middle (user 2026-12-29: at the finger «появляется слишком высоко, когда нажатие высоко… пусть будет
 * на одном уровне с окном подтверждения удаления»), and opens the same way, so it stands on the dim of the message's menu
 * (user, the same day: «было два мигания затемнения» — the menu's dim went out while the card's own came in).
 */
final class Tgx101TranslateCard {
  private static final float RADIUS = 18f, SHADOW = 18f;

  private final ViewController<?> c;
  private final TranslationsManager.Translatable source;
  private final TdApi.FormattedText original;
  private final boolean canCopy;
  private final TranslationsManager translations;
  private final PopupLayout popup;
  private final FrameLayout root;
  private final LinearLayout card;
  private final TextView title, subtitle, text;
  private final ImageView toggle;
  private TdApi.FormattedText shown;
  private boolean dismissing;

  Tgx101TranslateCard (ViewController<?> c, TranslationsManager.Translatable source, boolean canCopy) {
    this.c = c;
    this.source = source;
    this.canCopy = canCopy;
    this.original = this.shown = source.getTextToTranslate();
    final Context context = c.context();

    popup = new PopupLayout(context);
    popup.init(true); // no setNeedRootInsets(): a window of its own, over the keyboard
    popup.setNeedFullScreen(true);
    popup.tgx101SetStrongDim(true);

    root = new FrameLayout(context);
    root.setOnClickListener(v -> dismiss());

    card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(new CardDrawable());
    final int shadow = Screen.dp(SHADOW);
    card.setPadding(shadow, shadow, shadow, shadow + Screen.dp(4f));
    card.setClickable(true);

    LinearLayout header = new LinearLayout(context);
    header.setOrientation(LinearLayout.HORIZONTAL);
    header.setGravity(Gravity.CENTER_VERTICAL);
    header.setPadding(Screen.dp(18f), Screen.dp(8f), Screen.dp(6f), Screen.dp(4f));
    LinearLayout names = new LinearLayout(context);
    names.setOrientation(LinearLayout.VERTICAL);
    names.setPadding(0, Screen.dp(4f), 0, Screen.dp(4f));
    Views.setClickable(names);
    names.setOnClickListener(v -> chooseLanguage());
    title = Tgx101SavedHomeController.text(context, 16f, Theme.textAccentColor(), true);
    title.setSingleLine(true);
    title.setEllipsize(TextUtils.TruncateAt.END);
    subtitle = Tgx101SavedHomeController.text(context, 13f, Theme.textDecentColor(), false);
    subtitle.setSingleLine(true);
    subtitle.setEllipsize(TextUtils.TruncateAt.END);
    title.setCompoundDrawablesWithIntrinsicBounds(null, null, org.thunderdog.challegram.support.ViewSupport.getDrawableFilter(context,
      R.drawable.baseline_keyboard_arrow_down_20, new android.graphics.PorterDuffColorFilter(Theme.iconColor(), android.graphics.PorterDuff.Mode.SRC_IN)), null); // the languages are behind it
    names.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    names.addView(subtitle);
    header.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    toggle = icon(context, R.drawable.baseline_translate_24, v -> toggleOriginal());
    header.addView(toggle, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
    if (canCopy) {
      ImageView copy = icon(context, R.drawable.baseline_content_copy_24, v -> UI.copyText(TD.toCopyText(shown), R.string.CopiedText));
      copy.setContentDescription(Lang.getString(R.string.TranslationCopy));
      header.addView(copy, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
    }
    card.addView(header);

    text = new EmojiTextView(context);
    text.setTextColor(Theme.textAccentColor());
    text.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular()); // the chat's own font
    text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, Settings.instance().getChatFontSize());
    text.setLineSpacing(Screen.dp(2f), 1f);
    text.setPadding(Screen.dp(18f), Screen.dp(2f), Screen.dp(18f), Screen.dp(14f));
    if (canCopy) text.setTextIsSelectable(true);
    final int maxHeight = Math.round(Screen.currentHeight() * .5f);
    ScrollView scroll = new ScrollView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
      }
    };
    scroll.setVerticalFadingEdgeEnabled(true);
    scroll.addView(text);
    card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    int width = Math.min(Screen.dp(420f), Screen.currentWidth() - Screen.dp(24f)) + shadow * 2;
    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
    params.leftMargin = params.rightMargin = -shadow;
    root.addView(card, params);
    root.setClipChildren(false);

    translations = new TranslationsManager(c.tdlib(), source, this::onStatus, this::onResult, error -> subtitle.setText(error));
    translations.saveCachedTextLanguage(original.text, source.getOriginalMessageLanguage());
  }

  private static ImageView icon (Context context, int res, View.OnClickListener click) {
    ImageView v = new ImageView(context);
    v.setImageResource(res);
    v.setColorFilter(Theme.iconColor());
    v.setScaleType(ImageView.ScaleType.CENTER);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(v);
    Views.setClickable(v);
    v.setOnClickListener(click);
    return v;
  }

  /** @param gone the window has closed, whatever closed it */
  void show (Runnable gone) {
    popup.setDismissListener(p -> {
      dismissing = true; // whatever closed it
      gone.run();
    });
    setText(original);
    onStatus(TranslationCounterDrawable.TRANSLATE_STATUS_DEFAULT, false);
    translations.requestTranslation(Lang.getDefaultLanguageToTranslateV2(source.getOriginalMessageLanguage()));
    popup.showAnimatedPopupView(root, new PopupLayout.AnimatedPopupProvider() {
      private android.animation.ValueAnimator animator;
      private float factor;

      private void apply (float f) {
        factor = f;
        card.setAlpha(Math.min(1f, f * 1.6f));
        card.setScaleX(.9f + .1f * f);
        card.setScaleY(.9f + .1f * f);
        popup.setRevealFactor(f);
      }

      private void run (float to, long duration, android.animation.TimeInterpolator curve, Runnable end) {
        if (animator != null) animator.cancel();
        animator = android.animation.ValueAnimator.ofFloat(factor, to);
        animator.setDuration(duration);
        animator.setInterpolator(curve);
        animator.addUpdateListener(a -> apply((float) a.getAnimatedValue()));
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
          @Override
          public void onAnimationEnd (android.animation.Animator animation) {
            end.run();
          }
        });
        animator.start();
      }

      @Override
      public void prepareShowAnimation () {
        apply(0f);
      }

      @Override
      public void launchShowAnimation (PopupLayout p) {
        run(1f, 240, PopupLayout.TGX101_IN_CURVE, () -> { if (!dismissing) p.onCustomShowComplete(); });
      }

      @Override
      public boolean launchHideAnimation (PopupLayout p, me.vkryl.android.animator.FactorAnimator originalAnimator) {
        dismissing = true;
        run(0f, 200, PopupLayout.TGX101_OUT_CURVE, p::onCustomHideAnimationComplete);
        return true;
      }
    });
    org.thunderdog.challegram.Tgx101Diag.mark("translate card: opened, " + original.text.length() + " chars");
  }

  void dismiss () {
    if (dismissing) return;
    dismissing = true;
    popup.hideWindow(true);
  }

  private boolean known (@Nullable String code) {
    return !language(code).equals(Lang.getString(R.string.TranslateLangUnknown));
  }

  private String language (@Nullable String code) {
    return Lang.getLanguageName(code, Lang.getString(R.string.TranslateLangUnknown));
  }

  private void onStatus (int status, boolean animated) {
    final String from = source.getOriginalMessageLanguage(), to = translations.getCurrentTranslatedLanguage();
    if (status == TranslationCounterDrawable.TRANSLATE_STATUS_LOADING) {
      title.setText(Lang.getString(R.string.TranslatingTo, language(to)));
      subtitle.setText(Lang.getString(R.string.TranslateWait));
      text.animate().alpha(.45f).setDuration(120).start();
    } else {
      text.animate().alpha(1f).setDuration(120).start();
      if (status == TranslationCounterDrawable.TRANSLATE_STATUS_SUCCESS) {
        title.setText(language(to));
        // a language nobody recognised is not worth a line («Translated from Unknown»)
        subtitle.setText(known(from) ? Lang.getString(R.string.TranslatedFrom, language(from)) : Lang.getString(R.string.Translation));
      } else if (status == TranslationCounterDrawable.TRANSLATE_STATUS_ERROR) {
        title.setText(Lang.getString(R.string.TranslationFailed));
        subtitle.setText(Lang.getString(R.string.TranslateTryAgain));
      } else {
        title.setText(known(from) ? language(from) : Lang.getString(R.string.TranslateOriginal));
        subtitle.setText(known(from) ? Lang.getString(R.string.TranslateOriginal) : Lang.getString(R.string.TranslateLangUnknown));
      }
    }
    toggle.setColorFilter(Theme.getColor(status == TranslationCounterDrawable.TRANSLATE_STATUS_SUCCESS ? ColorId.iconActive : ColorId.icon));
  }

  private void onResult (@Nullable TdApi.FormattedText result) {
    if (dismissing) return;
    shown = result != null ? result : original;
    setText(shown);
  }

  private void setText (TdApi.FormattedText value) {
    CharSequence display = TD.toDisplayCharSequence(value);
    android.text.SpannableString links = null;
    if (value.entities != null) for (TdApi.TextEntity e : value.entities) {
      final String url = e.type.getConstructor() == TdApi.TextEntityTypeTextUrl.CONSTRUCTOR ? ((TdApi.TextEntityTypeTextUrl) e.type).url :
        e.type.getConstructor() == TdApi.TextEntityTypeUrl.CONSTRUCTOR ? value.text.substring(e.offset, e.offset + e.length) : null;
      if (url == null) continue;
      if (links == null) links = new android.text.SpannableString(display);
      links.setSpan(new android.text.style.ClickableSpan() {
        @Override
        public void onClick (@NonNull View widget) {
          dismiss();
          c.openLinkAlert(url, null); // shows the address first when it hides behind words
        }

        @Override
        public void updateDrawState (@NonNull android.text.TextPaint paint) {
          paint.setColor(Theme.getColor(ColorId.textLink));
        }
      }, e.offset, e.offset + e.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    text.setText(links != null ? links : display);
    if (links != null) text.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
  }

  private void toggleOriginal () {
    if (translations.getCurrentTranslatedLanguage() != null) {
      translations.stopTranslation();
    } else {
      translations.requestTranslation(translations.getLastTranslatedLanguage());
    }
  }

  private void chooseLanguage () {
    TranslationControllerV2.LanguageSelectorPopup languages = new TranslationControllerV2.LanguageSelectorPopup(c.context(), null, translations::requestTranslation, translations.getCurrentTranslatedLanguage(), source.getOriginalMessageLanguage());
    int[] at = new int[2];
    title.getLocationOnScreen(at);
    int y = Math.max(Screen.getStatusBarHeight(), Math.min(at[1], Screen.currentHeight() - Screen.dp(TranslationControllerV2.LanguageSelectorPopup.HEIGHT + 64)));
    FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) languages.languageRecyclerWrap.getLayoutParams();
    params.gravity = Gravity.TOP | Gravity.LEFT;
    languages.languageRecyclerWrap.setTranslationX(Math.max(0, at[0] - Screen.dp(16f)));
    languages.languageRecyclerWrap.setTranslationY(y);
    languages.show();
  }

  /** The card with its edge and shadow. Drawn by itself: some firmwares (Vivo) give an elevation shadow square corners */
  private static final class CardDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    @Override
    public void draw (@NonNull Canvas canvas) {
      final int shadow = Screen.dp(SHADOW);
      final float radius = Screen.dp(RADIUS);
      android.graphics.Rect b = getBounds();
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(0xff000000);
      // rings of a weak black over each other: darker to the card, nothing at the outside
      final int rings = 9;
      paint.setAlpha(Theme.isDark() ? 16 : 7);
      for (int i = 0; i < rings; i++) {
        float d = shadow * (1f - (float) i / rings) * .9f;
        rect.set(b.left + shadow - d, b.top + shadow - d + Screen.dp(3f), b.right - shadow + d, b.bottom - shadow + d + Screen.dp(3f));
        canvas.drawRoundRect(rect, radius + d, radius + d, paint);
      }
      rect.set(b.left + shadow, b.top + shadow, b.right - shadow, b.bottom - shadow);
      paint.setColor(Theme.getColor(ColorId.filling));
      canvas.drawRoundRect(rect, radius, radius, paint);
      final float line = Theme.tgx101WindowEdgeWidth();
      rect.inset(line / 2f, line / 2f);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(line);
      paint.setColor(Theme.tgx101WindowEdge(Theme.isDark()));
      canvas.drawRoundRect(rect, radius - line / 2f, radius - line / 2f, paint);
    }

    @Override
    public void setAlpha (int alpha) { }

    @Override
    public void setColorFilter (@Nullable ColorFilter colorFilter) { }

    @Override
    public int getOpacity () {
      return PixelFormat.TRANSLUCENT;
    }
  }
}

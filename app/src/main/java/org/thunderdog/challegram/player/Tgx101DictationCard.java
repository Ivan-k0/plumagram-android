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
package org.thunderdog.challegram.player;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.dictation.Tgx101Asr;
import org.thunderdog.challegram.dictation.Tgx101LiveDictation;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-11, the reference's voice input): above the bar of a locked voice recording — the text being
 * dictated (the words that may still change in the link color), the language of speech and «Send» as text. While the
 * recording is paused the text can be changed by hand.
 */
public final class Tgx101DictationCard extends LinearLayout {
  public interface Callback {
    void onSendAsText (String text);
    /** the tick in the corner was changed by hand */
    void onAttachChanged (View tick, boolean attach);
    /** the text in {@code to}; {@code done} gets the translation (null: failed) on the main thread */
    void translate (String text, String to, me.vkryl.core.lambda.RunnableData<String> done);
  }

  /** the languages «Translate» offers (user 2026-12-11: translation is its own button, the language pill doesn't translate) */
  private static final String[] TRANSLATE_TO = {"en", "ru", "uk", "de", "fr", "es", "it", "pl", "tr", "pt"};

  private final LinearLayout chips;
  private final FrameLayout langRow; // (user 2026-12-11 «язык… плавная анимация выезжания или вообще лучше списком»): a list
  private final ScrollView langScroll;
  private final LinearLayout langList;
  private final TextView langChip, translateChip, sendChip;
  private String translateTo, translatedFrom = "", translation;
  private boolean translating;
  private boolean listForTranslation;
  private final ScrollView scroll;
  private final EditText field;
  private final Callback callback;
  private Tgx101LiveDictation dictation;
  private boolean setting, editable;

  public Tgx101DictationCard (Context context, Callback callback) {
    super(context);
    this.callback = callback;
    setOrientation(VERTICAL);
    setClipToPadding(false);
    setClipChildren(false);
    setPadding(0, Screen.dp(4f), 0, Screen.dp(6f));

    chips = new LinearLayout(context);
    chips.setOrientation(HORIZONTAL);
    chips.setClipToPadding(false);
    chips.setPadding(0, Screen.dp(2f), 0, Screen.dp(6f));
    langChip = chip(context, R.drawable.baseline_language_24);
    langChip.setOnClickListener(v -> showLanguages(true, false));
    translateChip = chip(context, R.drawable.baseline_translate_24);
    translateChip.setPadding(Screen.dp(9f), 0, Screen.dp(9f), 0);
    translateChip.setCompoundDrawablePadding(0);
    translateChip.setOnClickListener(v -> showLanguages(true, true));
    sendChip = chip(context, R.drawable.tgx101_send_text_24);
    sendChip.setVisibility(GONE);
    sendChip.setText(Lang.getString(R.string.Tgx101DictationSend));
    sendChip.setOnClickListener(v -> {
      String text = typedText();
      if (!text.isEmpty()) callback.onSendAsText(text);
    });
    chips.addView(langChip);
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    tp.leftMargin = Screen.dp(8f);
    chips.addView(translateChip, tp);
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    sp.leftMargin = Screen.dp(8f);
    chips.addView(sendChip, sp);
    // (11.12: «Отправить» was cut off at the card's width) the chips may go on over the pause button's column
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    addView(chips, cp);

    // the list stands where the chips were, in one glass box like theirs, and grows up from the chip's line
    langRow = new FrameLayout(context);
    langRow.setVisibility(GONE);
    langRow.setClipChildren(false);
    langRow.setPadding(0, Screen.dp(2f), 0, Screen.dp(6f));
    langScroll = new ScrollView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        // five and a half rows at most: the half shows there is more
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Screen.dp(44f * 5.5f + 8f), MeasureSpec.AT_MOST));
      }
    };
    langScroll.setVerticalScrollBarEnabled(false);
    langScroll.setOverScrollMode(OVER_SCROLL_NEVER);
    langList = new LinearLayout(context);
    langList.setOrientation(VERTICAL);
    langList.setPadding(0, Screen.dp(4f), 0, Screen.dp(4f));
    langScroll.addView(langList);
    langRow.addView(langScroll, new FrameLayout.LayoutParams(Screen.dp(220f), ViewGroup.LayoutParams.WRAP_CONTENT));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    addView(langRow, lp);

    scroll = new ScrollView(context) {
      private int shown = -1, from, to;
      private android.animation.ValueAnimator grow;

      // (user 2026-12-11 «сильно резко поднимается… должно так же плавно раскрываться»): a new line opens the box over
      // 180 ms instead of at once
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Screen.dp(168f), MeasureSpec.AT_MOST));
        int target = getMeasuredHeight();
        if (shown < 0 || getVisibility() != VISIBLE || !isShown()) {
          shown = target;
        } else if (target != to || grow == null) {
          if (target != shown) {
            if (grow != null) grow.cancel();
            from = shown;
            to = target;
            grow = android.animation.ValueAnimator.ofFloat(0f, 1f);
            // (user 2026-12-11 «в эталоне намного всё мягче»: there a new line opens over ~9 frames, here it took 3)
            // (2026-12-13, frames of the official app on the same phone): the same curve, a line opens over ~280 ms on a
            // 0.5× animation scale (3 px a frame at the start), ours took ~140 — twice the time
            grow.setDuration(560);
            grow.setInterpolator(new android.view.animation.DecelerateInterpolator(1.3f));
            grow.addUpdateListener(a -> {
              shown = Math.round(from + (to - from) * (float) a.getAnimatedValue());
              requestLayout();
            });
            grow.start();
          }
          to = target;
        }
        setMeasuredDimension(getMeasuredWidth(), shown);
      }
    };
    scroll.setVerticalScrollBarEnabled(false);
    // (user 2026-12-11 «куда там текст уходит выше?») the lines scrolled away fade out under the top edge
    scroll.setVerticalFadingEdgeEnabled(true);
    scroll.setFadingEdgeLength(Screen.dp(22f));
    scroll.setOverScrollMode(OVER_SCROLL_NEVER);
    scroll.setBackground(round(Screen.dp(20f)));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      scroll.setElevation(Screen.dp(2f));
      scroll.setClipToOutline(true);
    }
    field = new SelectableField(context);
    field.setBackground(null);
    field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
    field.setTypeface(Fonts.getRobotoRegular());
    field.setTextColor(Theme.textAccentColor());
    field.setHintTextColor(Theme.textDecentColor());
    field.setHint(Lang.getString(R.string.Tgx101DictationHint));
    field.setPadding(Screen.dp(16f), Screen.dp(11f), Screen.dp(16f), Screen.dp(11f));
    field.setMinHeight(Screen.dp(44f));
    field.setGravity(Gravity.TOP | Gravity.LEFT);
    field.setLineSpacing(Screen.dp(1f), 1f);
    org.thunderdog.challegram.widget.Tgx101CursorDrawable.apply(field); // the app's cursor, as in the message field
    ((SelectableField) field).setUp();
    setEditable(false);
    field.setOnTouchListener((v, e) -> {
      if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && editable) touched = true;
      return false;
    });
    field.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
      @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }
      @Override
      public void afterTextChanged (Editable s) {
        if (!setting && dictation != null) dictation.setEdited();
        updateSend();
      }
    });
    scroll.addView(field, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    fp.rightMargin = Screen.dp(60f); // the pause button stands there
    addView(scroll, fp);
    attach = new AttachTick(context);
    attach.setVisibility(INVISIBLE);
    attach.setOnClickListener(v -> {
      final boolean on = !attachText();
      org.thunderdog.challegram.unsorted.Settings.instance().pmc().putBoolean(KEY_ATTACH, on);
      attach.set(on, true);
      callback.onAttachChanged(attach, on);
    });
    // over the text box's bottom corner, wherever its growing leaves it; takes no height of its own
    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Screen.dp(TICK_BOX), Screen.dp(TICK_BOX));
    ap.topMargin = -Screen.dp(TICK_BOX);
    ap.gravity = Gravity.RIGHT;
    ap.rightMargin = Screen.dp(60f);
    addView(attach, ap);
    updateSend();
  }

  // (user 2027-01-02 «будем делать галочку, как в официальном»): a round tick in the corner of the text — ticked, the text goes
  // with the voice, as its caption: one message, seen in any app. The choice is kept. Off at first: what was heard may be
  // wrong, and everyone in the chat sees a caption

  private static final String KEY_ATTACH = "tgx101_voice_with_text";
  private static final float TICK_BOX = 44f, TICK_RADIUS = 11.5f;
  private final AttachTick attach;
  private boolean attachAllowed = true;

  private static boolean attachText () {
    return org.thunderdog.challegram.unsorted.Settings.instance().pmc().getBoolean(KEY_ATTACH, false);
  }

  /** false: a voice that can't have a caption */
  public void setAttachAllowed (boolean allowed) {
    if (attachAllowed == allowed) return;
    attachAllowed = allowed;
    updateSend();
  }

  /** the text that goes with the voice, null — none does; {@code ""}: the words as the dictation has them at the end */
  public @Nullable String textToAttach () {
    if (!attachAllowed || dictation == null || !attachText()) return null;
    return translateTo != null || dictation.isEdited() ? typedText() : "";
  }

  private static final class AttachTick extends View {
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path tick = new android.graphics.Path(), drawn = new android.graphics.Path();
    private final android.graphics.PathMeasure measure;
    private float on;
    private @Nullable android.animation.ValueAnimator animator;

    AttachTick (Context context) {
      super(context);
      tick.moveTo(-Screen.dp(5f), Screen.dp(.4f));
      tick.lineTo(-Screen.dp(1.6f), Screen.dp(3.7f));
      tick.lineTo(Screen.dp(5.2f), -Screen.dp(3.4f));
      measure = new android.graphics.PathMeasure(tick, false);
      setContentDescription(Lang.getString(R.string.Tgx101VoiceWithText));
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        setElevation(Screen.dp(3f)); // over the text box
        setOutlineProvider(null);
      }
      pressable(this);
    }

    void set (boolean checked, boolean animated) {
      if (animator != null) animator.cancel();
      animator = null;
      setSelected(checked);
      final float to = checked ? 1f : 0f;
      if (!animated || on == to) {
        on = to;
        invalidate();
        return;
      }
      android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(on, to);
      a.setDuration(checked ? 260 : 180);
      a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f));
      a.addUpdateListener(v -> {
        on = (float) v.getAnimatedValue();
        invalidate();
      });
      animator = a;
      a.start();
    }

    @Override
    public void onInitializeAccessibilityNodeInfo (android.view.accessibility.AccessibilityNodeInfo info) {
      super.onInitializeAccessibilityNodeInfo(info);
      info.setClassName("android.widget.CheckBox");
      info.setCheckable(true);
      info.setChecked(isSelected());
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      final float r = Screen.dp(TICK_RADIUS);
      c.save();
      c.translate(getWidth() / 2f, getHeight() / 2f);
      if (on < 1f) {
        paint.setStyle(android.graphics.Paint.Style.STROKE);
        paint.setStrokeWidth(Screen.dp(1.5f));
        paint.setColor(me.vkryl.core.ColorUtils.alphaColor(.6f * (1f - on), Theme.iconColor()));
        c.drawCircle(0, 0, r - Screen.dp(.75f), paint);
      }
      if (on > 0f) {
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(me.vkryl.core.ColorUtils.alphaColor(on, Theme.getColor(org.thunderdog.challegram.theme.ColorId.circleButtonRegular)));
        c.drawCircle(0, 0, r * (.5f + .5f * on), paint);
        final float way = Math.max(0f, (on - .3f) / .7f);
        if (way > 0f) {
          drawn.rewind();
          drawn.moveTo(0, 0); // old Androids draw nothing of a bare segment otherwise
          drawn.rewind();
          measure.getSegment(0, measure.getLength() * way, drawn, true);
          paint.setStyle(android.graphics.Paint.Style.STROKE);
          paint.setStrokeWidth(Screen.dp(2f));
          paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
          paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
          paint.setColor(Theme.getColor(org.thunderdog.challegram.theme.ColorId.circleButtonRegularIcon));
          c.drawPath(drawn, paint);
        }
      }
      c.restore();
    }
  }

  private static GradientDrawable round (int radius) {
    GradientDrawable d = new GradientDrawable();
    d.setCornerRadius(radius);
    // (memory «окна не цвета фона») a step off the chat's filling, as the input bar
    d.setColor(Theme.tgx101WindowColor()); // (user 2026-12-30) one ground with the menus while a voice is recorded, and their line
    d.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    return d;
  }

  private TextView chip (Context context, int icon) {
    TextView v = new TextView(context);
    v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    v.setTypeface(Fonts.getRobotoMedium());
    v.setTextColor(Theme.textAccentColor());
    v.setGravity(Gravity.CENTER_VERTICAL);
    v.setSingleLine(true);
    v.setMinHeight(Screen.dp(38f));
    v.setPadding(Screen.dp(icon != 0 ? 10f : 14f), 0, Screen.dp(14f), 0);
    v.setBackground(round(Screen.dp(19f)));
    if (icon != 0) {
      Drawable d = context.getResources().getDrawable(icon).mutate();
      int s = Screen.dp(20f);
      d.setBounds(0, 0, s, s);
      d.setColorFilter(new PorterDuffColorFilter(Theme.iconColor(), PorterDuff.Mode.SRC_IN));
      v.setCompoundDrawables(d, null, null, null);
      v.setCompoundDrawablePadding(Screen.dp(6f));
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) v.setElevation(Screen.dp(2f));
    v.setClickable(true);
    pressable(v);
    return v;
  }

  /** (user 2026-12-11 «красивая анимация нажатия») pressed in, springs back */
  @SuppressWarnings("ClickableViewAccessibility")
  private static void pressable (View v) {
    v.setOnTouchListener((view, e) -> {
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_DOWN:
          view.animate().scaleX(.92f).scaleY(.92f).setDuration(90).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
          break;
        case android.view.MotionEvent.ACTION_UP:
        case android.view.MotionEvent.ACTION_CANCEL:
          view.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2.5f)).start();
          break;
      }
      return false;
    });
  }

  /**
   * (user 2026-12-11 «как будто из нашего поля появляется ещё одно поле»): the text box grows up out of the bar —
   * {@code fromBelow}: how far below its place the bar's top is — and the chips come after it, one by one.
   */
  public void playIntro (float fromBelow) {
    scroll.animate().cancel();
    scroll.setPivotX(scroll.getWidth() / 2f);
    scroll.setPivotY(scroll.getHeight() > 0 ? scroll.getHeight() : Screen.dp(44f));
    scroll.setTranslationY(fromBelow);
    scroll.setScaleY(.3f);
    scroll.setScaleX(.97f);
    scroll.setAlpha(0f);
    scroll.animate().translationY(0f).scaleY(1f).scaleX(1f).alpha(1f).setStartDelay(0).setDuration(340)
      .setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, .9f, .25f, 1f)).start();
    field.setAlpha(0f);
    field.animate().alpha(1f).setStartDelay(140).setDuration(200).start();
    playChips(150);
    attach.animate().cancel();
    attach.setAlpha(0f);
    attach.setScaleX(1f);
    attach.setScaleY(1f);
    if (attach.getVisibility() == VISIBLE) attach.animate().alpha(1f).setStartDelay(200).setDuration(180).start();
  }

  private void playChips (long delay) {
    View[] v = {langChip, translateChip, sendChip};
    for (int i = 0; i < v.length; i++) {
      v[i].animate().cancel();
      v[i].setAlpha(0f);
      v[i].setTranslationY(Screen.dp(10f));
      v[i].setScaleX(.9f);
      v[i].setScaleY(.9f);
      v[i].animate().alpha(v[i] == sendChip && !hasText() ? 0f : 1f).translationY(0f).scaleX(1f).scaleY(1f)
        .setStartDelay(delay + i * 50L).setDuration(240).setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();
    }
  }

  private boolean hasText () {
    return typedText().length() > 0;
  }

  /**
   * (user 2026-12-11 «пузырёк такой же формы, как наше поле ввода; если классика — оставляю таким же»): with the
   * floating field the text box is the field's own glass and shape ({@code fieldLook}); null — the classic round box
   */
  public interface Look {
    android.graphics.drawable.Drawable make (View view);
  }

  private @Nullable Look look;

  public void setFieldLook (@Nullable Look look) {
    this.look = look;
    styleBox(scroll, Screen.dp(20f), 2f);
    // (user 2026-12-11 «если включено стекло… как и кнопки, которые вверху — всё в едином стиле поля ввода») the chips too
    // (user 2026-12-21 «тень к плашкам наверху»): the chips get the card's own soft shadow (drawChipShadows), not elevation
    styleBox(langChip, Screen.dp(19f), 0f);
    styleBox(translateChip, Screen.dp(19f), 0f);
    styleBox(sendChip, Screen.dp(19f), 0f);
    styleBox(langScroll, Screen.dp(19f), 2f);
  }

  // (user 2026-12-12 «кнопка текстом не была прозрачной», log 01:02:05): a glass box draws what lies under it when it
  // draws — «As text» came in while the keyboard was up, the card then went down with the keyboard, and the chip kept the
  // glass of its old place (only alpha and scale animate, nothing drew it again). Before each frame: a box that moved draws again
  private final int[] glassLoc = new int[2];
  private final java.util.WeakHashMap<View, Long> glassPlaces = new java.util.WeakHashMap<>();
  private final android.view.ViewTreeObserver.OnPreDrawListener glassFollow = this::followGlass;

  private boolean followGlass () {
    if (look == null || !isShown()) return true;
    for (View v : new View[] {scroll, langChip, translateChip, sendChip, langScroll}) {
      if (v.getVisibility() != VISIBLE || v.getWidth() == 0) continue;
      v.getLocationInWindow(glassLoc);
      long place = ((long) glassLoc[0] << 32) | (glassLoc[1] & 0xffffffffL);
      Long was = glassPlaces.put(v, place);
      if (was == null || was != place) v.invalidate();
    }
    return true;
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    getViewTreeObserver().addOnPreDrawListener(glassFollow);
  }

  @Override
  protected void onDetachedFromWindow () {
    getViewTreeObserver().removeOnPreDrawListener(glassFollow);
    glassPlaces.clear();
    stopHaze();
    super.onDetachedFromWindow();
  }

  // (user 2026-12-21 «окошко сливается с пузырями… выделить… тонкая дымка в цвет темы, как кнопка отправить»; the Mac app's
  // frames: a white box with a thin light edge glowing inward): a thin line of the record button's colour round the text box,
  // fading inward and a little outward, breathing slowly. Plain strokes (no blur filter: Android 4 and no layer), drawn by the
  // card with the box's own move, scale and alpha, so it rises with it
  private static final long HAZE_PERIOD_MS = 2600;
  private final android.graphics.Paint hazePaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  private final android.graphics.RectF hazeRect = new android.graphics.RectF();
  private @Nullable android.animation.ValueAnimator hazeBreath;
  private float hazeB;

  // started by drawing, not by being attached: the card waits hidden in every open chat, and the endless animation woke
  // the main thread at each frame of the screen there (night run 2026-12-24: 128 wakeups a second at rest)
  private void startHaze () {
    if (hazeBreath != null) return;
    hazePaint.setStyle(android.graphics.Paint.Style.STROKE);
    hazeBreath = android.animation.ValueAnimator.ofFloat(0f, 1f);
    hazeBreath.setDuration(HAZE_PERIOD_MS);
    hazeBreath.setRepeatCount(android.animation.ValueAnimator.INFINITE);
    hazeBreath.setInterpolator(new android.view.animation.LinearInterpolator());
    hazeBreath.addUpdateListener(a -> {
      if (!isShown()) {
        stopHaze(); // the next draw starts it again
        return;
      }
      hazeB = (float) (.5 - .5 * Math.cos(2 * Math.PI * (float) a.getAnimatedValue()));
      if (scroll.getVisibility() == VISIBLE && scroll.getAlpha() > 0f) invalidate();
    });
    hazeBreath.start();
  }

  private void stopHaze () {
    if (hazeBreath != null) {
      hazeBreath.cancel();
      hazeBreath = null;
    }
  }

  private float hazeRadius () {
    float r = Screen.dp(20f);
    if (look != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && scroll.getOutlineProvider() != null) {
      android.graphics.Outline o = new android.graphics.Outline();
      scroll.getOutlineProvider().getOutline(scroll, o);
      if (o.getRadius() > 0f) r = o.getRadius();
    }
    return Math.min(r, scroll.getHeight() / 2f);
  }

  /** {@code inner}: the line and the glow inside, drawn over the box; else the faint haze outside, under it */
  private void drawHaze (android.graphics.Canvas c, boolean inner) {
    if (scroll.getVisibility() != VISIBLE || scroll.getWidth() == 0 || scroll.getHeight() == 0) return;
    float alpha = scroll.getAlpha();
    if (alpha <= 0f) return;
    int color = Theme.getColor(org.thunderdog.challegram.theme.ColorId.circleButtonRegular);
    float k = alpha * (Theme.isDark() ? 1.3f : 1f);
    float r = hazeRadius(), w = Screen.dp(1.5f);
    hazePaint.setStrokeWidth(w);
    int save = c.save();
    c.translate(scroll.getLeft(), scroll.getTop());
    c.concat(scroll.getMatrix());
    float W = scroll.getWidth(), H = scroll.getHeight();
    if (inner) {
      // the edge line, then the glow going in
      float[] at = {.5f, 1.5f, 2.5f, 3.5f};
      float[] as = {.80f - .15f * hazeB, .30f + .10f * hazeB, .15f + .07f * hazeB, .06f + .04f * hazeB};
      for (int i = 0; i < at.length; i++) strokeRound(c, at[i] * w, r, W, H, color, as[i] * k);
    } else {
      float[] at = {-.5f, -1.5f, -2.5f, -3.5f};
      float[] as = {.20f + .10f * hazeB, .11f + .07f * hazeB, .06f + .04f * hazeB, .025f + .02f * hazeB};
      for (int i = 0; i < at.length; i++) strokeRound(c, at[i] * w, r, W, H, color, as[i] * k);
    }
    c.restoreToCount(save);
  }

  private void strokeRound (android.graphics.Canvas c, float inset, float r, float w, float h, int color, float a) {
    if (a <= 0f) return;
    hazePaint.setColor(me.vkryl.core.ColorUtils.alphaColor(Math.min(1f, a), color));
    hazeRect.set(inset, inset, w - inset, h - inset);
    float rr = Math.max(0f, r - inset);
    c.drawRoundRect(hazeRect, rr, rr, hazePaint);
  }

  // (user 2026-12-21 «давай лёгкую… тень, не дымку»; vivo 14:28 «двойной пузырь какой-то… просто лёгкая дымка сзади»): the
  // thin rings read as a second outline — now a real soft shadow: a blurred pill drawn once per chip size in software (blur
  // works there on every Android), its middle cut out so nothing shows through a glass chip, laid behind the chip
  private final java.util.HashMap<Long, android.graphics.Bitmap> chipShadows = new java.util.HashMap<>();
  private final android.graphics.Paint chipShadowPaint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
  private boolean chipShadowsDark;

  private @Nullable android.graphics.Bitmap chipShadow (int w, int h, boolean dark) {
    if (dark != chipShadowsDark) {
      chipShadows.clear();
      chipShadowsDark = dark;
    }
    long key = ((long) w << 32) | (h & 0xffffffffL);
    android.graphics.Bitmap b = chipShadows.get(key);
    if (b != null) return b;
    int pad = Screen.dp(12f), dy = Screen.dp(2f);
    try {
      b = android.graphics.Bitmap.createBitmap(w + pad * 2, h + pad * 2, android.graphics.Bitmap.Config.ARGB_8888);
    } catch (Throwable t) {
      return null;
    }
    android.graphics.Canvas c = new android.graphics.Canvas(b);
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    p.setColor(me.vkryl.core.ColorUtils.alphaColor(dark ? .45f : .16f, 0xff000000));
    p.setMaskFilter(new android.graphics.BlurMaskFilter(Screen.dp(7f), android.graphics.BlurMaskFilter.Blur.NORMAL));
    float r = h / 2f;
    android.graphics.RectF rect = new android.graphics.RectF(pad, pad + dy, pad + w, pad + h + dy);
    c.drawRoundRect(rect, r, r, p);
    android.graphics.Paint clear = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    clear.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
    rect.set(pad, pad, pad + w, pad + h);
    c.drawRoundRect(rect, r, r, clear);
    chipShadows.put(key, b);
    return b;
  }

  private void drawChipShadows (android.graphics.Canvas c) {
    if (chips.getVisibility() != VISIBLE || chips.getAlpha() <= 0f) return;
    boolean dark = Theme.isDark();
    int pad = Screen.dp(12f);
    for (View v : new View[] {langChip, translateChip, sendChip}) {
      if (v.getVisibility() != VISIBLE || v.getWidth() == 0) continue;
      float alpha = chips.getAlpha() * v.getAlpha();
      if (alpha <= 0f) continue;
      android.graphics.Bitmap b = chipShadow(v.getWidth(), v.getHeight(), dark);
      if (b == null) continue;
      int save = c.save();
      c.translate(chips.getLeft(), chips.getTop());
      c.concat(chips.getMatrix());
      c.translate(v.getLeft(), v.getTop());
      c.concat(v.getMatrix());
      chipShadowPaint.setAlpha(Math.round(255 * Math.min(1f, alpha)));
      c.drawBitmap(b, -pad, -pad, chipShadowPaint);
      c.restoreToCount(save);
    }
  }

  @Override
  protected void dispatchDraw (android.graphics.Canvas canvas) {
    startHaze();
    drawChipShadows(canvas);
    drawHaze(canvas, false);
    super.dispatchDraw(canvas);
    drawHaze(canvas, true);
  }

  private void styleBox (View v, int classicRadius, float classicElevation) {
    v.setBackground(look != null ? look.make(v) : round(classicRadius));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      v.setElevation(look != null ? 0 : Screen.dp(classicElevation));
      v.setClipToOutline(true);
      v.invalidateOutline();
    }
  }

  public View textBox () {
    return scroll;
  }

  private @Nullable java.util.List<int[]> keptMs;
  private int keptKey;

  /**
   * (user 2026-12-11 «обрезаю аудио, а текст не укоротился»): the pieces of the voice left after trimming, in ms —
   * the text shows only the words said in them (unless the text was changed by hand); null: all of it
   */
  public void setKept (@Nullable java.util.List<int[]> kept) {
    int key = 0;
    if (kept != null) for (int[] r : kept) key = key * 31 + java.util.Arrays.hashCode(r);
    if (kept == null ? keptMs == null : (keptMs != null && key == keptKey)) return;
    keptMs = kept;
    keptKey = key;
    update();
  }

  private static final String PARTIAL_DOTS = "...";
  private boolean partialShown;

  private boolean dictationPartialEndsWithDot () {
    Tgx101LiveDictation d = dictation;
    String p = d != null ? d.partialText() : "";
    return p.endsWith(".") || p.endsWith("…");
  }

  /**
   * (user 2026-12-11 16:30, a dark-theme screenshot «чёрный на чёрном»): the colours were taken once, when the card was
   * made — after a theme change the box went dark and the text stayed black. Taken again on every showing
   */
  private void applyTheme () {
    field.setTextColor(Theme.textAccentColor());
    field.setHintTextColor(Theme.textDecentColor());
    TextView[] cs = {langChip, translateChip, sendChip};
    for (TextView c : cs) {
      c.setTextColor(Theme.textAccentColor());
      Drawable[] ds = c.getCompoundDrawables();
      if (ds[0] != null) ds[0].setColorFilter(new PorterDuffColorFilter(Theme.iconColor(), PorterDuff.Mode.SRC_IN));
    }
    setFieldLook(look); // the classic boxes take the filling colour anew too
    attach.invalidate();
  }

  public void setDictation (@Nullable Tgx101LiveDictation d) {
    if (d != null) applyTheme();
    this.dictation = d;
    keptMs = null;
    translateTo = null;
    translation = null;
    translatedFrom = "";
    showLanguages(false, false);
    setEditable(false);
    update();
  }

  @Nullable
  public Tgx101LiveDictation dictation () {
    return dictation;
  }

  /** paused into the preview: the text can be changed */
  private boolean touched; // the finger was on the text since it became editable

  public void setEditable (boolean editable) {
    this.editable = editable;
    if (!editable) touched = false;
    field.setFocusable(editable);
    field.setFocusableInTouchMode(editable);
    field.setCursorVisible(editable);
    if (!editable) field.clearFocus();
  }

  /** a kept draft's text as the user left it */
  public void tgx101SetTyped (String text) {
    setting = true;
    field.setText(text);
    setting = false;
    partialShown = false;
    updateSend();
  }

  public String typedText () {
    String t = field.getText().toString();
    if (partialShown && t.endsWith(PARTIAL_DOTS) && !dictationPartialEndsWithDot()) t = t.substring(0, t.length() - PARTIAL_DOTS.length());
    return t.trim();
  }

  /** «As text» shows once there is text (as in the reference), popping in */
  private void updateSend () {
    boolean has = hasText();
    updateAttach(has && attachAllowed);
    if (has == (sendChip.getVisibility() == VISIBLE)) return;
    sendChip.animate().cancel();
    if (has) {
      sendChip.setVisibility(VISIBLE);
      sendChip.setAlpha(0f);
      sendChip.setScaleX(.7f);
      sendChip.setScaleY(.7f);
      sendChip.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
    } else {
      sendChip.setVisibility(GONE);
    }
  }

  private void updateAttach (boolean shown) {
    if (shown == (attach.getVisibility() == VISIBLE)) return;
    attach.animate().cancel();
    field.setPadding(Screen.dp(16f), Screen.dp(11f), Screen.dp(shown ? 40f : 16f), Screen.dp(11f)); // the words keep clear of it
    if (!shown) {
      attach.setVisibility(INVISIBLE);
      return;
    }
    attach.set(attachText(), false);
    attach.setVisibility(VISIBLE);
    attach.setAlpha(0f);
    attach.setScaleX(.6f);
    attach.setScaleY(.6f);
    attach.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
  }

  private String languageTitle () {
    Tgx101LiveDictation d = dictation;
    if (d == null) return "";
    String lang = d.language();
    if (Tgx101LiveDictation.AUTO.equals(lang)) {
      // (user 2026-12-11 «если стоит автоопределение, зачем прям целое слово писать»): the language heard, one word
      String heard = d.heardLanguage();
      return heard != null ? Tgx101Asr.languageName(heard) : Lang.getString(R.string.Tgx101DictationAuto);
    }
    return Tgx101Asr.languageName(lang);
  }

  /** the text and the chips as the dictation has them now (main thread) */
  public void update () {
    Tgx101LiveDictation d = dictation;
    langChip.setText(languageTitle() + (d != null && d.languages().length > 1 ? "  ▴" : ""));
    langChip.setEnabled(d != null && d.languages().length > 1);
    translateChip.setText(translateTo != null ? Tgx101Asr.languageName(translateTo) : "");
    translateChip.setCompoundDrawablePadding(translateTo != null ? Screen.dp(6f) : 0);
    translateChip.setPadding(Screen.dp(translateTo != null ? 10f : 9f), 0, Screen.dp(translateTo != null ? 14f : 9f), 0);
    translateChip.setContentDescription(Lang.getString(R.string.Tgx101DictationTranslate));
    translateChip.setTextColor(translateTo != null ? Theme.textLinkColor() : Theme.textAccentColor());
    // (user 2026-12-11 «пытаешься двигать ручки, а оно сбивается… меню висит и блымает»): the text is never replaced under
    // the finger — once the box is being edited (focused) what the dictation still gives stays out
    if (d == null || (editable && (d.isEdited() || touched))) return;
    if (translateTo != null) {
      String source = d.text();
      if (!source.equals(translatedFrom)) translateLater();
      setField(translation != null ? translation : "");
      return;
    }
    if (keptMs != null) {
      partialShown = false;
      setField(d.textFor(keptMs));
      return;
    }
    String c = d.committedText(), p = d.partialText();
    partialShown = !p.isEmpty();
    SpannableStringBuilder b = new SpannableStringBuilder(c);
    if (!p.isEmpty()) {
      if (b.length() > 0) b.append(' ');
      int start = b.length();
      // (user 2026-12-11 «три точки почему-то вверху, а не внизу»): «…» stands mid-line in this font — plain dots sit on the line
      b.append(p);
      if (!p.endsWith(".") && !p.endsWith("…")) b.append(PARTIAL_DOTS); // no «сверху....»
      b.setSpan(new ForegroundColorSpan(Theme.textLinkColor()), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    setField(b);
  }

  private void setField (CharSequence b) {
    if (b.toString().equals(field.getText().toString())) {
      // (2026-12-11: the open words came as final with the same letters — the box kept them blue) only the colours change,
      // the caret and the selection stay
      setting = true;
      Editable e = field.getText();
      for (ForegroundColorSpan old : e.getSpans(0, e.length(), ForegroundColorSpan.class)) e.removeSpan(old);
      if (b instanceof Spanned) {
        Spanned sb = (Spanned) b;
        for (ForegroundColorSpan span : sb.getSpans(0, sb.length(), ForegroundColorSpan.class)) {
          e.setSpan(new ForegroundColorSpan(span.getForegroundColor()), sb.getSpanStart(span), sb.getSpanEnd(span), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
      }
      setting = false;
      return;
    }
    String before = field.getText().toString(), after = b.toString();
    int same = 0, max = Math.min(before.length(), after.length());
    while (same < max && before.charAt(same) == after.charAt(same)) same++;
    setting = true;
    field.setText(b);
    if (editable) field.setSelection(field.length());
    setting = false;
    updateSend();
    scroll.post(this::glideToEnd);
    if (after.length() > same) fadeIn(same);
  }

  // (user 2026-12-13 «текст у них появляется плавно… как бы из дымки… и это не бросается в глаза»; the official app's
  // frames of 04.12 21:07): new words come blurred and see-through and become sharp in ~0.2 s. Here the words after the
  // part that stayed the same come through a span that blurs and fades them, the span is set again each frame so the
  // field redraws them (a span's own change isn't seen by the field's cached text)
  // (frames 2026-12-13: at 360 ms the words were sharp in ~70 ms on screen, the reference takes ~200) — the blur goes slower
  private static final long FADE_MS = 760;
  private android.animation.ValueAnimator fade;
  private FadeSpan fadeSpan;

  private void fadeIn (int start) {
    Editable e = field.getText();
    float from = 0f;
    if (fade != null) {
      // more words while the last ones still come through: they go on together, not from the start again
      int oldStart = fadeSpan != null ? e.getSpanStart(fadeSpan) : -1;
      if (oldStart < 0 && fadeSpan != null) oldStart = fadeSpan.start;
      if (oldStart >= 0 && oldStart < start) start = oldStart;
      from = Math.min(fadeSpan != null ? fadeSpan.progress : 0f, .35f);
      android.animation.ValueAnimator old = fade;
      fade = null;
      old.cancel();
    }
    if (start >= e.length()) return;
    FadeSpan span = new FadeSpan(start);
    span.progress = from;
    fadeSpan = span;
    e.setSpan(span, start, e.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(from, 1f);
    a.setDuration(Math.max(1, Math.round(FADE_MS * (1f - from))));
    a.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.25f, .1f, .25f, 1f)); // softer start than decelerate: the haze stays a moment
    a.addUpdateListener(v -> {
      if (fade != v) return;
      Editable t = field.getText();
      int s = t.getSpanStart(span), end = t.getSpanEnd(span);
      if (s < 0) { v.cancel(); return; }
      span.progress = (float) v.getAnimatedValue();
      setting = true;
      t.setSpan(span, s, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); // the field redraws this part
      setting = false;
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (fade != animation) return;
        fade = null;
        fadeSpan = null;
        setting = true;
        field.getText().removeSpan(span);
        setting = false;
      }
    });
    fade = a;
    a.start();
  }

  private static final class FadeSpan extends android.text.style.CharacterStyle implements android.text.style.UpdateAppearance {
    final int start;
    float progress;
    private static final android.graphics.BlurMaskFilter[] BLURS = new android.graphics.BlurMaskFilter[8];

    FadeSpan (int start) {
      this.start = start;
    }

    @Override
    public void updateDrawState (android.text.TextPaint tp) {
      float p = Math.max(0f, Math.min(1f, progress));
      tp.setAlpha(Math.round(tp.getAlpha() * (.15f + .85f * p)));
      int step = Math.round((1f - p) * (BLURS.length - 1)); // 0: sharp
      if (step > 0) {
        if (BLURS[step] == null) BLURS[step] = new android.graphics.BlurMaskFilter(Screen.dp(1.1f) * step, android.graphics.BlurMaskFilter.Blur.NORMAL);
        tp.setMaskFilter(BLURS[step]);
      }
    }
  }

  /**
   * TGx101 (user 2026-12-12 «выделение текста с ползунками, как в обычном поле ввода, перенести в карточку»): the text of
   * the card is selected as in the message field — the system handles with the app's own bar over the selection instead
   * of the system toolbar (Cut / Copy / Paste / Select all, then the other apps' items), the bar fades while a handle is
   * dragged (the magnifier) and comes back once it is let go, and goes when the selection does
   */
  private static final class SelectableField extends org.thunderdog.challegram.widget.Tgx101Field {
    private @Nullable org.thunderdog.challegram.component.chat.Tgx101SelectionBar bar;
    private @Nullable android.view.ActionMode selectionMode;

    SelectableField (Context context) {
      super(context);
    }

    void setUp () {
      setCustomSelectionActionModeCallback(new android.view.ActionMode.Callback() {
        @Override
        public boolean onCreateActionMode (android.view.ActionMode mode, android.view.Menu menu) {
          selectionMode = mode;
          return true;
        }

        @Override
        public boolean onPrepareActionMode (android.view.ActionMode mode, android.view.Menu menu) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (bar == null) bar = new org.thunderdog.challegram.component.chat.Tgx101SelectionBar(SelectableField.this, false, null);
            bar.update(menu);
          }
          return true;
        }

        @Override
        public boolean onActionItemClicked (android.view.ActionMode mode, android.view.MenuItem item) {
          return false;
        }

        @Override
        public void onDestroyActionMode (android.view.ActionMode mode) {
          if (selectionMode == mode) selectionMode = null;
          if (bar != null) {
            bar.onHandleReleased(); // never left invisible
            bar.dismissSmoothly();
          }
        }
      });
    }

    @Override
    public android.view.ActionMode startActionMode (android.view.ActionMode.Callback callback, int type) {
      android.view.ActionMode mode = super.startActionMode(callback, type);
      if (mode == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M || type != android.view.ActionMode.TYPE_FLOATING) {
        return mode;
      }
      return new HandleWatchingMode(mode);
    }

    @Override
    protected void onSelectionChanged (int selStart, int selEnd) {
      super.onSelectionChanged(selStart, selEnd);
      if (bar == null) return;
      if (selStart == selEnd && selectionMode != null) {
        post(() -> { // the cursor took the selection's place: Android's mode, and the bar with it, may go on without this
          if (selectionMode != null && !hasSelection()) selectionMode.finish();
        });
      }
      if (selStart == selEnd && selectionMode == null) {
        bar.dismissSmoothly(); // the bar goes with the selection
      } else if (bar.isShowing()) {
        bar.onSelectionChanging(); // hidden while a handle is dragged (the magnifier), back above the selection after
      }
    }

    @Override
    protected void onFocusChanged (boolean focused, int direction, @Nullable android.graphics.Rect previouslyFocusedRect) {
      super.onFocusChanged(focused, direction, previouslyFocusedRect);
      if (!focused && bar != null) bar.dismiss();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      if (bar != null) bar.dismiss(); // its own window goes with the card
    }

    /** as the message field's: the system hides its (empty) toolbar while a handle moves — the bar fades then */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.M)
    private final class HandleWatchingMode extends android.view.ActionMode {
      private final android.view.ActionMode mode;

      HandleWatchingMode (android.view.ActionMode mode) {
        this.mode = mode;
        setType(mode.getType());
      }

      @Override
      public void hide (long duration) {
        mode.hide(duration);
        if (bar == null || !bar.isShowing()) return;
        if (duration != 0) {
          bar.onHandleDragging();
        } else {
          bar.onHandleReleased();
        }
      }

      @Override public void setTitle (CharSequence title) { mode.setTitle(title); }
      @Override public void setTitle (int resId) { mode.setTitle(resId); }
      @Override public void setSubtitle (CharSequence subtitle) { mode.setSubtitle(subtitle); }
      @Override public void setSubtitle (int resId) { mode.setSubtitle(resId); }
      @Override public void setCustomView (View view) { mode.setCustomView(view); }
      @Override public void invalidate () { mode.invalidate(); }
      @Override public void invalidateContentRect () { mode.invalidateContentRect(); }
      @Override public void finish () { mode.finish(); }
      @Override public android.view.Menu getMenu () { return mode.getMenu(); }
      @Override public CharSequence getTitle () { return mode.getTitle(); }
      @Override public CharSequence getSubtitle () { return mode.getSubtitle(); }
      @Override public View getCustomView () { return mode.getCustomView(); }
      @Override public android.view.MenuInflater getMenuInflater () { return mode.getMenuInflater(); }
      @Override public void setTitleOptionalHint (boolean titleOptional) { mode.setTitleOptionalHint(titleOptional); }
      @Override public boolean getTitleOptionalHint () { return mode.getTitleOptionalHint(); }
      @Override public boolean isTitleOptional () { return mode.isTitleOptional(); }
      @Override public void setTag (Object tag) { mode.setTag(tag); }
      @Override public Object getTag () { return mode.getTag(); }
      @Override public void onWindowFocusChanged (boolean hasWindowFocus) { mode.onWindowFocusChanged(hasWindowFocus); }
    }
  }

  // (user 2026-12-11 «посмотри, как поднимается текст — так же плавно, как в эталоне?»): with the card at its full
  // height a new line jumped up in a frame (the scroll's own smooth scroll goes instant when asked again within 250 ms).
  // It glides to the end now; a new line on the way only moves the goal
  private android.animation.ValueAnimator glide;
  private int glideFrom, glideTo;

  private void glideToEnd () {
    View child = scroll.getChildCount() > 0 ? scroll.getChildAt(0) : null;
    if (child == null) return;
    int end = Math.max(0, child.getHeight() - (scroll.getHeight() - scroll.getPaddingTop() - scroll.getPaddingBottom()));
    if (end == scroll.getScrollY() || (glide != null && glide.isRunning() && glideTo == end)) return;
    if (scroll.getHeight() == 0 || !scroll.isShown()) {
      scroll.scrollTo(0, end);
      return;
    }
    if (glide != null) glide.cancel();
    glideFrom = scroll.getScrollY();
    glideTo = end;
    glide = android.animation.ValueAnimator.ofFloat(0f, 1f);
    glide.setDuration(560);
    glide.setInterpolator(new android.view.animation.DecelerateInterpolator(1.3f)); // as the card grows
    glide.addUpdateListener(a -> scroll.scrollTo(0, Math.round(glideFrom + (glideTo - glideFrom) * (float) a.getAnimatedValue())));
    glide.start();
  }

  private Runnable pendingTranslation;

  /** the dictated text grew: translated again a moment later (not on every word) */
  private void translateLater () {
    if (pendingTranslation != null || translating) return;
    pendingTranslation = () -> {
      pendingTranslation = null;
      translateNow();
    };
    postDelayed(pendingTranslation, translation == null ? 0 : 700);
  }

  private void translateNow () {
    Tgx101LiveDictation d = dictation;
    final String to = translateTo;
    if (d == null || to == null) return;
    final String source = d.text();
    if (source.isEmpty()) {
      translatedFrom = source;
      return;
    }
    translating = true;
    callback.translate(source, to, result -> {
      translating = false;
      if (dictation != d || !to.equals(translateTo)) return;
      translatedFrom = source;
      if (result != null) translation = result;
      update();
    });
  }

  private void showLanguages (boolean show, boolean forTranslation) {
    Tgx101LiveDictation d = dictation;
    listForTranslation = forTranslation;
    if (!show || d == null) {
      if (langRow.getVisibility() == VISIBLE && isShown()) {
        // folds down into the chip's line, the chips come back
        langScroll.animate().cancel();
        langScroll.setPivotY(langScroll.getHeight());
        langScroll.setPivotX(Screen.dp(30f));
        langScroll.animate().alpha(0f).scaleY(.6f).scaleX(.92f).setStartDelay(0).setDuration(150)
          .setInterpolator(new android.view.animation.AccelerateInterpolator(1.2f)).withEndAction(() -> {
            langRow.setVisibility(GONE);
            chips.setVisibility(VISIBLE);
            playChips(0);
          }).start();
      } else {
        langScroll.animate().cancel();
        langRow.setVisibility(GONE);
        chips.setVisibility(VISIBLE);
      }
      return;
    }
    langList.removeAllViews();
    String[] all;
    if (forTranslation) {
      all = new String[TRANSLATE_TO.length + 1];
      all[0] = "";
      System.arraycopy(TRANSLATE_TO, 0, all, 1, TRANSLATE_TO.length);
    } else {
      String[] codes = d.languages();
      all = new String[codes.length + 1];
      all[0] = Tgx101LiveDictation.AUTO;
      System.arraycopy(codes, 0, all, 1, codes.length);
    }
    int chosenAt = -1;
    for (String code : all) {
      TextView c = new TextView(getContext());
      c.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      c.setTypeface(Fonts.getRobotoMedium());
      c.setTextColor(Theme.textAccentColor());
      c.setGravity(Gravity.CENTER_VERTICAL);
      c.setSingleLine(true);
      c.setEllipsize(android.text.TextUtils.TruncateAt.END);
      c.setPadding(Screen.dp(16f), 0, Screen.dp(12f), 0);
      boolean chosen;
      if (forTranslation) {
        c.setText(code.isEmpty() ? Lang.getString(R.string.Tgx101DictationNoTranslation) : Tgx101Asr.languageName(code));
        chosen = code.isEmpty() ? translateTo == null : code.equals(translateTo);
      } else {
        boolean auto = Tgx101LiveDictation.AUTO.equals(code);
        c.setText(auto ? Lang.getString(R.string.Tgx101DictationAuto) : Tgx101Asr.languageName(code));
        chosen = code.equals(d.language());
      }
      if (chosen) {
        chosenAt = langList.getChildCount();
        c.setTextColor(Theme.textLinkColor());
        Drawable check = getContext().getResources().getDrawable(R.drawable.baseline_check_24).mutate();
        int sz = Screen.dp(20f);
        check.setBounds(0, 0, sz, sz);
        check.setColorFilter(new PorterDuffColorFilter(Theme.textLinkColor(), PorterDuff.Mode.SRC_IN));
        c.setCompoundDrawables(null, null, check, null);
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        c.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(
          me.vkryl.core.ColorUtils.alphaColor(.12f, Theme.textAccentColor())), null, new android.graphics.drawable.ColorDrawable(0xffffffff)));
      }
      c.setOnClickListener(v -> {
        if (forTranslation) {
          String to = code.isEmpty() ? null : code;
          if (to == null ? translateTo != null : !to.equals(translateTo)) {
            translateTo = to;
            translation = null;
            translatedFrom = "";
            if (d.isEdited() && editable) {
              // the text changed by hand: it is translated once, the translation stays as if typed
              if (to != null) {
                String typed = typedText();
                callback.translate(typed, to, r -> {
                  if (r != null && dictation == d) setField(r);
                });
              }
            } else {
              setting = true;
              field.setText("");
              setting = false;
            }
          }
        } else if (!code.equals(d.language())) {
          d.setLanguage(code);
        }
        showLanguages(false, false);
        update();
      });
      langList.addView(c, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f)));
    }
    chips.setVisibility(GONE);
    langRow.setVisibility(VISIBLE);
    final int at = chosenAt;
    langScroll.post(() -> langScroll.scrollTo(0, Math.max(0, at * Screen.dp(44f) - Screen.dp(44f) * 2)));
    // grows up out of the chip's line: from its bottom left corner, the rows come in one after another
    langScroll.animate().cancel();
    langScroll.setAlpha(0f);
    langScroll.setScaleY(.6f);
    langScroll.setScaleX(.92f);
    langScroll.post(() -> {
      langScroll.setPivotY(langScroll.getHeight());
      langScroll.setPivotX(Screen.dp(30f));
      langScroll.animate().alpha(1f).scaleY(1f).scaleX(1f).setStartDelay(0).setDuration(240)
        .setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, .9f, .25f, 1f)).start();
    });
    for (int i = 0; i < langList.getChildCount(); i++) {
      View row = langList.getChildAt(i);
      row.setAlpha(0f);
      row.setTranslationY(Screen.dp(8f));
      row.animate().alpha(1f).translationY(0f).setStartDelay(60 + Math.min(i, 6) * 25L).setDuration(200)
        .setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();
    }
  }
}

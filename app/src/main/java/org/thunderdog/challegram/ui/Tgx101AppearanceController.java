package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextEntity;

import java.util.ArrayList;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-05 «где можно выбрать для фона и цитат», approved mockup «Цвет и узор»): one screen for the name's
 * colour with its background emoji (strewn over replies to you) and the profile's colour with its emoji around the photo.
 * A live sample on top changes at once; nothing is sent until «Apply». Without Premium only the 7 plain name colours.
 */
public class Tgx101AppearanceController extends ViewController<Runnable> {
  private static final int BUILT_IN = 7;

  private int tab;
  private int nameColorId, profileColorId;
  private long nameEmojiId, profileEmojiId;
  private int[] nameIds = new int[0], profileIds = new int[0];
  private final ArrayList<Long> emojiIds = new ArrayList<>();

  private TextView tabName, tabProfile, colorLabel, emojiLabel;
  private PreviewView preview;
  private ColorGrid colorGrid;
  private EmojiGrid emojiGrid;

  public Tgx101AppearanceController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101Appearance;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Tgx101AppearanceTitle);
  }

  private boolean premium () {
    return tdlib.hasPremium();
  }

  /** TGx101: goes down under the player's bar (user 2026-12-25: a playing track covered the search field of the settings) */
  @Override
  protected boolean tgx101PadUnderPlayer () {
    return true;
  }

  @Override
  protected View onCreateView (Context context) {
    TdApi.User me = tdlib.myUser();
    nameColorId = me != null ? me.accentColorId : 0;
    nameEmojiId = me != null ? me.backgroundCustomEmojiId : 0;
    profileColorId = me != null ? me.profileAccentColorId : -1;
    profileEmojiId = me != null ? me.profileBackgroundCustomEmojiId : 0;
    int[] ids = tdlib.tgx101AvailableAccentColorIds();
    nameIds = ids != null && ids.length > 0 ? ids : new int[] {0, 1, 2, 3, 4, 5, 6};
    int[] pids = tdlib.tgx101AvailableProfileAccentColorIds();
    int[] withNone = new int[(pids != null ? pids.length : 0) + 1];
    withNone[0] = -1;
    if (pids != null) System.arraycopy(pids, 0, withNone, 1, pids.length);
    profileIds = withNone;

    ScrollView scroll = new ScrollView(context);
    scroll.setBackgroundColor(Theme.backgroundColor());
    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setPadding(0, Screen.dp(12f), 0, Screen.dp(16f + 48f + 16f)); // room for the button pinned over the bottom
    scroll.addView(column, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    LinearLayout tabs = new LinearLayout(context);
    tabs.setOrientation(LinearLayout.HORIZONTAL);
    tabs.setPadding(Screen.dp(3f), Screen.dp(3f), Screen.dp(3f), Screen.dp(3f));
    tabs.setBackground(round(Theme.fillingColor(), 12f));
    tabName = tab(context, R.string.Tgx101AppearanceTabName, 0);
    tabProfile = tab(context, R.string.Tgx101AppearanceTabProfile, 1);
    tabs.addView(tabName, new LinearLayout.LayoutParams(0, Screen.dp(36f), 1f));
    tabs.addView(tabProfile, new LinearLayout.LayoutParams(0, Screen.dp(36f), 1f));
    column.addView(tabs, margins(16f, 0f, 16f, 12f, ViewGroup.LayoutParams.WRAP_CONTENT));

    preview = new PreviewView(context);
    column.addView(preview, margins(16f, 0f, 16f, 0f, Screen.dp(150f)));

    colorLabel = label(context);
    column.addView(colorLabel, margins(20f, 18f, 20f, 8f, ViewGroup.LayoutParams.WRAP_CONTENT));
    colorGrid = new ColorGrid(context);
    column.addView(colorGrid, margins(12f, 0f, 12f, 0f, ViewGroup.LayoutParams.WRAP_CONTENT));

    emojiLabel = label(context);
    column.addView(emojiLabel, margins(20f, 18f, 20f, 8f, ViewGroup.LayoutParams.WRAP_CONTENT));
    emojiGrid = new EmojiGrid(context);
    column.addView(emojiGrid, margins(12f, 0f, 12f, 0f, ViewGroup.LayoutParams.WRAP_CONTENT));

    TextView apply = new TextView(context);
    apply.setText(Lang.getString(R.string.Tgx101AppearanceApply));
    apply.setTextColor(0xffffffff);
    apply.setTypeface(Fonts.getRobotoMedium());
    apply.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    apply.setGravity(Gravity.CENTER);
    apply.setBackground(round(Theme.getColor(ColorId.fillingPositive), 12f));
    Views.setClickable(apply);
    apply.setOnClickListener(v -> apply());
    // (user 2026-12-05 «кнопка "применить" опущена в самый низ всех смайлов»): pinned to the screen's bottom, over the list
    android.widget.FrameLayout.LayoutParams applyParams = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f), Gravity.BOTTOM);
    applyParams.setMargins(Screen.dp(16f), 0, Screen.dp(16f), Screen.dp(16f));

    selectTab(0);

    scroll.getViewTreeObserver().addOnScrollChangedListener(() -> emojiGrid.invalidate()); // what scrolls in gets loaded
    loadEmoji();
    android.widget.FrameLayout root = new android.widget.FrameLayout(context);
    root.addView(scroll, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.addView(apply, applyParams);
    return root;
  }

  private ArrayList<Section> packs = new ArrayList<>();

  private void loadEmoji () {
    tdlib.send(new TdApi.GetDefaultBackgroundCustomEmojiStickers(), (result, error) -> runOnUiThreadOptional(() -> {
      if (result == null) return;
      emojiIds.clear();
      for (TdApi.Sticker sticker : result.stickers) {
        if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji) {
          emojiIds.add(((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId);
        }
      }
      for (long id : new long[] {nameEmojiId, profileEmojiId}) { // the one in use stays in the grid even if not offered
        if (id != 0 && !emojiIds.contains(id) && !inPacks(id)) emojiIds.add(0, id);
      }
      showEmoji();
    }));
    tdlib.send(new TdApi.GetInstalledStickerSets(new TdApi.StickerTypeCustomEmoji()), (result, error) -> {
      if (result == null) return;
      ArrayList<TdApi.StickerSetInfo> sets = new ArrayList<>();
      for (TdApi.StickerSetInfo info : result.sets) {
        if (info.needsRepainting) sets.add(info); // only packs drawn in the text's colour, as a pattern is
      }
      Section[] loaded = new Section[sets.size()];
      int[] left = {sets.size()};
      for (int i = 0; i < sets.size(); i++) {
        final int index = i;
        tdlib.send(new TdApi.GetStickerSet(sets.get(i).id), (set, setError) -> runOnUiThreadOptional(() -> {
          if (set != null) {
            ArrayList<Long> ids = new ArrayList<>();
            for (TdApi.Sticker sticker : set.stickers) {
              if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji) {
                ids.add(((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId);
              }
            }
            if (!ids.isEmpty()) loaded[index] = new Section(set.title, ids);
          }
          if (--left[0] == 0) {
            packs = new ArrayList<>();
            for (Section section : loaded) if (section != null) packs.add(section);
            showEmoji();
          }
        }));
      }
    });
  }

  private boolean inPacks (long id) {
    for (Section section : packs) if (section.ids.contains(id)) return true;
    return false;
  }

  private void showEmoji () {
    ArrayList<Section> all = new ArrayList<>();
    all.add(new Section(null, emojiIds));
    all.addAll(packs);
    emojiGrid.setSections(all);
  }

  private void selectTab (int tab) {
    this.tab = tab;
    int accent = Theme.getColor(ColorId.fillingPositive);
    tabName.setBackground(tab == 0 ? round(accent, 10f) : null);
    tabProfile.setBackground(tab == 1 ? round(accent, 10f) : null);
    tabName.setTextColor(tab == 0 ? 0xffffffff : Theme.textDecentColor());
    tabProfile.setTextColor(tab == 1 ? 0xffffffff : Theme.textDecentColor());
    colorLabel.setText(Lang.getString(tab == 0 ? R.string.Tgx101AppearanceColor : R.string.Tgx101AppearanceProfileColor));
    emojiLabel.setText(Lang.getString(tab == 0 ? R.string.Tgx101AppearanceIcon : R.string.Tgx101AppearanceProfileIcon));
    colorGrid.requestLayout();
    colorGrid.invalidate();
    emojiGrid.invalidate();
    preview.invalidate();
  }

  private void apply () {
    TdApi.User me = tdlib.myUser();
    boolean nameChanged = me == null || me.accentColorId != nameColorId || me.backgroundCustomEmojiId != nameEmojiId;
    boolean profileChanged = me == null || me.profileAccentColorId != profileColorId || me.profileBackgroundCustomEmojiId != profileEmojiId;
    Runnable done = () -> runOnUiThreadOptional(() -> {
      Runnable after = getArguments();
      if (after != null) after.run();
      navigateBack();
    });
    if (!nameChanged && !profileChanged) {
      done.run();
      return;
    }
    int[] left = {(nameChanged ? 1 : 0) + (profileChanged ? 1 : 0)};
    Tdlib.ResultHandler<TdApi.Ok> handler = (ok, error) -> {
      if (error != null) UI.showError(error);
      if (--left[0] == 0) done.run();
    };
    if (nameChanged) tdlib.send(new TdApi.SetAccentColor(nameColorId, nameEmojiId), handler);
    if (profileChanged) tdlib.send(new TdApi.SetProfileAccentColor(profileColorId, profileColorId >= 0 ? profileEmojiId : 0), handler);
  }

  private void premiumHint () {
    UI.showToast(R.string.Tgx101AppearancePremium, Toast.LENGTH_SHORT);
  }

  // Colours

  private int[] nameColors (int id) {
    TdlibAccentColor color = tdlib.accentColor(id);
    TdApi.AccentColor remote = color.getRemoteAccentColor();
    int[] colors = remote != null ? (Theme.isDark() ? remote.darkThemeColors : remote.lightThemeColors) : null;
    if (colors == null || colors.length == 0) return new int[] {color.getVerticalLineColor()};
    int[] out = new int[colors.length];
    for (int i = 0; i < colors.length; i++) out[i] = 0xff000000 | colors[i];
    return out;
  }

  private int nameTextColor () {
    return tdlib.accentColor(nameColorId).getNameColor();
  }

  /** the profile's background: one or two colours, null for none */
  private int[] profileColors (int id) {
    TdApi.ProfileAccentColor color = tdlib.tgx101ProfileAccentColor(id);
    if (color == null) return null;
    TdApi.ProfileAccentColors colors = Theme.isDark() ? color.darkThemeColors : color.lightThemeColors;
    if (colors == null || colors.backgroundColors == null || colors.backgroundColors.length == 0) return null;
    int[] out = new int[colors.backgroundColors.length];
    for (int i = 0; i < out.length; i++) out[i] = 0xff000000 | colors.backgroundColors[i];
    return out;
  }

  // Emoji drawn through the same text media the chats use: still or animated, repainted with the colour asked

  private final class EmojiSlot {
    final long emojiId;
    private Text text;
    final ComplexReceiver receiver;
    final long key;
    private final View view;
    int color = 0xffffffff;

    EmojiSlot (long emojiId, ComplexReceiver receiver, long key, View view) {
      this.emojiId = emojiId;
      this.receiver = receiver;
      this.key = key;
      this.view = view;
    }

    // built and loaded on the first draw only: a grid of several packs asks for just what comes into sight
    private void ensure () {
      if (text != null) return;
      String emoji = "⭐";
      TdApi.FormattedText formatted = new TdApi.FormattedText(emoji, new TdApi.TextEntity[] {
        new TdApi.TextEntity(0, emoji.length(), new TdApi.TextEntityTypeCustomEmoji(emojiId))
      });
      TextColorSet colors = new TextColorSet() {
        @Override
        public int defaultTextColor () {
          return color;
        }

        @Override
        public long mediaTextComplexColor () {
          return Theme.newComplexColor(false, color);
        }
      };
      final long[] keyRef = {key};
      text = new Text.Builder(formatted.text, Screen.dp(100f), Paints.robotoStyleProvider(16f), colors)
        .singleLine()
        .entities(TextEntity.valueOf(tdlib, formatted, null), (t, specificMedia) -> {
          if (!t.invalidateMediaContent(receiver, specificMedia)) {
            t.requestMedia(receiver, keyRef[0], 1);
          }
          view.invalidate();
        })
        .build();
      text.requestMedia(receiver, key, 1);
    }

    void draw (Canvas c, float cx, float cy, float size, float alpha, int color) {
      ensure();
      if (text.getWidth() <= 0) return;
      this.color = color;
      float own = Math.max(1, text.getHeight());
      float scale = size / own;
      int saved = Views.save(c);
      c.translate(cx - text.getWidth() * scale / 2f, cy - own * scale / 2f);
      c.scale(scale, scale);
      text.draw(c, 0, text.getWidth(), 0, 0, null, alpha, receiver);
      Views.restore(c, saved);
    }
  }

  // Sample on top

  private static final float[][] RINGS = {
    {1.5f, 6, 15f, .45f, 0f}, {2.3f, 8, 13f, .28f, 22.5f}, {3.1f, 10, 11f, .14f, 9f}
  };

  private final class PreviewView extends View {
    private final ComplexReceiver receiver = new ComplexReceiver(this);
    private EmojiSlot slot;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    PreviewView (Context context) {
      super(context);
    }

    private EmojiSlot slot (long emojiId) {
      if (emojiId == 0) return null;
      if (slot == null || slot.emojiId != emojiId) {
        receiver.clear();
        slot = new EmojiSlot(emojiId, receiver, 0, this);
      }
      return slot;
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
    protected void onDraw (Canvas c) {
      int w = getWidth(), h = getHeight();
      RectF r = new RectF(0, 0, w, h);
      if (tab == 0) {
        c.drawRoundRect(r, Screen.dp(16f), Screen.dp(16f), Paints.fillingPaint(Theme.getColor(ColorId.chatBackground)));
        float bx = Screen.dp(14f), by = Screen.dp(22f), bw = Math.min(w - Screen.dp(28f), Screen.dp(280f)), bh = Screen.dp(100f);
        RectF bubble = new RectF(bx, by, bx + bw, by + bh);
        c.drawRoundRect(bubble, Screen.dp(16f), Screen.dp(16f), Paints.fillingPaint(Theme.getColor(ColorId.bubbleIn_background)));
        int[] colors = nameColors(nameColorId);
        int line = colors[0];
        RectF quote = new RectF(bx + Screen.dp(8f), by + Screen.dp(8f), bx + bw - Screen.dp(8f), by + Screen.dp(54f));
        android.graphics.Path wash = new android.graphics.Path();
        float rr = Screen.dp(8f);
        wash.addRoundRect(quote, new float[] {0, 0, rr, rr, rr, rr, 0, 0}, android.graphics.Path.Direction.CW);
        c.drawPath(wash, Paints.fillingPaint(ColorUtils.alphaColor(Theme.isDark() ? .2f : .14f, line)));
        EmojiSlot s = slot(nameEmojiId);
        if (s != null) {
          int saved = Views.save(c);
          c.clipPath(wash);
          for (float[] p : org.thunderdog.challegram.component.chat.ReplyComponent.TGX101_PATTERN) { // as in the chats
            s.draw(c, quote.right - Screen.dp(p[0]), quote.top + Screen.dp(p[1]), Screen.dp(p[2]), p[3], line);
          }
          Views.restore(c, saved);
        }
        RectF lineRect = new RectF(quote.left, quote.top - Screen.dp(3f), quote.left + Screen.dp(1.5f), quote.bottom + Screen.dp(3f)); // as in the chats
        if (colors.length > 1) {
          org.thunderdog.challegram.component.chat.ReplyComponent.tgx101DrawStripes(c, lineRect, colors);
        } else {
          c.drawRoundRect(lineRect, lineRect.width() / 2f, lineRect.width() / 2f, Paints.fillingPaint(line));
        }
        text.setTextSize(Screen.sp(14f));
        text.setTypeface(Fonts.getRobotoMedium());
        text.setColor(nameTextColor());
        TdApi.User me = tdlib.myUser();
        c.drawText(me != null ? me.firstName : "", quote.left + Screen.dp(10f), quote.top + Screen.dp(19f), text);
        text.setTypeface(Fonts.getRobotoRegular());
        text.setColor(Theme.getColor(ColorId.text));
        c.drawText(Lang.getString(R.string.Tgx101AppearanceSample), quote.left + Screen.dp(10f), quote.top + Screen.dp(38f), text);
        text.setTextSize(Screen.sp(15f));
        c.drawText(Lang.getString(R.string.Tgx101AppearanceHello), bx + Screen.dp(12f), by + Screen.dp(80f), text);
      } else {
        int[] colors = profileColors(profileColorId);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (colors == null) {
          fill.setColor(Theme.headerColor());
        } else if (colors.length == 1) {
          fill.setColor(colors[0]);
        } else {
          fill.setShader(new LinearGradient(0, 0, 0, h, colors[0], colors[1], Shader.TileMode.CLAMP));
        }
        c.drawRoundRect(r, Screen.dp(16f), Screen.dp(16f), fill);
        float cx = w / 2f, cy = Screen.dp(56f), radius = Screen.dp(30f);
        EmojiSlot s = colors != null ? slot(profileEmojiId) : null;
        if (s != null) {
          int saved = Views.save(c);
          c.clipRect(0, 0, w, h);
          for (float[] ring : RINGS) {
            int count = (int) ring[1];
            for (int i = 0; i < count; i++) {
              double a = Math.toRadians(ring[4] + 360f * i / count);
              s.draw(c, cx + (float) Math.cos(a) * radius * ring[0], cy + (float) Math.sin(a) * radius * ring[0], Screen.dp(ring[2]), ring[3], 0xffffffff);
            }
          }
          Views.restore(c, saved);
        }
        c.drawCircle(cx, cy, radius, Paints.fillingPaint(nameColors(nameColorId)[0]));
        TdApi.User me = tdlib.myUser();
        String name = me != null ? me.firstName : "";
        text.setColor(0xffffffff);
        text.setTypeface(Fonts.getRobotoMedium());
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(Screen.sp(20f));
        c.drawText(name.isEmpty() ? "" : name.substring(0, 1), cx, cy + Screen.dp(7f), text);
        text.setTextSize(Screen.sp(16f));
        c.drawText(name, cx, cy + radius + Screen.dp(26f), text);
        text.setTypeface(Fonts.getRobotoRegular());
        text.setTextSize(Screen.sp(13f));
        text.setColor(colors != null ? 0xccffffff : Theme.headerTextColor());
        c.drawText(Lang.getString(R.string.Tgx101AppearanceOnline), cx, cy + radius + Screen.dp(44f), text);
        text.setTextAlign(Paint.Align.LEFT);
      }
    }
  }

  // Colour circles

  private final class ColorGrid extends View {
    private static final int COLUMNS = 7;

    ColorGrid (Context context) {
      super(context);
    }

    private int[] ids () {
      return tab == 0 ? nameIds : profileIds;
    }

    private boolean locked (int id) {
      if (premium()) return false;
      return tab == 1 || id >= BUILT_IN;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      int w = MeasureSpec.getSize(widthMeasureSpec);
      int rows = (ids().length + COLUMNS - 1) / COLUMNS;
      setMeasuredDimension(w, rows * Screen.dp(48f));
    }

    @Override
    protected void onDraw (Canvas c) {
      int[] ids = ids();
      float cell = getWidth() / (float) COLUMNS;
      float rad = Screen.dp(16f);
      for (int i = 0; i < ids.length; i++) {
        float cx = cell * (i % COLUMNS) + cell / 2f, cy = Screen.dp(48f) * (i / COLUMNS) + Screen.dp(24f);
        int id = ids[i];
        boolean selected = tab == 0 ? id == nameColorId : id == profileColorId;
        float alpha = locked(id) ? .45f : 1f;
        if (selected) {
          Paint ring = Paints.getProgressPaint(Theme.getColor(ColorId.text), Screen.dp(2f));
          c.drawCircle(cx, cy, rad + Screen.dp(4f), ring);
        }
        int[] colors = tab == 0 ? nameColors(id) : (id < 0 ? null : profileColors(id));
        if (colors == null) {
          c.drawCircle(cx, cy, rad, Paints.getProgressPaint(Theme.textDecentColor(), Screen.dp(1.5f)));
          c.drawLine(cx - rad * .6f, cy + rad * .6f, cx + rad * .6f, cy - rad * .6f, Paints.getProgressPaint(Theme.textDecentColor(), Screen.dp(1.5f)));
          continue;
        }
        RectF oval = new RectF(cx - rad, cy - rad, cx + rad, cy + rad);
        float sweep = 360f / colors.length;
        for (int k = 0; k < colors.length; k++) {
          c.drawArc(oval, 90 + k * sweep, sweep, true, Paints.fillingPaint(ColorUtils.alphaColor(alpha, colors[k])));
        }
      }
    }

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
      if (e.getAction() != MotionEvent.ACTION_UP) return super.onTouchEvent(e);
      int[] ids = ids();
      float cell = getWidth() / (float) COLUMNS;
      int i = (int) (e.getY() / Screen.dp(48f)) * COLUMNS + (int) (e.getX() / cell);
      if (i < 0 || i >= ids.length) return true;
      int id = ids[i];
      if (locked(id)) {
        premiumHint();
        return true;
      }
      if (tab == 0) nameColorId = id;
      else profileColorId = id;
      invalidate();
      preview.invalidate();
      emojiGrid.invalidate();
      return true;
    }
  }

  // Emoji grid: «none» and the emoji Telegram offers for backgrounds, then (user 2026-12-05 «и реакций векторных у нас
  // мало», as the reference shows) each installed emoji pack made to take the text's colour, under its title

  private static final class Section {
    final String title;
    final ArrayList<Long> ids;

    Section (String title, ArrayList<Long> ids) {
      this.title = title;
      this.ids = ids;
    }
  }

  private final class EmojiGrid extends View {
    private static final int COLUMNS = 8;
    private static final float HEADER = 36f;
    private final ComplexReceiver receiver = new ComplexReceiver(this);
    private final ArrayList<String> titles = new ArrayList<>();
    private final ArrayList<ArrayList<EmojiSlot>> sections = new ArrayList<>();
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Rect visible = new android.graphics.Rect();

    EmojiGrid (Context context) {
      super(context);
      titlePaint.setTypeface(Fonts.getRobotoMedium());
      titlePaint.setTextSize(Screen.sp(14f));
    }

    void setSections (ArrayList<Section> list) {
      receiver.clear();
      titles.clear();
      sections.clear();
      long key = 0;
      for (Section section : list) {
        ArrayList<EmojiSlot> slots = new ArrayList<>();
        for (long id : section.ids) slots.add(new EmojiSlot(id, receiver, key++, this));
        titles.add(section.title);
        sections.add(slots);
      }
      requestLayout();
      invalidate();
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

    private float cell () {
      return getWidth() / (float) COLUMNS;
    }

    /** the first section starts with «none», so it holds one cell more */
    private int cells (int section) {
      return sections.get(section).size() + (section == 0 ? 1 : 0);
    }

    private float sectionHeight (int section, float cell) {
      int rows = Math.max(1, (cells(section) + COLUMNS - 1) / COLUMNS);
      return (titles.get(section) != null ? Screen.dp(HEADER) : 0) + rows * cell;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      int w = MeasureSpec.getSize(widthMeasureSpec);
      float cell = w / (float) COLUMNS;
      float h = 0;
      for (int i = 0; i < sections.size(); i++) h += sectionHeight(i, cell);
      setMeasuredDimension(w, Math.max((int) cell, (int) Math.ceil(h)));
    }

    @Override
    protected void onDraw (Canvas c) {
      float cell = cell();
      if (!getLocalVisibleRect(visible)) return;
      long selected = tab == 0 ? nameEmojiId : profileEmojiId;
      int color = tab == 0 ? nameColors(nameColorId)[0] : Theme.getColor(ColorId.text);
      float alpha = premium() ? 1f : .45f;
      float y = 0;
      for (int s = 0; s < sections.size(); s++) {
        String title = titles.get(s);
        if (title != null) {
          if (y + Screen.dp(HEADER) >= visible.top && y <= visible.bottom) {
            titlePaint.setColor(Theme.textDecentColor());
            c.drawText(title, Screen.dp(8f), y + Screen.dp(HEADER) - Screen.dp(12f), titlePaint);
          }
          y += Screen.dp(HEADER);
        }
        ArrayList<EmojiSlot> slots = sections.get(s);
        int first = s == 0 ? 1 : 0;
        int count = cells(s);
        for (int i = 0; i < count; i++) {
          float left = cell * (i % COLUMNS), top = y + cell * (i / COLUMNS);
          if (top + cell < visible.top || top > visible.bottom) continue; // out of sight: not drawn, not loaded
          float cx = left + cell / 2f, cy = top + cell / 2f;
          long id = i < first ? 0 : slots.get(i - first).emojiId;
          if (id == selected) {
            RectF r = new RectF(left + Screen.dp(3f), top + Screen.dp(3f), left + cell - Screen.dp(3f), top + cell - Screen.dp(3f));
            c.drawRoundRect(r, Screen.dp(10f), Screen.dp(10f), Paints.fillingPaint(ColorUtils.alphaColor(.18f, Theme.getColor(ColorId.text))));
          }
          if (i < first) {
            float rad = cell * .22f;
            Paint p = Paints.getProgressPaint(Theme.textDecentColor(), Screen.dp(1.5f));
            c.drawCircle(cx, cy, rad, p);
            c.drawLine(cx - rad * .7f, cy + rad * .7f, cx + rad * .7f, cy - rad * .7f, p);
          } else {
            slots.get(i - first).draw(c, cx, cy, cell * .58f, alpha, color);
          }
        }
        y += sectionHeight(s, cell) - (title != null ? Screen.dp(HEADER) : 0);
      }
    }

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
      if (e.getAction() != MotionEvent.ACTION_UP) return super.onTouchEvent(e);
      float cell = cell();
      float y = 0;
      for (int s = 0; s < sections.size(); s++) {
        if (titles.get(s) != null) y += Screen.dp(HEADER);
        float h = sectionHeight(s, cell) - (titles.get(s) != null ? Screen.dp(HEADER) : 0);
        if (e.getY() >= y && e.getY() < y + h) {
          int i = (int) ((e.getY() - y) / cell) * COLUMNS + (int) (e.getX() / cell);
          int first = s == 0 ? 1 : 0;
          if (i < 0 || i >= cells(s)) return true;
          if (!premium()) {
            premiumHint();
            return true;
          }
          long id = i < first ? 0 : sections.get(s).get(i - first).emojiId;
          if (tab == 0) nameEmojiId = id;
          else profileEmojiId = id;
          invalidate();
          preview.invalidate();
          return true;
        }
        y += h;
      }
      return true;
    }
  }

  // Small builders

  private TextView tab (Context context, int textRes, int index) {
    TextView view = new TextView(context);
    view.setText(Lang.getString(textRes));
    view.setGravity(Gravity.CENTER);
    view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    view.setTypeface(Fonts.getRobotoMedium());
    view.setOnClickListener(v -> selectTab(index));
    return view;
  }

  private TextView label (Context context) {
    TextView view = new TextView(context);
    view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    view.setTypeface(Fonts.getRobotoMedium());
    view.setTextColor(Theme.textAccentColor());
    return view;
  }

  private static GradientDrawable round (int color, float radiusDp) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(Screen.dp(radiusDp));
    return d;
  }

  private static LinearLayout.LayoutParams margins (float l, float t, float r, float b, int height) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
    p.setMargins(Screen.dp(l), Screen.dp(t), Screen.dp(r), Screen.dp(b));
    return p;
  }
}

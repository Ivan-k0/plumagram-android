package org.thunderdog.challegram.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGFoundChat;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-16, mockup «вариант 2 — список растёт снизу»): the share picker as a full-screen list of chats that
 * grows from the bottom — the newest chats right above the search, under the thumb; search and folders at the bottom too,
 * nothing to reach at the top. The top is the chat under it showing through a veil, the list fading into it. Sending
 * options live on a hold of «Send», as the reference — no chips. The picking, checks and sending stay ShareController's.
 */
@SuppressLint("ViewConstructor")
public class Tgx101ShareList extends FrameLayout implements org.thunderdog.challegram.widget.EmojiLayout.Listener, org.thunderdog.challegram.component.chat.EmojiToneHelper.Delegate {
  public interface Host {
    List<TGFoundChat> chats ();
    boolean isChecked (long chatId);
    /** a tap with nothing chosen: open the chat with the messages over its field (true — done) */
    boolean openChat (View view, TGFoundChat chat);
    void toggle (View view, TGFoundChat chat, Runnable after);
    CharSequence[] folderNames (); // [0] — all chats
    int currentFolder ();
    void selectFolder (int index);
    void search (String query, me.vkryl.core.lambda.RunnableData<List<TGFoundChat>> result);
    int selectedCount ();
    /** the chosen chats in the order they were chosen */
    List<TGFoundChat> selectedChats ();
    CharSequence selectedNames ();
    void send (String comment);
    void attachSendMenu (View sendButton, java.util.function.Supplier<String> comment, MenuDecor decor);
    /** «without the name» / «without captions» can be chosen for these messages */
    boolean noNameAvailable ();
    /** one of them is chosen (kept between shares, the same choice as the grid's chips) */
    boolean noNameOn ();
    /** «without captions» can be chosen (copyable messages with captions) */
    boolean noCaptionsAvailable ();
    boolean noCaptionsOn ();
    /** both ticks at once (the bubble's tap: on — without the name, off — both off) */
    void setForwardOptions (boolean noName, boolean noCaptions);
    /** the two ticks on a hold of the bubble */
    void attachOptionsMenu (View view, MenuDecor decor);
    void showHint (View anchor, CharSequence text);
    /** the sheet's controller: the emoji panel is the chat's own */
    org.thunderdog.challegram.navigation.ViewController<?> controller ();
    void close ();
    /** shared from another app with more than one account: the account's avatar sits in the search, in the lens' place */
    boolean showAccount ();
    void pickAccount ();
  }

  /** what the list adds to the hold menu of «Send» */
  public interface MenuDecor {
    /** the chosen chats in a row over the menu, each with a ✕ */
    View header (Context context, Runnable closeMenu);
    /** a tick in the menu changed: the mark on «Send» follows */
    void onOptionsChanged ();
  }

  private final Tdlib tdlib;
  private final Host host;
  private final RecyclerView list;
  private final Adapter adapter = new Adapter();
  private final LinearLayout bottom;
  private final HorizontalScrollView chipsScroll;
  private final LinearLayout chips;
  private final SendView send;
  private final OptionsView options;
  private final EditText searchField, commentField;
  private final ImageView clearSearch;
  private final LinearLayout commentRow;
  private final TextView title, subtitle;
  private final Paint veilPaint = new Paint();
  private final Paint fadePaint = new Paint(), solid = new Paint();
  private View topFade;
  private static final float BOTTOM_FADE_DP = 36f;
  private int veilHeight;
  // (2026-12-20, emulator h64 in split screen): at the bottom half one row was seen under a status bar's room that isn't
  // there; the smallest window showed only the comment — the top follows the window's real inset, a low window goes compact
  private int topInset = org.thunderdog.challegram.navigation.HeaderView.getTopOffset(), bottomInset;
  private boolean compact, tiny; // lower than 560 dp: thin fades, no folders; lower than 360: no title, no search with a chat chosen
  private LinearLayout top, searchRow;
  private int bottomFade = Screen.dp(BOTTOM_FADE_DP);
  private android.animation.ValueAnimator padAnimator;
  /** the list's bottom padding as laid out for the panel (the padding drawn is this less the keyboard's shift) */
  private int padBase;
  /** (user's vivo video 2026-12-20 17:47–17:50 «всё резкое, дрыгается»): the keyboard's height came at once — the panel
   *  jumped by it in one frame and the rows caught up in their own 220 ms; now both ride the keyboard frame by frame:
   *  laid out for where the keyboard ends, drawn this much lower (more than 0) or higher (less than 0) */
  private float imeShift;
  private boolean insetJumped;
  private long imeShiftAt;
  private String query = "";
  private List<TGFoundChat> shown = new ArrayList<>();
  private int searchGeneration;

  public Tgx101ShareList (Context context, Tdlib tdlib, Host host) {
    super(context);
    this.tdlib = tdlib;
    this.host = host;
    setWillNotDraw(false);
    setClickable(true);

    list = new RecyclerView(context);
    LinearLayoutManager manager = new LinearLayoutManager(context, RecyclerView.VERTICAL, true); // the first chat at the bottom
    list.setLayoutManager(manager);
    list.setAdapter(adapter);
    list.setItemAnimator(null);
    list.setOverScrollMode(View.OVER_SCROLL_NEVER);
    list.setClipToPadding(false);
    list.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_DRAGGING) Keyboard.hide(searchField.hasFocus() ? searchField : commentField);
      }
    });
    addView(list, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    // the list fades into the veil under the title (the view's own fading edge fell on the bottom rows, by the panel)
    topFade = new View(context) {
      private long fadeFor;

      @Override
      protected void onDraw (@NonNull Canvas c) {
        int solidEnd = Math.max(0, veilHeight - Screen.dp(8f)), h = getHeight(), filling = Theme.fillingColor();
        long key = ((long) filling << 32) ^ ((long) solidEnd << 16) ^ h;
        if (fadeFor != key) {
          fadeFor = key;
          fadePaint.setShader(new LinearGradient(0, solidEnd, 0, h, ColorUtils.alphaColor(.94f, filling), 0x00000000 | (filling & 0xffffff), Shader.TileMode.CLAMP));
        }
        if (solidEnd > 0) c.drawRect(0, 0, getWidth(), solidEnd, solidPaint());
        c.drawRect(0, solidEnd, getWidth(), h, fadePaint);
      }
    };
    addView(topFade, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, topInset + Screen.dp(56f + 56f)));

    // the top: only the title and who is chosen — nothing to press there but a small ✕ (Back does the same)
    top = new LinearLayout(context);
    top.setOrientation(LinearLayout.HORIZONTAL);
    top.setGravity(Gravity.CENTER_VERTICAL);
    ImageView close = new ImageView(context);
    close.setImageResource(R.drawable.baseline_close_24);
    close.setColorFilter(Theme.iconColor());
    close.setScaleType(ImageView.ScaleType.CENTER);
    close.setOnClickListener(v -> host.close());
    top.addView(close, new LinearLayout.LayoutParams(Screen.dp(52f), Screen.dp(52f)));
    LinearLayout titles = new LinearLayout(context);
    titles.setOrientation(LinearLayout.VERTICAL);
    title = new TextView(context);
    title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f);
    title.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    title.setTextColor(Theme.textAccentColor());
    title.setText(Lang.getString(R.string.SendTo));
    subtitle = new TextView(context);
    subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    subtitle.setTextColor(Theme.textDecentColor());
    subtitle.setSingleLine();
    subtitle.setEllipsize(TextUtils.TruncateAt.END);
    titles.addView(title);
    titles.addView(subtitle);
    top.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    // (user 2026-12-20 «в поле ввода убери иконку человечка, поставь смайлик… наверху продублировать маленьким пузыриком,
    // что выбрано без имени или без подписи»): the person bubble moved to the header, beside who is chosen
    options = new OptionsView(context);
    LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(44f));
    op.rightMargin = Screen.dp(10f);
    top.addView(options, op);
    LayoutParams tp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f));
    tp.topMargin = topInset;
    addView(top, tp);
    veilHeight = tp.topMargin + Screen.dp(56f);

    // the bottom: folders, search, then the comment and «Send» once a chat is chosen
    // (user 2026-12-16 «вверху размыто, симпатично, а внизу нет — равноправно»): the bottom is the top's mirror — the
    // list fades into a see-through veil, the same as under the title; touches on the fade go to the list
    bottom = new LinearLayout(context) {
      private final Paint fade = new Paint();
      private int fadeFor;

      @Override
      protected void dispatchDraw (@NonNull Canvas c) {
        int edge = bottomFade;
        int filling = Theme.fillingColor();
        if (fadeFor != filling + edge) {
          fadeFor = filling + edge;
          fade.setShader(new LinearGradient(0, 0, 0, edge, filling & 0xffffff, ColorUtils.alphaColor(.94f, filling), Shader.TileMode.CLAMP));
        }
        c.drawRect(0, 0, getWidth(), edge, fade);
        c.drawRect(0, edge, getWidth(), getHeight(), solidPaint());
        super.dispatchDraw(c);
      }
    };
    bottom.setWillNotDraw(false);
    bottom.setOrientation(LinearLayout.VERTICAL);
    bottom.setPadding(0, bottomFade, 0, Screen.dp(8f));

    chipsScroll = new HorizontalScrollView(context);
    chipsScroll.setHorizontalScrollBarEnabled(false);
    chips = new LinearLayout(context);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    chipsScroll.addView(chips);
    // (user 2026-12-20, vivo video «пузыри должны заменяться на поле поиска бесшовно, чтобы чат не подпрыгивал… пузырики
    // немножечко поднять, нижнюю иконку прижать»): the folders' row is as tall as the comment's — choosing a chat the search
    // rises into the folders' place and the comment takes the search's, the panel keeps its height, the list stays put
    bottom.addView(chipsScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(CHIPS_ROW_DP)));

    searchRow = new LinearLayout(context);
    searchRow.setOrientation(LinearLayout.HORIZONTAL);
    searchRow.setGravity(Gravity.CENTER_VERTICAL);
    searchRow.setBackground(pill(ColorUtils.alphaColor(.08f, Theme.textAccentColor())));
    if (host.showAccount()) {
      // (user 2026-12-20, «первый»): as the grid's header avatar, but at the thumb — a tap asks whom to share as
      FrameLayout account = new FrameLayout(context);
      org.thunderdog.challegram.widget.AvatarView avatar = new org.thunderdog.challegram.widget.AvatarView(context);
      avatar.setUser(tdlib.account());
      account.addView(avatar, new FrameLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f), Gravity.CENTER));
      account.setContentDescription(tdlib.account().getLongName());
      account.setOnClickListener(v -> host.pickAccount());
      searchRow.addView(account, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
    } else {
      ImageView lens = new ImageView(context);
      lens.setImageResource(R.drawable.baseline_search_24);
      lens.setColorFilter(Theme.textDecentColor());
      lens.setScaleType(ImageView.ScaleType.CENTER);
      searchRow.addView(lens, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
    }
    searchField = field(context, Lang.getString(R.string.Search));
    searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    searchField.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
      @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }
      @Override public void afterTextChanged (Editable s) { setQuery(s.toString().trim()); }
    });
    searchRow.addView(searchField, new LinearLayout.LayoutParams(0, Screen.dp(44f), 1f));
    clearSearch = new ImageView(context);
    clearSearch.setImageResource(R.drawable.baseline_close_24);
    clearSearch.setColorFilter(Theme.textDecentColor());
    clearSearch.setScaleType(ImageView.ScaleType.CENTER);
    clearSearch.setVisibility(View.GONE);
    clearSearch.setOnClickListener(v -> searchField.setText(""));
    searchRow.addView(clearSearch, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
    // the whole pill opens the search, not only its text (a tap at its edge went past the field)
    searchRow.setOnClickListener(v -> { searchField.requestFocus(); Keyboard.show(searchField); });
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f));
    sp.setMargins(Screen.dp(12f), Screen.dp(4f), Screen.dp(12f), 0);
    bottom.addView(searchRow, sp);

    commentRow = new LinearLayout(context);
    commentRow.setOrientation(LinearLayout.HORIZONTAL);
    commentRow.setGravity(Gravity.CENTER_VERTICAL);
    // (user 2026-12-20, «вариант 1»): the comment pill carries at its left a bubble with the person — crossed out when
    // forwarding without the name; a second bubble with the caption comes out from under it when without captions too
    LinearLayout commentPill = new LinearLayout(context);
    commentPill.setOrientation(LinearLayout.HORIZONTAL);
    commentPill.setGravity(Gravity.CENTER_VERTICAL);
    commentPill.setBackground(pill(ColorUtils.alphaColor(.08f, Theme.textAccentColor())));
    commentPill.setPadding(Screen.dp(4f), 0, 0, 0);
    // (user 2026-12-20 «почему в списке у поля ввода нет кнопки смайлов? там стандартное поле должно быть: сначала иконка
    // имя/подпись, потом смайлы»): the smiley after the bubble, the chat's emoji panel under the field
    emojiButton = new ImageView(context);
    emojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
    emojiButton.setColorFilter(Theme.iconColor());
    emojiButton.setScaleType(ImageView.ScaleType.CENTER);
    emojiButton.setContentDescription(Lang.getString(R.string.Tgx101SavedEmoji));
    emojiButton.setOnClickListener(v -> {
      if (emojiShown) closeEmoji(true);
      else openEmoji();
    });
    commentPill.addView(emojiButton, new LinearLayout.LayoutParams(Screen.dp(40f), Screen.dp(44f)));
    commentField = field(context, Lang.getString(R.string.AddComment));
    commentField.setOnClickListener(v -> { if (emojiShown) closeEmoji(true); });
    commentField.setPadding(0, 0, Screen.dp(16f), 0);
    commentPill.addView(commentField, new LinearLayout.LayoutParams(0, Screen.dp(44f), 1f));
    commentRow.addView(commentPill, new LinearLayout.LayoutParams(0, Screen.dp(44f), 1f));
    send = new SendView(context);
    send.setContentDescription(Lang.getString(R.string.Send));
    send.setOnClickListener(v -> host.send(commentField.getText().toString()));
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Screen.dp(SEND_SIZE_DP), Screen.dp(SEND_ROW_DP));
    bp.leftMargin = Screen.dp(4f);
    commentRow.addView(send, bp);
    // hold: the ticks «without the name / captions», without sound, later… and with several chats who they are
    MenuDecor decor = new MenuDecor() {
      @Override
      public View header (Context context, Runnable closeMenu) {
        return pickedRow(context, closeMenu);
      }

      @Override
      public void onOptionsChanged () {
        options.update(true);
      }
    };
    host.attachSendMenu(send, () -> commentField.getText().toString(), decor);
    // (emulator h66: no bubble — the messages' properties come after the window is built): shown once they say so
    options.setOnClickListener(v -> {
      if (!host.noNameAvailable()) return;
      boolean on = !host.noNameOn();
      host.setForwardOptions(on, false);
      options.update(true);
      host.showHint(v, Lang.getString(on ? R.string.Tgx101ShareHintNoName : R.string.Tgx101ShareHintWithName));
    });
    host.attachOptionsMenu(options, decor); // a hold: both ticks (nothing while they can't be chosen)
    options.setContentDescription(Lang.getString(R.string.Tgx101ForwardNoName));
    options.update(false);
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    cp.setMargins(Screen.dp(12f), Screen.dp(COMMENT_GAP_DP), Screen.dp(12f), 0);
    commentRow.setVisibility(View.GONE);
    bottom.addView(commentRow, cp);

    LayoutParams bl = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    addView(bottom, bl);
    bottom.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
      int pad = b - t - bottomFade / 2; // the last row sits half in the fade, as under the title
      setListBottom(pad, ob - ot > 0);
    });
    list.setPadding(0, veilHeight, 0, 0);

    buildChips();
    refresh();
  }

  private Paint solidPaint () {
    solid.setColor(ColorUtils.alphaColor(.94f, Theme.fillingColor()));
    return solid;
  }

  private static Drawable pill (int color) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(Screen.dp(22f));
    return d;
  }

  private EditText field (Context context, String hint) {
    EditText e = new org.thunderdog.challegram.widget.Tgx101Field(context);
    e.setBackground(null);
    e.setHint(hint);
    e.setSingleLine();
    e.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    e.setTextColor(Theme.textAccentColor());
    e.setHintTextColor(Theme.textDecentColor());
    e.setPadding(0, 0, 0, 0);
    return e;
  }

  /** (2026-12-20, emulator h64 «после снятия отметки список прыгает на одну строку»): the rows glide with the panel */
  private void setListBottom (int pad, boolean animated) {
    int from = list.getPaddingBottom();
    if (padAnimator != null) {
      if (padAnimator.isRunning() && (Integer) padAnimator.getAnimatedValue() != from) from = (Integer) padAnimator.getAnimatedValue();
      padAnimator.cancel();
      padAnimator = null;
    }
    if (from == pad) return;
    if (!animated || insetJumped || Math.abs(pad - from) < Screen.dp(12f)) { // the keyboard (it rides by imeShift), the first layout: as is
      insetJumped = false;
      applyListPad(pad);
      return;
    }
    padAnimator = android.animation.ValueAnimator.ofInt(from, pad);
    padAnimator.setDuration(220);
    padAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
    padAnimator.addUpdateListener(a -> applyListPad((Integer) a.getAnimatedValue()));
    padAnimator.start();
  }

  private void applyListPad (int pad) {
    padBase = pad;
    int drawn = Math.max(0, pad - Math.round(imeShift));
    if (list.getPaddingBottom() != drawn) list.setPadding(0, veilHeight, 0, drawn);
  }

  /** the share sheet tells where the keyboard is this frame, against where the panel is laid out for */
  public void setImeShift (float shift) {
    imeShiftAt = android.os.SystemClock.uptimeMillis();
    if (imeShift == shift) return;
    imeShift = shift;
    bottom.setTranslationY(shift);
    if (padAnimator == null || !padAnimator.isRunning()) applyListPad(padBase);
  }

  /** the window's bottom inset — navigation bar or keyboard */
  public void setBottomInset (int inset) {
    if (bottomInset != inset && Math.abs(inset - bottomInset) >= Screen.dp(12f) && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && isLaidOut()) {
      // the keyboard comes or goes: the panel stays where it was until the keyboard's own frames move it
      insetJumped = true;
      // (emulator 2026-12-20, one frame of rows jumping as the keyboard went): the panel grows or shrinks by the same
      // amount in this very layout — the rows' room is moved now, not a frame later from the panel's layout listener
      if (padAnimator != null) { padAnimator.cancel(); padAnimator = null; }
      padBase += inset - bottomInset;
      final long at = android.os.SystemClock.uptimeMillis();
      setImeShift(imeShift + inset - bottomInset);
      imeShiftAt = at;
      postDelayed(() -> { // no keyboard frames came (a resize without animation): settle where laid out
        if (imeShiftAt == at && imeShift != 0f) {
          org.thunderdog.challegram.Tgx101Diag.mark("share list: no keyboard frames after the inset changed, settling");
          setImeShift(0f);
        }
      }, 400);
    }
    bottomInset = inset;
    if (emojiShown && inset > Screen.dp(120f)) closeEmoji(false); // the system keyboard took the panel's place
    int pad = Screen.dp(8f) + inset;
    if (bottom.getPaddingBottom() != pad) bottom.setPadding(0, bottomFade, 0, pad);
  }

  /** the window's top inset — the status bar, none at the bottom half of a split screen */
  public void setTopInset (int inset) {
    if (topInset != inset) {
      topInset = inset;
      applyHeight();
    }
  }

  private void applyHeight () {
    float heightDp = getHeight() / Screen.density();
    compact = heightDp > 0 && heightDp < 560f;
    tiny = heightDp > 0 && heightDp < 360f;
    bottomFade = Screen.dp(compact ? 12f : BOTTOM_FADE_DP);
    if (bottom.getPaddingTop() != bottomFade) bottom.setPadding(0, bottomFade, 0, bottom.getPaddingBottom());
    LayoutParams tp = (LayoutParams) top.getLayoutParams();
    if (tp.topMargin != topInset) {
      tp.topMargin = topInset;
      top.setLayoutParams(tp);
    }
    top.setVisibility(tiny ? View.GONE : View.VISIBLE); // the smallest window: the chats first, Back closes
    veilHeight = tiny ? topInset : topInset + Screen.dp(56f);
    LayoutParams fp = (LayoutParams) topFade.getLayoutParams();
    int fadeHeight = veilHeight + Screen.dp(compact ? 16f : 56f);
    if (fp.height != fadeHeight) {
      fp.height = fadeHeight;
      topFade.setLayoutParams(fp);
    }
    topFade.invalidate();
    if (list.getPaddingTop() != veilHeight) list.setPadding(0, veilHeight, 0, list.getPaddingBottom());
    updateBottomRows();
  }

  private void buildChips () {
    chips.removeAllViews();
    CharSequence[] names = host.folderNames();
    if (names.length < 2) {
      chipsScroll.setVisibility(View.GONE);
      return;
    }
    int current = host.currentFolder();
    for (int i = 0; i < names.length; i++) {
      final int index = i;
      TextView chip = new TextView(getContext());
      chip.setText(names[i]);
      chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      chip.setGravity(Gravity.CENTER);
      chip.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
      boolean on = i == current;
      int accent = Theme.getColor(ColorId.textLink);
      chip.setTextColor(on ? accent : Theme.textDecentColor());
      chip.setBackground(pill(on ? ColorUtils.alphaColor(.16f, accent) : ColorUtils.alphaColor(.06f, Theme.textAccentColor())));
      chip.setOnClickListener(v -> {
        if (index != host.currentFolder()) {
          // the folders stay while searching (2026-12-20): a folder tapped there ends the search and shows the folder
          if (!isQueryEmpty()) searchField.setText("");
          host.selectFolder(index);
          buildChips();
          refresh();
          list.scrollToPosition(0);
        }
      });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(34f));
      p.rightMargin = Screen.dp(6f);
      p.gravity = Gravity.CENTER_VERTICAL;
      chips.addView(chip, p);
    }
  }

  private void setQuery (String q) {
    if (q.equals(query)) return;
    query = q;
    clearSearch.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
    updateBottomRows();
    if (q.isEmpty()) {
      refresh();
      return;
    }
    final int generation = ++searchGeneration;
    host.search(q, result -> UI.post(() -> {
      if (generation != searchGeneration || isQueryEmpty()) return;
      shown = result;
      adapter.notifyDataSetChanged();
      list.scrollToPosition(0); // the best match right over the field
    }));
  }

  private boolean isQueryEmpty () {
    return query.isEmpty();
  }

  /** the chats changed (loaded more, folder switched) */
  public void refresh () {
    if (!isQueryEmpty()) return;
    shown = new ArrayList<>(host.chats());
    adapter.notifyDataSetChanged();
    updateHeader();
  }

  private void updateBottomRows () {
    boolean chosen = host.selectedCount() > 0;
    boolean commentShown = commentRow.getVisibility() == View.VISIBLE;
    // (user's vivo video 2026-12-20 17:49 «начинаю печатать — снизу пусто, эту пустоту нужно заполнить»): the folders stay
    // while searching — no empty row and nothing jumps
    boolean chipsWanted = !(chosen || chips.getChildCount() == 0);
    boolean searchWanted = !(tiny && chosen && isQueryEmpty());
    // (user 2026-12-20, vivo video «когда закрываю поиск, всё очень резко, уходит вниз»): searching, the folders only fade —
    // their room is kept, so leaving the search moves nothing; a chosen chat gives the room to the search (see CHIPS_ROW_DP)
    int chipsVisibility = compact || chips.getChildCount() == 0 || chosen ? View.GONE : chipsWanted ? View.VISIBLE : View.INVISIBLE;
    if ((commentShown != chosen || chipsScroll.getVisibility() != chipsVisibility || (searchRow.getVisibility() == View.VISIBLE) != searchWanted) && android.os.Build.VERSION.SDK_INT >= 19 && androidx.core.view.ViewCompat.isLaidOut(this)) {
      // the comment and «Send» rise in while the folders fade — together, not one after another (AutoTransition's order
      // faded out, then moved, then faded in: three steps)
      android.transition.TransitionSet t = new android.transition.TransitionSet();
      t.setOrdering(android.transition.TransitionSet.ORDERING_TOGETHER);
      t.addTransition(new android.transition.Fade()).addTransition(new android.transition.ChangeBounds());
      t.setDuration(220);
      t.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
      android.transition.TransitionManager.beginDelayedTransition(bottom, t);
    }
    if (!chosen) closeEmoji(false);
    commentRow.setVisibility(chosen ? View.VISIBLE : View.GONE);
    chipsScroll.setVisibility(chipsVisibility);
    // the smallest window with a chat chosen: the comment and «Send» only — more chats are picked in the list itself
    searchRow.setVisibility(searchWanted ? View.VISIBLE : View.GONE);
  }

  private void updateHeader () {
    int count = host.selectedCount();
    typeSubtitle(count == 0 ? Lang.lowercase(Lang.getString(R.string.SelectChats)) : host.selectedNames().toString());
    send.invalidate(); // the count on it
    options.update(false); // the messages' properties may have come since
    updateBottomRows();
  }

  // (user 2026-12-20, «имена должны появляться… как печатается»): the names of the chosen are typed in and taken away
  private Tgx101Typewriter subtitleTyping;

  private void typeSubtitle (String target) {
    if (subtitleTyping == null) {
      subtitleTyping = new Tgx101Typewriter(subtitle, new Tgx101Typewriter.Target() {
        @Override public CharSequence current () { return subtitle.getText(); }
        @Override public void show (CharSequence text) { subtitle.setText(text); }
      });
    }
    subtitleTyping.type(target);
  }

  private void onPicked () {
    updateHeader();
    adapter.notifyDataSetChanged();
    if (!isQueryEmpty()) {
      // (user's vivo video 2026-12-20 17:48 «клавиатура закрываться не должна — выбрал одного, ищу дальше»): the query
      // is cleared for the next one, the keyboard stays
      searchField.setText("");
    }
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    int filling = Theme.fillingColor();
    // the veil: the chat under it shows through at the top, the list sits on solid ground from the middle down
    veilPaint.setShader(new LinearGradient(0, 0, 0, h * .55f,
      ColorUtils.alphaColor(.82f, filling), filling, Shader.TileMode.CLAMP));
    if (h != oldh) post(this::applyHeight); // a split screen's half, the smallest window: compact
  }

  @Override
  protected void onDraw (Canvas c) {
    c.drawRect(0, 0, getWidth(), getHeight(), veilPaint);
    super.onDraw(c);
  }

  // The bubbles in the comment field: the person (without the name), and the caption coming out from under it

  private static final float BUBBLE_RADIUS_DP = 15f, BUBBLE_STEP_DP = 22f;

  private class OptionsView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float second; // 0 — the caption bubble hidden under the first, 1 — out beside it
    private float target;
    private android.animation.ValueAnimator animator;

    OptionsView (Context context) {
      super(context);
      if (android.os.Build.VERSION.SDK_INT >= 21) {
        setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ColorUtils.alphaColor(.12f, Theme.textAccentColor())), null, null));
      }
    }

    private int widthFor (float second) {
      return Screen.dp(6f + BUBBLE_RADIUS_DP * 2f + 4f) + Math.round(Screen.dp(BUBBLE_STEP_DP) * second);
    }

    void update (boolean animated) {
      // shared from another app (or messages that can't be copied): no bubble, the field as it was
      boolean available = host.noNameAvailable() && host.selectedCount() > 0;
      setVisibility(available ? View.VISIBLE : View.GONE);
      int left = 0; // the smiley before it keeps the room
      if (commentField.getPaddingLeft() != left) commentField.setPadding(left, 0, Screen.dp(16f), 0);
      float to = host.noCaptionsOn() ? 1f : 0f;
      if (animator != null && animator.isRunning()) {
        if (target == to) return; // already on its way there
        animator.cancel();
      }
      target = to;
      if (!animated || !androidx.core.view.ViewCompat.isLaidOut(this)) {
        second = to;
        requestLayout();
      } else if (second != to) {
        animator = android.animation.ValueAnimator.ofFloat(second, to);
        animator.setDuration(220);
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
        animator.addUpdateListener(a -> { second = (float) a.getAnimatedValue(); requestLayout(); invalidate(); });
        animator.start();
      }
      invalidate();
      send.invalidate();
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      setMeasuredDimension(widthFor(second), MeasureSpec.getSize(heightMeasureSpec));
    }

    @Override
    protected void onDraw (@NonNull Canvas c) {
      int filling = Theme.fillingColor(), accent = Theme.getColor(ColorId.textLink);
      int field = filling; // the header's veil under us
      float r = Screen.dp(BUBBLE_RADIUS_DP), cy = getHeight() / 2f, cx = Screen.dp(6f) + r;
      boolean noName = host.noNameOn();
      if (second > 0f) { // drawn first: it comes out from under the person
        drawBubble(c, cx + Screen.dp(BUBBLE_STEP_DP) * second, cy, r, R.drawable.baseline_file_caption_24, true, accent, filling, field, second);
      }
      drawBubble(c, cx, cy, r, R.drawable.baseline_person_24, noName, accent, filling, field, 1f);
    }

    private void drawBubble (Canvas c, float x, float y, float r, int icon, boolean on, int accent, int filling, int field, float alpha) {
      int bg = on ? ColorUtils.compositeColor(field, ColorUtils.alphaColor(.22f, accent)) : ColorUtils.fromToArgb(filling, Theme.textAccentColor(), .16f);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(ColorUtils.alphaColor(alpha, field));
      c.drawCircle(x, y, r + Screen.dp(2f), paint); // a ring of the field's colour parts the two
      paint.setColor(ColorUtils.alphaColor(alpha, bg));
      c.drawCircle(x, y, r, paint);
      int iconColor = ColorUtils.alphaColor(alpha, on ? accent : Theme.textDecentColor());
      c.save();
      c.scale(.75f, .75f, x, y);
      org.thunderdog.challegram.tool.Drawables.drawCentered(c, org.thunderdog.challegram.tool.Drawables.get(getResources(), icon), x, y, org.thunderdog.challegram.tool.Paints.getPorterDuffPaint(iconColor));
      c.restore();
      if (on) {
        float d = r * .5f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Screen.dp(4.4f));
        paint.setColor(ColorUtils.alphaColor(alpha, bg)); // a gap along the stroke
        c.drawLine(x - d, y - d, x + d, y + d, paint);
        paint.setStrokeWidth(Screen.dp(1.8f));
        paint.setColor(iconColor);
        c.drawLine(x - d, y - d, x + d, y + d, paint);
        paint.setStyle(Paint.Style.FILL);
      }
    }
  }

  // «Send»: the round button and the count of chats on it

  private static final float SEND_SIZE_DP = 56f, SEND_RADIUS_DP = 22f;
  /** the comment's row under the search: a 4 dp gap and «Send» 52 dp tall (its circle is 44) — 56 in all, the folders'
   *  row is the same, so the panel is as tall with a chat chosen or not */
  private static final float COMMENT_GAP_DP = 4f, SEND_ROW_DP = 52f, CHIPS_ROW_DP = COMMENT_GAP_DP + SEND_ROW_DP;

  private class SendView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint countPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    SendView (Context context) {
      super(context);
      countPaint.setTextSize(Screen.dp(11f));
      countPaint.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      if (android.os.Build.VERSION.SDK_INT >= 21) {
        setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff), null, null));
      }
    }

    @Override
    protected void onDraw (@NonNull Canvas c) {
      int accent = Theme.getColor(ColorId.textLink), filling = Theme.fillingColor();
      float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Screen.dp(SEND_RADIUS_DP);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(accent);
      c.drawCircle(cx, cy, r, paint);
      c.save();
      c.scale(1.2f, 1.2f, cx, cy);
      org.thunderdog.challegram.tool.Drawables.drawCentered(c, org.thunderdog.challegram.tool.Drawables.get(getResources(), R.drawable.deproko_baseline_send_24), cx, cy, org.thunderdog.challegram.tool.Paints.getPorterDuffPaint(0xffffffff));
      c.restore();

      // (user 2026-12-20, vivo «иконки сливаются», «пера не видно»): the count is a dark chip of the panel's colour,
      // not the button's blue; «without the name» moved into the comment field — the feather is free and 20 % bigger
      int chip = ColorUtils.fromToArgb(filling, Theme.textAccentColor(), .16f);

      // more than one chat: how many, at the top right
      int count = host.selectedCount();
      if (count > 1) {
        String text = String.valueOf(count);
        countPaint.setColor(Theme.textAccentColor());
        float tw = countPaint.measureText(text);
        float bh = Screen.dp(20f), bw = Math.max(bh, tw + Screen.dp(10f));
        float bx = Math.min(getWidth() - bw / 2f - Screen.dp(2f), cx + r * .74f), by = Math.max(bh / 2f + Screen.dp(2f), cy - r * .74f);
        rect.set(bx - bw / 2f, by - bh / 2f, bx + bw / 2f, by + bh / 2f);
        rect.inset(-Screen.dp(2f), -Screen.dp(2f));
        paint.setColor(filling);
        c.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, paint);
        rect.inset(Screen.dp(2f), Screen.dp(2f));
        paint.setColor(chip);
        c.drawRoundRect(rect, bh / 2f, bh / 2f, paint);
        c.drawText(text, bx - tw / 2f, by - (countPaint.ascent() + countPaint.descent()) / 2f, countPaint);
      }
    }
  }

  // The chosen chats over the hold menu of «Send»: small avatars in a row, swiped sideways when long; a tap takes one away

  private static final float PICKED_HEIGHT_DP = 56f, PICKED_WIDTH_DP = 50f, PICKED_RADIUS_DP = 18f; // 36 dp: smaller than the rows' 44

  private View pickedRow (Context context, Runnable closeMenu) {
    HorizontalScrollView scroll = new HorizontalScrollView(context);
    scroll.setHorizontalScrollBarEnabled(false);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(Screen.dp(6f), 0, Screen.dp(6f), 0);
    android.animation.LayoutTransition t = new android.animation.LayoutTransition();
    t.disableTransitionType(android.animation.LayoutTransition.APPEARING);
    t.disableTransitionType(android.animation.LayoutTransition.CHANGE_APPEARING);
    row.setLayoutTransition(t); // one taken away fades, the rest move over
    for (TGFoundChat chat : host.selectedChats()) {
      row.addView(new PickedView(context, chat, row, closeMenu), new LinearLayout.LayoutParams(Screen.dp(PICKED_WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT));
    }
    scroll.addView(row);
    scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(PICKED_HEIGHT_DP)));
    return scroll;
  }

  private void onUnpicked () {
    updateHeader();
    adapter.notifyDataSetChanged();
  }

  private class PickedView extends View {
    final TGFoundChat chat;
    private final AvatarReceiver avatar = new AvatarReceiver(this);
    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    PickedView (Context context, TGFoundChat chat, LinearLayout row, Runnable closeMenu) {
      super(context);
      this.chat = chat;
      avatar.requestChat(tdlib, chat.getAnyId(), AvatarReceiver.Options.NO_ANIMATION);
      if (android.os.Build.VERSION.SDK_INT >= 21) {
        setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ColorUtils.alphaColor(.12f, Theme.textAccentColor())), null, null));
      }
      setContentDescription(chat.isSelfChat() ? Lang.getString(R.string.SavedMessages) : chat.getSingleLineTitle().toString());
      setOnClickListener(v -> host.toggle(v, chat, () -> {
        onUnpicked();
        row.removeView(this);
        if (host.selectedCount() == 0) closeMenu.run(); // nobody left to send to
      }));
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      avatar.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      avatar.detach();
    }

    @Override
    protected void onDraw (@NonNull Canvas c) {
      int r = Screen.dp(PICKED_RADIUS_DP), cx = getWidth() / 2, cy = getHeight() / 2;
      avatar.setBounds(cx - r, cy - r, cx + r, cy + r);
      avatar.draw(c);
      // the ✕ at the top corner, cut out of the avatar by a ring of the menu's colour
      float bx = cx + r * .72f, by = cy - r * .72f, br = Screen.dp(8f);
      badgePaint.setStyle(Paint.Style.FILL);
      badgePaint.setColor(Theme.fillingColor());
      c.drawCircle(bx, by, br + Screen.dp(2f), badgePaint);
      badgePaint.setColor(Theme.textDecentColor());
      c.drawCircle(bx, by, br, badgePaint);
      badgePaint.setStyle(Paint.Style.STROKE);
      badgePaint.setStrokeWidth(Screen.dp(1.6f));
      badgePaint.setStrokeCap(Paint.Cap.ROUND);
      badgePaint.setColor(Theme.fillingColor());
      float d = br * .4f;
      c.drawLine(bx - d, by - d, bx + d, by + d, badgePaint);
      c.drawLine(bx - d, by + d, bx + d, by - d, badgePaint);
    }
  }

  // Rows

  private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
      RowView row = new RowView(parent.getContext());
      row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(64f)));
      return new RecyclerView.ViewHolder(row) { };
    }

    @Override
    public void onBindViewHolder (@NonNull RecyclerView.ViewHolder holder, int position) {
      ((RowView) holder.itemView).setChat(shown.get(position));
    }

    @Override
    public int getItemCount () {
      return shown.size();
    }

    @Override
    public void onViewAttachedToWindow (@NonNull RecyclerView.ViewHolder holder) {
      ((RowView) holder.itemView).avatar.attach();
    }

    @Override
    public void onViewDetachedFromWindow (@NonNull RecyclerView.ViewHolder holder) {
      ((RowView) holder.itemView).avatar.detach();
    }
  }

  private class RowView extends View {
    final AvatarReceiver avatar = new AvatarReceiver(this);
    private TGFoundChat chat;
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private String titleText;

    RowView (Context context) {
      super(context);
      titlePaint.setTextSize(Screen.sp(17f));
      titlePaint.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      if (android.os.Build.VERSION.SDK_INT >= 21) {
        setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ColorUtils.alphaColor(.12f, Theme.textAccentColor())), null, new android.graphics.drawable.ColorDrawable(0xffffffff)));
      }
      // as the iPhone app: a tap opens the chat; a hold chooses it, and then taps choose more
      setOnClickListener(v -> {
        if (chat == null) return;
        if (host.selectedCount() > 0 || !host.openChat(v, chat)) host.toggle(v, chat, Tgx101ShareList.this::onPicked);
      });
      setOnLongClickListener(v -> {
        if (chat == null) return false;
        // (user 2026-12-20 «двойная вибрация»): the system already buzzes for a handled long press
        host.toggle(v, chat, Tgx101ShareList.this::onPicked);
        return true;
      });
    }

    private float checkFactor;
    private boolean checkShown;
    private android.animation.ValueAnimator checkAnimator;

    void setChat (TGFoundChat chat) {
      boolean same = this.chat != null && this.chat.getAnyId() == chat.getAnyId();
      this.chat = chat;
      boolean checked = host.isChecked(chat.getAnyId());
      if (!same) {
        if (checkAnimator != null) checkAnimator.cancel();
        checkShown = checked;
        checkFactor = checked ? 1f : 0f;
      } else if (checked != checkShown) {
        checkShown = checked;
        if (checkAnimator != null) checkAnimator.cancel();
        checkAnimator = android.animation.ValueAnimator.ofFloat(checkFactor, checked ? 1f : 0f);
        checkAnimator.setDuration(checked ? 260 : 180);
        checkAnimator.setInterpolator(checked ? new android.view.animation.OvershootInterpolator(2.2f) : new android.view.animation.DecelerateInterpolator());
        checkAnimator.addUpdateListener(a -> { checkFactor = (float) a.getAnimatedValue(); invalidate(); });
        checkAnimator.start();
      }
      avatar.requestChat(tdlib, chat.getAnyId(), AvatarReceiver.Options.NO_ANIMATION);
      titleText = chat.isSelfChat() ? Lang.getString(R.string.SavedMessages) : chat.getFullTitle();
      layoutTitle();
      invalidate();
    }

    private void layoutTitle () {
      if (getWidth() > 0 && titleText != null) {
        float avail = getWidth() - Screen.dp(80f) - Screen.dp(16f);
        titleText = TextUtils.ellipsize(chat.isSelfChat() ? Lang.getString(R.string.SavedMessages) : chat.getFullTitle(), titlePaint, avail, TextUtils.TruncateAt.END).toString();
      }
    }

    @Override
    protected void onSizeChanged (int w, int h, int oldw, int oldh) {
      super.onSizeChanged(w, h, oldw, oldh);
      layoutTitle();
    }

    @Override
    protected void onDraw (@NonNull Canvas c) {
      if (chat == null) return;
      boolean checked = checkShown;
      float f = checkFactor;
      int full = Screen.dp(22f), cx = Screen.dp(16f) + full, cy = getHeight() / 2;
      int r = Math.round(full - Screen.dp(3f) * Math.min(1f, Math.max(0f, f))); // the avatar steps back a little for the ring
      avatar.setBounds(cx - r, cy - r, cx + r, cy + r);
      avatar.draw(c);
      int accent = Theme.getColor(ColorId.textLink);
      if (f > 0f) {
        r = full;
        c.save();
        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeWidth(Screen.dp(2f));
        checkPaint.setColor(ColorUtils.alphaColor(Math.min(1f, f), accent));
        c.drawCircle(cx, cy, r, checkPaint);
        // the tick in a filled circle at the avatar's corner, popping in
        float bx = cx + r * .72f, by = cy + r * .72f, br = Screen.dp(9f) * f;
        c.scale(1f, 1f);
        checkPaint.setStyle(Paint.Style.FILL);
        checkPaint.setColor(Theme.fillingColor());
        c.drawCircle(bx, by, br + Screen.dp(2f) * f, checkPaint);
        checkPaint.setColor(accent);
        c.drawCircle(bx, by, br, checkPaint);
        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setColor(0xffffffff);
        checkPaint.setStrokeWidth(Screen.dp(1.8f) * Math.min(1f, f));
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(bx - br * .45f, by, bx - br * .1f, by + br * .38f, checkPaint);
        c.drawLine(bx - br * .1f, by + br * .38f, bx + br * .48f, by - br * .35f, checkPaint);
        c.restore();
      }
      titlePaint.setColor(ColorUtils.fromToArgb(Theme.textAccentColor(), accent, Math.min(1f, Math.max(0f, f))));
      if (titleText != null) {
        c.drawText(titleText, Screen.dp(80f), cy - (titlePaint.ascent() + titlePaint.descent()) / 2f, titlePaint);
      }
    }
  }

  // ---- the emoji panel (as the storage's field)

  private final ImageView emojiButton;
  private org.thunderdog.challegram.widget.KeyboardFrameLayout keyboardFrame;
  private boolean emojiShown;

  private void openEmoji () {
    if (emojiShown) return;
    if (keyboardFrame == null) {
      keyboardFrame = new org.thunderdog.challegram.widget.KeyboardFrameLayout(getContext());
      keyboardFrame.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      keyboardFrame.setParentView(bottom, this, this);
      keyboardFrame.contentView.emojiLayout.initWithMediasEnabled(host.controller(), false, this, host.controller(), false);
      keyboardFrame.contentView.emojiLayout.setLayoutParams(me.vkryl.android.widget.FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      bottom.addView(keyboardFrame);
    }
    boolean wasKeyboard = host.controller().getKeyboardState();
    keyboardFrame.setVisible(true);
    emojiShown = true;
    emojiButton.setImageResource(R.drawable.baseline_keyboard_24);
    org.thunderdog.challegram.Tgx101Diag.mark("share list: the emoji panel (keyboard was " + (wasKeyboard ? "open" : "closed") + ")");
    if (wasKeyboard) keyboardFrame.hideKeyboard(commentField);
  }

  private void closeEmoji (boolean showKeyboard) {
    if (!emojiShown) return;
    emojiShown = false;
    if (keyboardFrame != null) {
      keyboardFrame.setVisible(false);
      if (showKeyboard) keyboardFrame.showKeyboard(commentField);
    }
    emojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
  }

  public boolean emojiShown () {
    return emojiShown;
  }

  /** back closes the panel first */
  public boolean onBackPressed () {
    if (emojiShown) {
      closeEmoji(false);
      return true;
    }
    if (!isQueryEmpty()) { // (vivo 2026-12-20): back with a query ends the search first, as in the grid — not the window
      searchField.setText("");
      searchField.clearFocus();
      return true;
    }
    return false;
  }

  /** something for back to do before the window closes: the emoji panel, the search */
  public boolean wantsBack () {
    return emojiShown || !isQueryEmpty();
  }

  private void insertText (String text) {
    if (text == null || text.isEmpty()) return;
    int a = Math.max(0, commentField.getSelectionStart()), b = Math.max(0, commentField.getSelectionEnd());
    commentField.getText().replace(Math.min(a, b), Math.max(a, b), text);
  }

  @Override
  public void onEnterEmoji (String emoji) {
    insertText(emoji);
  }

  @Override
  public void onEnterCustomEmoji (org.thunderdog.challegram.component.sticker.TGStickerObj sticker) {
    insertText(sticker != null ? sticker.getAllEmoji() : null); // the comment is plain text: the emoji it stands for
  }

  @Override
  public android.widget.EditText tgx101EmojiField () {
    return commentField;
  }

  @Override
  public void onDeleteEmoji () {
    if (commentField.length() > 0) commentField.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DEL));
  }

  @Override
  public boolean isEmojiInputEmpty () {
    return commentField.getText().length() == 0;
  }

  @Override
  public int[] displayBaseViewWithAnchor (org.thunderdog.challegram.component.chat.EmojiToneHelper context, View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    return org.thunderdog.challegram.component.chat.EmojiToneHelper.defaultDisplay(context, anchorView, viewToDisplay, viewWidth, viewHeight, horizontalMargin, horizontalOffset, verticalOffset, this, bottom, keyboardFrame);
  }

  @Override
  public void removeView (org.thunderdog.challegram.component.chat.EmojiToneHelper context, View displayedView) {
    removeView(displayedView);
  }
}

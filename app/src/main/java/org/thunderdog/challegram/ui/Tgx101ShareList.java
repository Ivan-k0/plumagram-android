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
public class Tgx101ShareList extends FrameLayout {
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
    CharSequence selectedNames ();
    void send (String comment);
    void attachSendMenu (View sendButton, java.util.function.Supplier<String> comment);
    void close ();
  }

  private final Tdlib tdlib;
  private final Host host;
  private final RecyclerView list;
  private final Adapter adapter = new Adapter();
  private final LinearLayout bottom;
  private final HorizontalScrollView chipsScroll;
  private final LinearLayout chips;
  private final EditText searchField, commentField;
  private final ImageView clearSearch;
  private final LinearLayout commentRow;
  private final TextView title, subtitle;
  private final Paint veilPaint = new Paint();
  private final Paint fadePaint = new Paint(), solid = new Paint();
  private View topFade;
  private static final float BOTTOM_FADE_DP = 36f;
  private int veilHeight;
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
      @Override
      protected void onSizeChanged (int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        int filling = Theme.fillingColor();
        fadePaint.setShader(new LinearGradient(0, veilHeight - Screen.dp(8f), 0, h, ColorUtils.alphaColor(.94f, filling), 0x00000000 | (filling & 0xffffff), Shader.TileMode.CLAMP));
      }

      @Override
      protected void onDraw (@NonNull Canvas c) {
        c.drawRect(0, 0, getWidth(), veilHeight - Screen.dp(8f), solidPaint());
        c.drawRect(0, veilHeight - Screen.dp(8f), getWidth(), getHeight(), fadePaint);
      }
    };
    addView(topFade, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, org.thunderdog.challegram.navigation.HeaderView.getTopOffset() + Screen.dp(56f + 56f)));

    // the top: only the title and who is chosen — nothing to press there but a small ✕ (Back does the same)
    LinearLayout top = new LinearLayout(context);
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
    LayoutParams tp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f));
    tp.topMargin = org.thunderdog.challegram.navigation.HeaderView.getTopOffset();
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
        int edge = Screen.dp(BOTTOM_FADE_DP);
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
    bottom.setPadding(0, Screen.dp(BOTTOM_FADE_DP), 0, Screen.dp(8f));

    chipsScroll = new HorizontalScrollView(context);
    chipsScroll.setHorizontalScrollBarEnabled(false);
    chips = new LinearLayout(context);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    chipsScroll.addView(chips);
    bottom.addView(chipsScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(40f)));

    LinearLayout searchRow = new LinearLayout(context);
    searchRow.setOrientation(LinearLayout.HORIZONTAL);
    searchRow.setGravity(Gravity.CENTER_VERTICAL);
    searchRow.setBackground(pill(ColorUtils.alphaColor(.08f, Theme.textAccentColor())));
    ImageView lens = new ImageView(context);
    lens.setImageResource(R.drawable.baseline_search_24);
    lens.setColorFilter(Theme.textDecentColor());
    lens.setScaleType(ImageView.ScaleType.CENTER);
    searchRow.addView(lens, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f)));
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
    commentField = field(context, Lang.getString(R.string.AddComment));
    commentField.setBackground(pill(ColorUtils.alphaColor(.08f, Theme.textAccentColor())));
    commentField.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);
    commentRow.addView(commentField, new LinearLayout.LayoutParams(0, Screen.dp(44f), 1f));
    ImageView send = new ImageView(context);
    send.setImageResource(R.drawable.deproko_baseline_send_24);
    send.setColorFilter(0xffffffff);
    send.setScaleType(ImageView.ScaleType.CENTER);
    GradientDrawable round = new GradientDrawable();
    round.setShape(GradientDrawable.OVAL);
    round.setColor(Theme.getColor(ColorId.textLink));
    send.setBackground(round);
    send.setOnClickListener(v -> host.send(commentField.getText().toString()));
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Screen.dp(48f), Screen.dp(48f));
    bp.leftMargin = Screen.dp(8f);
    commentRow.addView(send, bp);
    host.attachSendMenu(send, () -> commentField.getText().toString()); // hold: without sound, without the name, later…
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    cp.setMargins(Screen.dp(12f), Screen.dp(8f), Screen.dp(12f), 0);
    commentRow.setVisibility(View.GONE);
    bottom.addView(commentRow, cp);

    LayoutParams bl = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    addView(bottom, bl);
    bottom.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
      int pad = b - t - Screen.dp(BOTTOM_FADE_DP) / 2; // the last row sits half in the fade, as under the title
      if (list.getPaddingBottom() != pad) list.setPadding(0, veilHeight, 0, pad);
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
    EditText e = new EditText(context);
    e.setBackground(null);
    e.setHint(hint);
    e.setSingleLine();
    e.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    e.setTextColor(Theme.textAccentColor());
    e.setHintTextColor(Theme.textDecentColor());
    e.setPadding(0, 0, 0, 0);
    return e;
  }

  /** the window's bottom inset — navigation bar or keyboard */
  public void setBottomInset (int inset) {
    int pad = Screen.dp(8f) + inset;
    if (bottom.getPaddingBottom() != pad) bottom.setPadding(0, Screen.dp(BOTTOM_FADE_DP), 0, pad);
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
    boolean chipsShown = chipsScroll.getVisibility() == View.VISIBLE;
    boolean chipsWanted = !(chosen || !isQueryEmpty() || chips.getChildCount() == 0);
    if ((commentShown != chosen || chipsShown != chipsWanted) && android.os.Build.VERSION.SDK_INT >= 19 && androidx.core.view.ViewCompat.isLaidOut(this)) {
      // the comment and «Send» rise in, the folders step aside — not a jump
      android.transition.AutoTransition t = new android.transition.AutoTransition();
      t.setDuration(220);
      t.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
      android.transition.TransitionManager.beginDelayedTransition(bottom, t);
    }
    commentRow.setVisibility(chosen ? View.VISIBLE : View.GONE);
    // while searching or with chats chosen the folders step aside — the field and the comment stay at the thumb
    chipsScroll.setVisibility(chosen || !isQueryEmpty() || chips.getChildCount() == 0 ? View.GONE : View.VISIBLE);
  }

  private void updateHeader () {
    int count = host.selectedCount();
    subtitle.setText(count == 0 ? Lang.lowercase(Lang.getString(R.string.SelectChats)) : host.selectedNames());
    updateBottomRows();
  }

  private void onPicked () {
    updateHeader();
    adapter.notifyDataSetChanged();
    if (!isQueryEmpty()) {
      searchField.setText(""); // chosen from the search: back to the list, as the grid did
      Keyboard.hide(searchField);
    }
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    int filling = Theme.fillingColor();
    // the veil: the chat under it shows through at the top, the list sits on solid ground from the middle down
    veilPaint.setShader(new LinearGradient(0, 0, 0, h * .55f,
      ColorUtils.alphaColor(.82f, filling), filling, Shader.TileMode.CLAMP));
  }

  @Override
  protected void onDraw (Canvas c) {
    c.drawRect(0, 0, getWidth(), getHeight(), veilPaint);
    super.onDraw(c);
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
        v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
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
      avatar.requestChat(tdlib, chat.getAnyId(), AvatarReceiver.Options.NONE);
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
}

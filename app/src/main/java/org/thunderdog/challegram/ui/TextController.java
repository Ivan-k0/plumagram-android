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
 *
 * File created on 17/03/2016 at 15:53
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.TGMimeType;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextWrapper;
import org.thunderdog.challegram.widget.SectionedRecyclerView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;

import me.vkryl.android.util.MultipleViewProvider;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;

public class TextController extends ViewController<TextController.Arguments> implements OptionDelegate, Handler.Callback, Menu, MoreDelegate {
  private static final int MODE_RAW_TEXT = 1;
  private static final int MODE_FILE = 2;

  public static class Arguments {
    private int mode, views;
    private String title;
    private String string;
    private String mimeType;

    private Arguments () { }

    public static Arguments fromFile (String title, String filePath, String mimeType) {
      Arguments args;
      args = new Arguments();
      args.mode = MODE_FILE;
      args.title = title;
      args.string = filePath;
      args.mimeType = mimeType;
      return args;
    }

    public static Arguments fromRawText (String title, String rawText, String mimeType) {
      Arguments args;
      args = new Arguments();
      args.mode = MODE_RAW_TEXT;
      args.title = title;
      args.string = rawText;
      args.mimeType = mimeType;
      return args;
    }

    public Arguments setViews (int views) {
      this.views = views;
      return this;
    }
  }

  public TextController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_text;
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_text;
  }

  @Override
  protected boolean swipeNavigationEnabled () {
    // TGx101 (user 2026-12-06 screenshot «тут не должны работать свайпы назад, только системный жест»)
    return false;
  }

  @Override
  protected int getBackButton () {
    return tgx101Editing ? BackHeaderButton.TYPE_CLOSE : BackHeaderButton.TYPE_BACK;
  }

  // TGx101 (user 2026-12-06 «нажатие на кнопку не явное», picked «вариант А» + «кнопку стрелка, что отменяет действие
  // назад»): ✎ in the header starts editing; while editing the header is ✕ (leave editing), ↶ (undo a step), ✓ (save a copy)
  private org.thunderdog.challegram.navigation.HeaderButton tgx101EditButton, tgx101UndoButton, tgx101DoneButton, tgx101MoreButton;

  @Override
  protected boolean allowMenuReuse () {
    return false; // TGx101: the header buttons are this screen's own (kept in fields, clicks to this instance) — a reopened screen would get the closed one's
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_text) {
      tgx101UndoButton = header.addButton(menu, R.id.btn_tgx101Undo, R.drawable.baseline_undo_24, 49f, this, getHeaderIconColorId());
      tgx101EditButton = header.addButton(menu, R.id.btn_edit, R.drawable.baseline_edit_24, 49f, this, getHeaderIconColorId());
      tgx101DoneButton = header.addButton(menu, R.id.btn_done, R.drawable.baseline_check_24, 52f, this, getHeaderIconColorId());
      tgx101MoreButton = header.addMoreButton(menu, this);
      tgx101UpdateHeaderButtons();
    }
  }

  private void tgx101UpdateHeaderButtons () {
    boolean canEdit = tgx101SelectableView != null && filePath != null && tgx101PageView == null;
    if (tgx101EditButton != null) tgx101EditButton.setVisibility(canEdit && !tgx101Editing ? View.VISIBLE : View.GONE);
    if (tgx101MoreButton != null) tgx101MoreButton.setVisibility(tgx101Editing ? View.GONE : View.VISIBLE);
    if (tgx101DoneButton != null) tgx101DoneButton.setVisibility(tgx101Editing ? View.VISIBLE : View.GONE);
    if (tgx101UndoButton != null) {
      tgx101UndoButton.setVisibility(tgx101Editing ? View.VISIBLE : View.GONE);
      tgx101UndoButton.setAlpha(tgx101Undo.isEmpty() ? .4f : 1f);
    }
    // (user 2026-12-10 screenshot «налазит значок на название»): the title kept room for one button (49 dp) while ✎ and ⋮
    // both stand there — it ran under ✎. The room is what the shown buttons take
    if (headerCell != null) {
      int room = 0;
      for (View b : new View[] {tgx101UndoButton, tgx101EditButton, tgx101DoneButton, tgx101MoreButton}) {
        if (b != null && b.getVisibility() == View.VISIBLE) room += b.getLayoutParams() != null && b.getLayoutParams().width > 0 ? b.getLayoutParams().width : Screen.dp(49f);
      }
      room = Math.max(Screen.dp(49f), room);
      ViewGroup.LayoutParams lp = headerCell.getLayoutParams();
      if (lp instanceof ViewGroup.MarginLayoutParams) {
        ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) lp;
        int left = Lang.rtl() ? room : m.leftMargin, right = Lang.rtl() ? m.rightMargin : room;
        if (m.leftMargin != left || m.rightMargin != right) {
          m.leftMargin = left;
          m.rightMargin = right;
          headerCell.setLayoutParams(m);
        }
      }
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_more) {
      showMore();
    } else if (id == R.id.btn_edit) {
      tgx101SetEditing(true);
    } else if (id == R.id.btn_done) {
      if (tgx101Changed() && !tgx101SaveCopy()) return;
      tgx101SetEditing(false); // saved (or nothing changed): back to reading
    } else if (id == R.id.btn_tgx101Undo) {
      tgx101UndoStep();
    }
  }

  private void showMore () {
    IntList ids = new IntList(2);
    StringList strings = new StringList(2);

    /* TODO
    ids.append(R.id.btn_search);
    strings.append(R.string.Search);*/

    if (filePath != null && U.canOpenFile(new File(filePath), mimeType)) {
      ids.append(R.id.btn_openLink);
      strings.append(R.string.Tgx101OpenWith);
    }

    if (canCopyText()) {
      if (tgx101SelectableView == null && tgx101PageView == null) { // TGx101 (the Word page selects by itself): select any piece (Tgx101SelectTextController); a selectable text needs none
        ids.append(R.id.btn_messageSelectText);
        strings.append(R.string.SelectText);
      }
      ids.append(R.id.btn_copyText);
      strings.append(R.string.CopyText);

      if (getArgumentsStrict().mode == MODE_RAW_TEXT) {
        ids.append(R.id.btn_share);
        strings.append(R.string.Share);
      }
    }

    showMore(ids.get(), strings.get(), 0);
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_openLink) {
      File file = new File(filePath);
      Tgx101OpenWith.choose(this, file, Tgx101OpenWith.KIND_TEXT, StringUtils.isEmpty(mimeType) ? "text/plain" : mimeType, () -> { }); // the built-in: stay here
    } else if (id == R.id.btn_share) {
      Intents.shareText(toCopyText());
    } else if (id == R.id.btn_copyText) {
      copyText();
    } else if (id == R.id.btn_messageSelectText) {
      tgx101SelectText(0);
    } else if (id == R.id.btn_edit) {
      tgx101SetEditing(true);
    } else if (id == R.id.btn_saveFile) {
      tgx101SaveCopy();
    } else if (id == R.id.btn_discard) {
      tgx101SetEditing(false);
    } else if (id == R.id.btn_search) {
      openSearchMode();
    }
  }

  private int views;

  private SectionedRecyclerView contentView;
  private FrameLayoutFix wrapperView;
  /** TGx101: the loaded text as one selectable view (Tgx101SelectTextController.INLINE_MAX_CHARS), null — the line list */
  private android.widget.ScrollView tgx101SelectableView;
  private Handler handler;
  private DoubleHeaderView headerCell;

  @Override
  protected View onCreateView (Context context) {
    headerCell = new DoubleHeaderView(context);
    headerCell.setThemedTextColor(this);
    headerCell.initWithMargin(Screen.dp(49f), true);

    contentView = new SectionedRecyclerView(context);
    contentView.setItemAnimator(null);
    contentView.setHideSections();
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.setSectionedAdapter(adapter = new TextAdapter(contentView, this));

    handler = new Handler(Looper.getMainLooper(), this);

    loadText();

    wrapperView = new FrameLayoutFix(context);
    ViewSupport.setThemedBackground(wrapperView, ColorId.filling, this);
    wrapperView.addView(contentView);

    return wrapperView;
  }

  @Override
  public View getViewForApplyingOffsets () {
    return contentView;
  }

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  public void onConfigurationChanged (Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    contentView.invalidateScrollbarFactor();
    contentView.layoutSectionStuff();
    adapter.prepareTexts();
  }

  private android.webkit.WebView tgx101PageView;

  @android.annotation.SuppressLint("SetJavaScriptEnabled")
  private void tgx101ShowPage (Tgx101Docx.Result page) {
    if (isDestroyed() || tgx101PageView != null) return;
    android.webkit.WebView web;
    try {
      web = new android.webkit.WebView(context);
    } catch (Throwable t) { // no WebView on the device: the line reader
      Log.w("TGx101 docx: no WebView", t);
      displayText(page.text);
      return;
    }
    android.webkit.WebSettings ws = web.getSettings();
    ws.setJavaScriptEnabled(false);
    ws.setAllowFileAccess(false);
    ws.setAllowContentAccess(false);
    ws.setBlockNetworkLoads(true);
    ws.setUseWideViewPort(true);
    ws.setLoadWithOverviewMode(true);
    ws.setSupportZoom(true);
    ws.setBuiltInZoomControls(true);
    ws.setDisplayZoomControls(false);
    web.setWebViewClient(new android.webkit.WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading (android.webkit.WebView view, String url) {
        return true; // the page has no links of its own to follow
      }
    });
    web.setBackgroundColor(org.thunderdog.challegram.theme.Theme.getColor(ColorId.filling));
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    web.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    web.loadDataWithBaseURL(null, page.html, "text/html", "UTF-8", null);
    tgx101PageView = web;
    wrapperView.addView(web);
    contentView.setVisibility(View.GONE);
    int lines = 1;
    for (int i = 0; i < page.text.length(); i++) if (page.text.charAt(i) == '\n') lines++;
    displayProgress(Math.max(1, lines - 1), false);
    tgx101UpdateHeaderButtons();
  }

  /** TGx101 (user 2026-12-06 «почему при нажатии мне открывается доп экран а не выделяет текст сразу?»): a text that is
   * not huge is shown selectable right here — a hold selects a word at once, the handles take it further */
  private void tgx101ShowSelectable () {
    if (isDestroyed() || tgx101SelectableView != null || rawText == null || rawText.isEmpty() || rawText.length() > Tgx101SelectTextController.INLINE_MAX_CHARS) return;
    tgx101SelectableView = Tgx101SelectTextController.createSelectableView(context, rawText);
    int first = ((androidx.recyclerview.widget.LinearLayoutManager) contentView.getLayoutManager()).findFirstVisibleItemPosition();
    float[] place = Tgx101FilePlace.load(filePath);
    if (first <= 0 && place != null && place[0] > 0) {
      Tgx101SelectTextController.scrollToOffset(tgx101SelectableView, (int) place[0]);
    } else if (first > 0) {
      Tgx101SelectTextController.scrollToLine(tgx101SelectableView, rawText, first);
    }
    wrapperView.addView(tgx101SelectableView);
    contentView.setVisibility(View.GONE);
    tgx101UpdateHeaderButtons();
  }

  // TGx101 (user 2026-12-06 «лёгкий редактор»): ⋮ → «Редактировать» turns the text into a field right in place (the
  // place and size kept); «Сохранить копию» writes it next to the original's name and asks — Downloads or send.
  // The original file stays as it was; Back with changes asks whether to keep them
  private boolean tgx101Editing;
  private CharSequence tgx101Subtitle;

  private String tgx101CurrentText () {
    if (tgx101SelectableView == null) return rawText;
    android.widget.TextView view = (android.widget.TextView) tgx101SelectableView.getChildAt(0);
    return view != null ? view.getText().toString() : rawText;
  }

  private boolean tgx101Changed () {
    return tgx101Editing && rawText != null && !rawText.equals(tgx101CurrentText());
  }

  private void tgx101SetEditing (boolean editing) {
    if (tgx101SelectableView == null || editing == tgx101Editing) return;
    int top = Tgx101SelectTextController.topOffset(tgx101SelectableView);
    android.widget.ScrollView next = Tgx101SelectTextController.createSelectableView(context, rawText, editing);
    wrapperView.removeView(tgx101SelectableView);
    tgx101SelectableView = next;
    wrapperView.addView(next);
    if (top > 0) Tgx101SelectTextController.scrollToOffset(next, top);
    tgx101Editing = editing;
    tgx101Undo.clear();
    tgx101LastEditAt = 0;
    if (!editing) org.thunderdog.challegram.tool.Keyboard.hide(next.getChildAt(0));
    if (editing && next.getChildAt(0) instanceof android.widget.EditText) {
      ((android.widget.EditText) next.getChildAt(0)).addTextChangedListener(new android.text.TextWatcher() {
        @Override
        public void beforeTextChanged (CharSequence s, int start, int count, int after) {
          if (tgx101Undoing) return;
          long now = android.os.SystemClock.uptimeMillis();
          // a run of typing is one step: a new step starts after a pause
          if (tgx101Undo.isEmpty() || now - tgx101LastEditAt > TGX101_UNDO_PAUSE) {
            tgx101Undo.addLast(new Object[] {s.toString(), start});
            long chars = 0;
            for (Object[] step : tgx101Undo) chars += ((String) step[0]).length();
            while (tgx101Undo.size() > 1 && (tgx101Undo.size() > TGX101_UNDO_STEPS || chars > TGX101_UNDO_CHARS)) {
              chars -= ((String) tgx101Undo.removeFirst()[0]).length();
            }
            tgx101UpdateHeaderButtons();
          }
          tgx101LastEditAt = now;
        }
        @Override
        public void onTextChanged (CharSequence s, int start, int before, int count) { }
        @Override
        public void afterTextChanged (android.text.Editable s) { }
      });
    }
    if (editing) tgx101Subtitle = headerCell.getSubtitle();
    headerCell.setSubtitle(editing ? Lang.getString(R.string.Tgx101FileEditing) : tgx101Subtitle);
    if (headerView != null) headerView.getBackButton().setButtonFactor(getBackButton());
    tgx101UpdateHeaderButtons();
  }

  private static final long TGX101_UNDO_PAUSE = 800;
  private static final int TGX101_UNDO_STEPS = 100;
  private static final long TGX101_UNDO_CHARS = 4_000_000;
  /** the text before each step: {text, cursor} */
  private final java.util.ArrayDeque<Object[]> tgx101Undo = new java.util.ArrayDeque<>();
  private long tgx101LastEditAt;
  private boolean tgx101Undoing;

  private void tgx101UndoStep () {
    if (tgx101Undo.isEmpty() || tgx101SelectableView == null || !(tgx101SelectableView.getChildAt(0) instanceof android.widget.EditText)) return;
    android.widget.EditText field = (android.widget.EditText) tgx101SelectableView.getChildAt(0);
    Object[] step = tgx101Undo.removeLast();
    String text = (String) step[0];
    tgx101Undoing = true;
    try {
      field.setText(text);
      field.setSelection(Math.max(0, Math.min((Integer) step[1], text.length())));
    } finally {
      tgx101Undoing = false;
    }
    tgx101LastEditAt = 0; // the next typing is a step of its own
    tgx101UpdateHeaderButtons();
  }

  private boolean tgx101SaveCopy () {
    final String text = tgx101CurrentText();
    final String name = getArguments() != null && getArguments().title != null ? getArguments().title : new File(filePath).getName();
    String ext = name.lastIndexOf('.') > 0 ? name.substring(name.lastIndexOf('.') + 1) : "txt";
    final File out = new File(Tgx101FileExport.freshFolder(), Tgx101FileExport.withSuffix(name, Lang.getString(R.string.Tgx101FileEditedSuffix), ext));
    try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(out), java.nio.charset.StandardCharsets.UTF_8)) {
      w.write(text);
    } catch (Throwable t) {
      UI.showToast(R.string.Error, Toast.LENGTH_SHORT);
      return false;
    }
    rawText = text; // saved: Back no longer asks
    Tgx101FileExport.offer(this, java.util.Collections.singletonList(out), mimeType != null ? mimeType : "text/plain");
    return true;
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (tgx101Editing && !tgx101Changed()) { // ✕ or Back with nothing changed: back to reading, the screen stays
      if (commit) tgx101SetEditing(false);
      return true;
    }
    if (tgx101Changed()) {
      if (commit) {
        showOptions(Lang.getString(R.string.Tgx101FileKeepChanges), new int[] {R.id.btn_saveFile, R.id.btn_discard}, new String[] {Lang.getString(R.string.Tgx101FileSaveCopy), Lang.getString(R.string.Tgx101FileDiscardEdits)}, (v, id) -> {
          if (id == R.id.btn_saveFile) { if (tgx101SaveCopy()) tgx101SetEditing(false); }
          else if (id == R.id.btn_discard) tgx101SetEditing(false);
          return true;
        });
      }
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  /** TGx101: where the file was left (Tgx101FilePlace) — the character at the top of the selectable text */
  private void tgx101SavePlace () {
    if (filePath == null || tgx101SelectableView == null) return;
    Tgx101FilePlace.save(filePath, Tgx101SelectTextController.topOffset(tgx101SelectableView), 0);
  }

  @Override
  public void onBlur () {
    super.onBlur();
    tgx101SavePlace();
  }

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    tgx101SavePlace();
  }

  @Override
  public void destroy () {
    tgx101SavePlace();
    if (tgx101PageView != null) {
      tgx101PageView.destroy();
      tgx101PageView = null;
    }
    super.destroy();
  }

  /** TGx101 (user 2026-12-05 «выделение текста внутри приложения»): the whole text, free to select, from {@code line} */
  void tgx101SelectText (int line) {
    if (rawText == null) {
      UI.showToast(R.string.TextNotLoadedHint, Toast.LENGTH_SHORT);
      return;
    }
    Tgx101SelectTextController.open(this, getArguments() != null ? getArguments().title : null, rawText, line);
  }

  private boolean canCopyText () {
    return rawText != null;
  }

  public void showCopy () {
    if (rawText != null && rawText.trim().length() > 0) {
      showOptions(new int[] {R.id.btn_copyText}, new String[] {Lang.getString(R.string.CopyText)});
    }
  }

  private String copyLine;

  public void showCopy (int index, String line) {
    if (line == null) {
      return;
    }
    String trimmed = line.trim();
    if (trimmed.length() == 0) {
      return;
    }
    copyLine = line;
    showOptions(trimmed, new int[] {R.id.btn_copyLine}, new String[] {Lang.getString(R.string.CopyLine) + " " + (index + 1)}, null, new int[] {R.drawable.baseline_content_copy_24}, Config.MAX_COPY_TEXT_LINE_COUNT, null, null);
  }

  private void copyText () {
    if (rawText == null) {
      UI.showToast(R.string.TextNotLoadedHint, Toast.LENGTH_SHORT);
    } else {
      UI.copyText(toCopyText(), R.string.CopiedText);
    }
  }

  private CharSequence toCopyText () {
    if (getArgumentsStrict().mode == MODE_RAW_TEXT) {
      return TD.toExpandableQuoteCopyText(rawText);
    }
    return rawText;
  }

  @Override
  public boolean onOptionItemPressed (View optionItemView, int id) {
    if (id == R.id.btn_copyLine) {
      UI.copyText(copyLine, R.string.CopiedText);
    } else if (id == R.id.btn_copyText) {
      copyText();
    }
    return true;
  }

  private String mimeType;
  private String filePath;

  private void loadText () {
    Arguments args = getArguments();
    if (args == null) {
      return;
    }
    mimeType = args.mimeType;
    views = args.views;
    headerCell.setTitle(args.title);
    switch (args.mode) {
      case MODE_FILE: {
        loadFile(filePath = args.string);
        break;
      }
      case MODE_RAW_TEXT: {
        displayText(args.string);
        break;
      }
    }
  }

  private static final int READ_PROGRESS = 0;
  private static final int DISPLAY_LINES = 1;
  private static final int READ_COMPLETE = 2;
  private static final int POST_INVALIDATE = 3;

  private void displayProgress (int readCount, boolean loading) {
    if (loading) {
      headerCell.setSubtitle(Lang.format(R.string.ReadingXLine, readCount + 1));
    } else if (views > 0) {
      headerCell.setSubtitle(Lang.getCharSequence(R.string.format_linesAndViews, Lang.pluralBold(R.string.xLines, readCount), Lang.pluralBold(R.string.xViews, views)));
    } else {
      headerCell.setSubtitle(Lang.pluralBold(R.string.xLines, readCount));
    }
  }

  private void onLineProgress (int readCount) {
    handler.sendMessage(Message.obtain(handler, READ_PROGRESS, readCount, 0));
  }

  private void postLines (int lineCount, ArrayList<LineCell> lines) {
    handler.sendMessage(Message.obtain(handler, DISPLAY_LINES, lineCount, 0, lines));
  }

  private void onLinesLoaded (int totalCount, ArrayList<LineCell> lines) {
    handler.sendMessage(Message.obtain(handler, READ_COMPLETE, totalCount, 0, lines));
  }

  private void postInvalidate () {
    handler.sendMessage(Message.obtain(handler, POST_INVALIDATE));
  }

  @Override
  @SuppressWarnings("unchecked")
  public boolean handleMessage (Message msg) {
    switch (msg.what) {
      case READ_PROGRESS: {
        displayProgress(msg.arg1, true);
        return true;
      }
      case DISPLAY_LINES: {
        displayLines((ArrayList<LineCell>) msg.obj, msg.arg1);
        return true;
      }
      case READ_COMPLETE: {
        displayProgress(msg.arg1, false);
        displayLines((ArrayList<LineCell>) msg.obj, msg.arg1);
        tgx101ShowSelectable();
        return true;
      }
      case POST_INVALIDATE: {
        invalidateAll();
        return true;
      }
    }
    return false;
  }

  private void loadFile (final String file) {
    final int orientation = UI.getOrientation();
    final int width = Screen.currentWidth();
    Background.instance().post(() -> {
      final ArrayList<LineCell> lines = new ArrayList<>();
      int i = 0;
      BufferedReader br = null;
      try {
        // TGx101 (user 2026-12-10 screenshots «как вьюер… если цветное — цветное, если жирное — жирное»): a Word file is
        // shown as a page (Tgx101Docx), its plain text kept for copying; the line reader only when the page cannot be made
        if (tgx101IsDocx(file, getArguments() != null ? getArguments().mimeType : null)) {
          try {
            final Tgx101Docx.Result page = Tgx101Docx.read(file, org.thunderdog.challegram.theme.Theme.isDark(),
              org.thunderdog.challegram.theme.Theme.getColor(ColorId.text), org.thunderdog.challegram.theme.Theme.getColor(ColorId.textLink));
            rawText = page.text;
            UI.post(() -> tgx101ShowPage(page));
            return;
          } catch (Throwable pageError) {
            Log.w("TGx101 docx page", pageError);
          }
        }
        String docx = tgx101IsDocx(file, getArguments() != null ? getArguments().mimeType : null) ? tgx101DocxText(file) : null;
        br = new BufferedReader(docx != null ? new java.io.StringReader(docx) : new FileReader(file));
        StringBuilder b = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
          checkProgress(i);
          if (i != 0) {
            b.append('\n');
          }
          b.append(line);
          lines.add(new LineCell(TextController.this, i++, line));
          if (isDestroyed()) {
            break;
          }
          if (i % 100 == 0) {
            postLines(i, lines);
          }
          if (i == LINE_COUNT_LIMIT) {
            break;
          }
        }
        br.close();
        rawText = b.toString();
      } catch (Throwable t) {
        Log.e("Cannot read file %s", t, file);
        lines.add(new LineCell(TextController.this, i++, "CHALLEGRAM TEXT READER: Error reading file:"));
        lines.add(new LineCell(TextController.this, i++, Log.toString(t)));
        if (br != null) {
          try {
            br.close();
          } catch (Throwable t2) {
            Log.w("Cannot close BufferedReader", t2);
          }
        }
      }
      onLinesLoaded(i, lines);
    });
  }

  public static boolean tgx101IsDocx (@androidx.annotation.Nullable String path, @androidx.annotation.Nullable String mimeType) {
    return (path != null && path.toLowerCase(java.util.Locale.ROOT).endsWith(".docx")) || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(mimeType);
  }

  /** the paragraphs of a .docx (word/document.xml): w:t is text, w:tab a tab, w:br / w:cr a line break, w:p ends a paragraph */
  private static String tgx101DocxText (String path) throws Exception {
    try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(path)) {
      java.util.zip.ZipEntry entry = zip.getEntry("word/document.xml");
      if (entry == null) throw new java.io.IOException("not a Word document");
      org.xmlpull.v1.XmlPullParser parser = android.util.Xml.newPullParser();
      parser.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
      parser.setInput(zip.getInputStream(entry), "UTF-8");
      StringBuilder b = new StringBuilder();
      boolean inText = false;
      for (int ev = parser.getEventType(); ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT; ev = parser.next()) {
        String name = parser.getName();
        if (ev == org.xmlpull.v1.XmlPullParser.START_TAG) {
          if ("w:t".equals(name)) inText = true;
          else if ("w:tab".equals(name)) b.append('\t');
          else if ("w:br".equals(name) || "w:cr".equals(name)) b.append('\n');
        } else if (ev == org.xmlpull.v1.XmlPullParser.END_TAG) {
          if ("w:t".equals(name)) inText = false;
          else if ("w:p".equals(name)) b.append('\n');
        } else if (ev == org.xmlpull.v1.XmlPullParser.TEXT && inText) {
          b.append(parser.getText());
        }
      }
      return b.toString();
    }
  }

  private long lastProgressNotify;
  private static final long LINE_PROGRESS_TIME_THRESHOLD = 40l;
  private static final int LINE_COUNT_LIMIT = 100000;

  private String rawText;

  private void checkProgress (int lineId) {
    long time = System.currentTimeMillis();
    if (lineId == 0 || time - lastProgressNotify >= LINE_PROGRESS_TIME_THRESHOLD) {
      lastProgressNotify = time;
      onLineProgress(lineId);
    }
  }

  private void displayText (final String str) {
    if (isDestroyed()) {
      return;
    }

    if (!StringUtils.isEmpty(getArgumentsStrict().title))
      headerCell.setTitle(getArgumentsStrict().title);
    else
      headerCell.setTitle(R.string.Text);
    rawText = str;

    final int orientation = UI.getOrientation();
    final int width = Screen.currentWidth();

    Background.instance().post(() -> {
      final String[] raw = str.split("\n");
      final ArrayList<LineCell> lines = new ArrayList<>();
      int i = 0;
      for (String line : raw) {
        checkProgress(i);
        lines.add(new LineCell(TextController.this, i, line));
        i++;
        if (isDestroyed()) {
          return;
        }
        if (i % 100 == 0) {
          postLines(i, lines);
        }
        if (i == LINE_COUNT_LIMIT) {
          break;
        }
      }
      onLinesLoaded(i, lines);
    });
  }

  private void invalidateAll () {
    if (!isDestroyed()) {
      contentView.invalidateScrollbarFactor();
      contentView.layoutSectionStuff();
    }
  }

  private void displayLines (ArrayList<LineCell> lines, int lineCount) {
    if (!isDestroyed()) {
      adapter.displayLines(lines, lineCount);
    }
  }

  // Adapter stuff

  private TextAdapter adapter;

  private static class LineCell {
    private int id;
    private String idStr;
    private TextWrapper wrapper;
    private final int horizontalPadding, verticalPadding;
    private final MultipleViewProvider holder = new MultipleViewProvider();

    public LineCell (ViewController<?> context, int id, String line) {
      this.horizontalPadding = Screen.dp(6f);
      this.verticalPadding = Screen.dp(3f);

      this.id = id;
      this.idStr = Integer.toString(id + 1);
      this.wrapper = new TextWrapper(line, TGMessage.getTextStyleProvider(), TextColorSets.Regular.NORMAL)
        .setEntities(Text.makeEntities(line, Text.ENTITY_FLAGS_EXTERNAL, null, context.tdlib(), null), null)
        .addTextFlags(Text.FLAG_CUSTOM_LONG_PRESS | Text.FLAG_NO_TRIM | Text.FLAG_ARTICLE)
        .setViewProvider(holder);
      this.wrapper.prepare(Screen.currentWidth());
    }

    public void attach (View view) {
      holder.attachToView(view);
    }

    public void detach (View view) {
      holder.detachFromView(view);
    }

    private boolean prepared;

    public void prepareText (int width) {
      if (width > 0) {
        wrapper.prepare(width - horizontalPadding * 2);
        prepared = true;
      }
    }

    public long getId () {
      return id;
    }

    public String getIdStr () {
      return idStr;
    }

    public int getHeight (int width) {
      if (width > 0)
        prepareText(width);
      else if (!prepared)
        prepareText(Screen.currentWidth()); // FIXME
      return wrapper.getHeight() + verticalPadding * 2;
    }

    public boolean onTouchEvent (View view, MotionEvent e) {
      return wrapper.onTouchEvent(view, e);
    }

    public void draw (View view, Canvas c) {
      wrapper.draw(c, horizontalPadding, view.getMeasuredWidth() - horizontalPadding, 0, verticalPadding);
    }
  }

  private static class LineView extends View {
    private LineCell cell;

    public LineView (Context context) {
      super(context);
    }

    public LineCell getCell () {
      return cell;
    }

    public void setCell (LineCell cell) {
      if (this.cell == null || cell == null || cell.getId() != this.cell.getId()) {
        if (this.cell != null) {
          this.cell.detach(this);
        }
        this.cell = cell;
        if (cell != null) {
          cell.attach(this);
        }
        int height = cell == null ? 0 : cell.getHeight(getMeasuredWidth());
        int currentHeight = getMeasuredHeight();
        if (currentHeight != height && currentHeight > 0) {
          requestLayout();
          invalidate();
        }
      }
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec), cell == null ? getDefaultSize(getSuggestedMinimumHeight(), heightMeasureSpec) : MeasureSpec.makeMeasureSpec(cell.getHeight(MeasureSpec.getSize(widthMeasureSpec)), MeasureSpec.EXACTLY));
    }

    @Override
    public boolean onTouchEvent (MotionEvent event) {
      return (cell != null && cell.onTouchEvent(this, event)) || super.onTouchEvent(event);
    }

    @Override
    protected void onDraw (Canvas c) {
      if (cell != null) {
        cell.draw(this, c);
      }
    }
  }

  public static boolean isAcceptableMimeType (@NonNull String mimeType) {
    return TGMimeType.isPlainTextMimeType(mimeType);
  }

  private static class TextAdapter extends SectionedRecyclerView.SectionedAdapter implements View.OnClickListener {
    private TextController controller;
    private ArrayList<LineCell> lines;
    private int lineCount;

    public TextAdapter (SectionedRecyclerView parentView, TextController controller) {
      super(parentView);
      this.controller = controller;
    }

    public void displayLines (ArrayList<LineCell> lines, int lineCount) {
      int oldItemCount = this.lineCount;
      this.lines = lines;
      this.lineCount = lineCount;
      int added = lineCount - oldItemCount;
      if (added > 0) {
        updateSections();
        notifyItemRangeInserted(oldItemCount, added);
      }
    }

    public void prepareTexts () {
      if (lines != null) {
        final ArrayList<LineCell> cells = lines;
        final int lineCount = this.lineCount;
        final int width = Screen.currentWidth();
        Background.instance().post(() -> {
          for (int i = 0; i < lineCount; i++) {
            cells.get(i).prepareText(width);
            if (controller.isDestroyed()) {
              return;
            }
          }
          controller.postInvalidate();
        });
      }
    }

    @Override
    public int getSectionCount () {
      return lineCount;
    }

    @Override
    @NonNull
    public String getSectionName (int section) {
      return lines.get(section).getIdStr();
    }

    @Override
    public int getRowsInSection (int section) {
      return 1;
    }

    @Override
    public int getItemHeight () {
      return Screen.dp(25f);
    }

    public int getItemHeight (int adapterPosition) {
      return adapterPosition < 0 || adapterPosition >= lines.size() ? 0 : lines.get(adapterPosition).getHeight(0);
    }

    @Override
    public void onClick (View v) {
      if (lines.size() == 1) {
        controller.showCopy();
      } else {
        LineCell cell = ((LineView) v).getCell();
        if (cell != null) {
          controller.showCopy(cell.id, cell.wrapper.getText());
        }
      }
    }

    @Override
    public View createView (int viewType) {
      LineView view;

      view = new LineView(context);
      view.setOnClickListener(this);
      view.setOnLongClickListener(v -> { // TGx101: hold a line — select freely from it
        LineCell cell = ((LineView) v).getCell();
        controller.tgx101SelectText(cell != null ? cell.id : 0);
        return true;
      });
      Views.setClickable(view);
      RippleSupport.setTransparentSelector(view);
      view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      controller.addThemeInvalidateListener(view);

      return view;
    }

    @Override
    public void updateView (SectionedRecyclerView.SectionViewHolder holder, int position, boolean isUpdate) {
      ((LineView) holder.itemView).setCell(lines.get(position));
    }
  }
}

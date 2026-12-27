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
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** TGx101: the menu over a selected text — which buttons and styles it has and in what order, when writing and when reading. */
public class Tgx101FormatMenuController extends RecyclerViewController<Void> implements View.OnClickListener, Tgx101DragOrder.Callback {
  /** In the official order */
  public static final int[] IDS = {
    R.id.btn_bold, R.id.btn_italic, R.id.btn_monospace, R.id.btn_strikethrough, R.id.btn_underline,
    R.id.btn_link, R.id.btn_quote, R.id.btn_spoiler, R.id.btn_plain
  };
  private static final int[] NAMES = {
    R.string.TextFormatBold, R.string.TextFormatItalic, R.string.TextFormatCode, R.string.TextFormatStrikethrough, R.string.TextFormatUnderline,
    R.string.TextFormatLink, R.string.TextFormatQuote, R.string.TextFormatSpoiler, R.string.TextFormatClear
  };
  private static final int[] ICONS = {
    R.drawable.baseline_format_bold_24, R.drawable.baseline_format_italic_24, R.drawable.baseline_code_24, R.drawable.baseline_strikethrough_s_24, R.drawable.baseline_format_underlined_24,
    R.drawable.baseline_link_24, R.drawable.baseline_format_quote_close_24, R.drawable.baseline_eye_off_24, R.drawable.baseline_format_clear_24
  };

  public static int iconOf (int id) {
    int i = indexOf(IDS, id);
    return i >= 0 ? ICONS[i] : 0;
  }

  public static int nameOf (int id) {
    int i = indexOf(IDS, id);
    return i >= 0 ? NAMES[i] : 0;
  }

  /** Ids in the user's order; hidden ones are negative */
  public static int[] getOrder () {
    int[] saved = Settings.instance().getTgx101FormatMenu();
    ArrayList<Integer> result = new ArrayList<>();
    if (saved != null) {
      for (int entry : saved) {
        int id = Math.abs(entry);
        if (indexOf(IDS, id) != -1 && !result.contains(id) && !result.contains(-id)) {
          result.add(entry);
        }
      }
    }
    for (int id : IDS) {
      if (!result.contains(id) && !result.contains(-id)) {
        result.add(id);
      }
    }
    int[] order = new int[result.size()];
    for (int i = 0; i < order.length; i++) order[i] = result.get(i);
    return order;
  }

  // (user 2026-12-27 «меню кнопок мини редактора нужно переработать, там ничего не понятно» → mockup А): one menu at a time
  // under two tabs, drawn on top as it is in the chat; below it every button once, with a switch and «≡»
  private static final class Row {
    final String key; // of a button; null — a style
    final int style;
    boolean on;

    Row (String key, int style, boolean on) {
      this.key = key;
      this.style = style;
      this.on = on;
    }
  }

  private static final int BOARD = 1; // items before the ones that change with the tab

  private SettingsAdapter adapter;
  private Tgx101BarBoard board;
  private boolean writing = true;
  private Map<String, Tgx101BarApps.App> writeApps, readApps;

  public Tgx101FormatMenuController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101FormatMenu;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Tgx101SelectionMenu);
  }

  /** before Android 6 the menu over the field's text is the system's: only the styles in it are ours */
  private static boolean ownMenuInField () {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M;
  }

  private int bar () {
    return writing ? Tgx101BarOrder.BAR_INPUT : Tgx101BarOrder.BAR_MESSAGE;
  }

  private Map<String, Tgx101BarApps.App> apps () {
    return writing ? writeApps : readApps;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    readApps = Tgx101BarApps.find(context);
    writeApps = new LinkedHashMap<>(readApps);
    Tgx101BarApps.addSystem(writeApps); // Android adds its own ones only to a field
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (!(item.getData() instanceof Row)) return;
        Row row = (Row) item.getData();
        Tgx101BarApps.App app = row.key != null ? apps().get(row.key) : null;
        if (app != null) {
          if (app.icon != null) view.setIcon(app.icon);
          view.setData(app.app);
        }
        view.setTgx101EndRoom(Screen.dp(34f));
        view.getToggler().setRadioEnabled(row.on, isUpdate);
      }

      @Override
      protected SettingHolder initCustom (ViewGroup parent, int customViewType) {
        return new SettingHolder(new Tgx101BarBoard(context, new Tgx101BarBoard.Listener() {
          @Override
          public void onTab (boolean writing) {
            showTab(writing);
          }

          @Override
          public void onStylesInList (boolean inList) {
            Settings.instance().setTgx101FormatList(inList);
            board.startStage();
            updateBoard();
            board.showStage();
          }
        }));
      }

      @Override
      protected void modifyCustom (SettingHolder holder, int position, ListItem item, int customViewType, View view, boolean isUpdate) {
        board = (Tgx101BarBoard) view;
        updateBoard();
      }
    };
    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_CUSTOM));
    items.addAll(buildRows());
    adapter.setItems(items, false);
    recyclerView.setAdapter(adapter);
    Tgx101DragOrder.attach(recyclerView, adapter, this);
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    updateBoard();
  }

  private static int indexOf (int[] ids, int id) {
    for (int i = 0; i < ids.length; i++) {
      if (ids[i] == id) return i;
    }
    return -1;
  }

  private List<ListItem> buildRows () {
    List<ListItem> items = new ArrayList<>();
    if (!writing || ownMenuInField()) {
      items.add(new ListItem(ListItem.TYPE_HEADER, R.id.btn_tgx101DragSection, 0, R.string.Tgx101BarButtons));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      Map<String, Tgx101BarApps.App> apps = apps();
      for (String entry : Tgx101BarOrder.withApps(bar(), apps.keySet())) {
        String key = Tgx101BarOrder.bareKey(entry);
        Tgx101BarApps.App app = apps.get(key);
        Row row = new Row(key, 0, !entry.startsWith("-"));
        items.add((app != null ?
          new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_tgx101BarItem, app.icon == null ? R.drawable.baseline_apps_24 : 0, app.button) :
          new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101BarItem, Tgx101BarOrder.iconOf(key), Tgx101BarOrder.nameOf(key))).setData(row));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    if (writing) {
      items.add(new ListItem(ListItem.TYPE_HEADER, R.id.btn_tgx101DragSection, 0, R.string.Tgx101BarStyles));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (int entry : getOrder()) {
        int id = Math.abs(entry);
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101BarItem, iconOf(id), nameOf(id)).setData(new Row(null, id, entry > 0)));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    String hint = Lang.getString(R.string.Tgx101BarRowsHint);
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) hint = hint.replace("⋮", "«…»"); // no such sign in the old fonts: a blank box
    if (writing && !ownMenuInField()) hint = Lang.getString(R.string.Tgx101BarOldAndroid) + "\n\n" + hint;
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, hint));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101MenuOrderReset, R.drawable.baseline_undo_24, R.string.Tgx101BarReset));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    return items;
  }

  /** the board stays where it is, the rows under it change */
  private void rebuild () {
    adapter.removeRange(BOARD, adapter.getItems().size() - BOARD);
    adapter.addItems(BOARD, buildRows().toArray(new ListItem[0]));
    updateBoard();
  }

  private void showTab (boolean writing) {
    if (this.writing == writing) return;
    if (board == null) return;
    if (slide == null) {
      slide = new Tgx101TabSlide(getRecyclerView(), new Tgx101TabSlide.Target() {
        @Override
        public int fixedBottom () {
          return board.getTop() + board.tabsBottom();
        }

        @Override
        public void onSlide (float progress, float shift) {
          board.showSlide(progress, shift);
        }

        @Override
        public boolean isFixed (View child) {
          return child == board;
        }
      });
    }
    slide.run(!writing, () -> {
      this.writing = writing;
      board.startSlide();
      rebuild();
    });
  }

  private Tgx101TabSlide slide;

  private List<Row> rows () {
    List<Row> rows = new ArrayList<>();
    for (ListItem item : adapter.getItems()) if (item.getData() instanceof Row) rows.add((Row) item.getData());
    return rows;
  }

  private void updateBoard () {
    if (board == null || adapter == null) return;
    List<String> words = new ArrayList<>(), others = new ArrayList<>();
    List<Integer> styles = writing ? new ArrayList<>() : null;
    for (Row row : rows()) {
      if (!row.on) continue;
      if (row.key == null) {
        styles.add(row.style);
      } else {
        Tgx101BarApps.App app = apps().get(row.key);
        if (app != null) others.add(app.button.toString());
        else words.add(Lang.getString(Tgx101BarOrder.nameOf(row.key)));
      }
    }
    board.bind(writing, words, others, styles, Settings.instance().tgx101FormatList(), !writing || ownMenuInField());
  }

  private void save () {
    List<String> buttons = new ArrayList<>();
    List<Integer> styles = new ArrayList<>();
    for (Row row : rows()) {
      if (row.key != null) buttons.add(row.on ? row.key : "-" + row.key);
      else styles.add(row.on ? row.style : -row.style);
    }
    if (!buttons.isEmpty()) Tgx101BarOrder.setWithApps(bar(), buttons);
    if (!styles.isEmpty()) {
      int[] result = new int[styles.size()];
      for (int i = 0; i < result.length; i++) result[i] = styles.get(i);
      Settings.instance().setTgx101FormatMenu(result);
    }
  }

  // Dragging

  @Override
  public boolean canDrag (ListItem item) {
    return item.getData() instanceof Row;
  }

  @Override
  public boolean canDrop (ListItem dragged, ListItem target) {
    return dragged.getData() instanceof Row && target.getData() instanceof Row && (((Row) dragged.getData()).key == null) == (((Row) target.getData()).key == null);
  }

  @Override
  public boolean handleAfterSwitch () {
    return true;
  }

  @Override
  public void onOrderChanged (boolean finished) {
    updateBoard();
    if (finished) {
      save();
      org.thunderdog.challegram.Tgx101Diag.mark("order: menu over a selected text saved, " + (writing ? "writing" : "reading"));
    }
  }

  @Override
  public boolean canSlideBackFrom (NavigationController navigationController, float x, float y) {
    View nav = navigationController.getValue();
    if (board != null && nav != null) {
      int[] at = new int[2];
      nav.getLocationOnScreen(at);
      if (board.scrollsBackAt(at[0] + x, at[1] + y)) return false;
    }
    return super.canSlideBackFrom(navigationController, x, y);
  }

  @Override
  public void onClick (View v) {
    int id = v.getId();
    if (id == R.id.btn_tgx101BarItem) {
      if (Tgx101DragOrder.wasOnHandle()) return;
      Row row = (Row) ((ListItem) v.getTag()).getData();
      if (row.on && (!writing || ownMenuInField())) {
        int shown = 0;
        for (Row other : rows()) if (other.on) shown++;
        if (shown == 1) { // an empty menu would be a blank plate over the text
          UI.showToast(R.string.Tgx101BarKeepOne, android.widget.Toast.LENGTH_SHORT);
          return;
        }
      }
      row.on = adapter.toggleView(v);
      save();
      updateBoard();
    } else if (id == R.id.btn_tgx101MenuOrderReset) {
      Settings.instance().setTgx101BarOrder(Tgx101BarOrder.BAR_MESSAGE, null);
      Settings.instance().setTgx101BarOrder(Tgx101BarOrder.BAR_INPUT, null);
      Settings.instance().setTgx101FormatMenu(null);
      Settings.instance().setTgx101FormatList(false);
      Settings.instance().setTgx101BarApps("");
      rebuild();
    }
  }
}

/*
 * This file is a part of PlumaGram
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
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TGx101 (user 2026-10-15 «поиск по настройкам, как в системе любого современного телефона»): one field finds any switch
 * in the settings and MagiX by its words, shows where it lives («MagiX → Messages → …»), opens that screen and lights the
 * item up. The index is built once, from the screens themselves, so new settings are found without a list to keep.
 */
public class Tgx101SettingsSearch extends ViewController<Void> {

  /** a settings screen the index reads */
  private interface Factory {
    ViewController<?> make (Context context, Tdlib tdlib);
  }

  private static final class Screen_ {
    final String path;
    final Factory factory;
    int icon; // (user 2026-11-30) the section's icon in the search history — the one it has where one goes into it

    Screen_ (String path, Factory factory) {
      this.path = path;
      this.factory = factory;
    }

    int section = -1;

    Screen_ section (int section) {
      this.section = section;
      return this;
    }

    @Nullable int[][] rows; // {id, name}: a page that isn't made for the index

    Screen_ rows (int[]... rows) {
      this.rows = rows;
      return this;
    }

    Screen_ icon (int icon) {
      this.icon = icon;
      return this;
    }
  }

  private static final java.util.regex.Pattern WORD_GAP = java.util.regex.Pattern.compile("[^\\p{L}\\p{N}]+");

  private static final class Entry {
    final String title, path, haystack;
    final java.util.Set<String> stems = new java.util.HashSet<>();
    final String plainTitle;
    final java.util.Set<String> titleStems = new java.util.HashSet<>();
    int rank; // for the query searched last
    final int screen, itemId;
    long longId; // tells apart the rows that share one id (btn_toggleNewSetting)

    Entry (String title, String path, int screen, int itemId) {
      this(title, path, screen, itemId, "");
    }

    /** {@code words}: also found by these, not shown */
    Entry (String title, String path, int screen, int itemId, String words) {
      this.title = title;
      this.path = path;
      this.screen = screen;
      this.itemId = itemId;
      this.haystack = plain(title + " " + path + " " + words + " " + oldNames(itemId));
      for (String word : WORD_GAP.split(haystack)) stems.add(stem(word));
      this.plainTitle = plain(title);
      for (String word : WORD_GAP.split(plainTitle)) titleStems.add(stem(word));
    }

    boolean has (String word) {
      return haystack.contains(word) || stems.contains(stem(word));
    }
  }

  /** (user 2026-12-22 «раньше по поиску можно было найти поле ввода»): what a setting was called before it was renamed or joined with others */
  private static final int[][] OLD_NAMES = {
    {R.id.btn_tgx101ViewerBar, R.string.Tgx101ViewerBar},
    {R.id.btn_tgx101TopicTabs, R.string.Tgx101TopicTabs},
    {R.id.btn_tgx101FormatMenu, R.string.Tgx101FormatMenu},
    {R.id.btn_tgx101FormatMenu, R.string.Tgx101InputSection},
    {R.id.btn_tgx101PinnedHeader, R.string.Tgx101PinnedHeader},
    {R.id.btn_tgx101HideChannelReactions, R.string.Tgx101HideChannelReactions},
    {R.id.btn_tgx101HideAllReactions, R.string.Tgx101HideAllReactions},
    {R.id.btn_tgx101ChatsFlat, R.string.Tgx101ChatsFlat},
    {R.id.btn_tgx101NavCapsule, R.string.Tgx101NavCapsule},
    {R.id.btn_tgx101SolidControls, R.string.Tgx101SolidControls},
    {R.id.btn_tgx101HideInputCamera, R.string.Tgx101HideInputCamera},
    {R.id.btn_showCommentsButton, R.string.ShowCommentsButton},
    {R.id.btn_separateChannelPosts, R.string.SeparateChannelPosts},
    {R.id.btn_tgx101HideCompose, R.string.Tgx101HideCompose},
    {R.id.btn_tgx101HideJoin, R.string.Tgx101HideJoin},
    {R.id.btn_tgx101HideDirect, R.string.Tgx101LookDirect},
    {R.id.btn_tgx101HideSponsored, R.string.Tgx101HideSponsored},
    {R.id.btn_tgx101FloatingInput, R.string.Tgx101InputSection},
    {R.id.btn_tgx101HideInputCamera, R.string.Tgx101InputSection},
    {R.id.btn_tgx101VoiceAnim, R.string.Tgx101InputSection},
    {R.id.btn_tgx101SendLook, R.string.Tgx101InputSection},
    {R.id.btn_tgx101TextSize, R.string.Tgx101UiText},
    {R.id.btn_tgx101TextSize, R.string.Tgx101ChatListTextSize},
    {R.id.btn_tgx101TextSize, R.string.Tgx101InputFontScale},
    {R.id.btn_tgx101RoundCamera, R.string.Tgx101RearRounds},
    {R.id.btn_tgx101RoundCamera, R.string.Tgx101RoundRememberCamera},
    {R.id.btn_tgx101RoundCamera, R.string.Tgx101RoundAskCamera},
    {R.id.btn_tgx101ViewerOrientation, R.string.Tgx101PhotoOrientation},
    {R.id.btn_tgx101ViewerOrientation, R.string.Tgx101VideoOrientation},
    {R.id.btn_tgx101RingRamp, R.string.Tgx101RingRampTime},
    {R.id.btn_tgx101NoAnimation, R.string.Tgx101NoAnimation}
  };

  /** never shown: what people call these parts, in the app's own languages */
  private static final int[] EVERYDAY_IDS = {R.id.btn_tgx101SendLook, R.id.btn_tgx101HideCompose, R.id.btn_tgx101HideInputCamera, R.id.btn_tgx101VoiceAnim, R.id.btn_tgx101FloatingInput, R.id.btn_tgx101CallPattern, R.id.btn_tgx101CallTheme, R.id.btn_tgx101CallNameColor};
  private static final String[] EVERYDAY = {"стрелка самолёт самолетик перо иконка отправить літачок стрілка пір'я надіслати arrow paper plane feather send icon flecha avión pluma enviar", "карандаш новое сообщение олівець нове повідомлення pencil lápiz", "скрепка вложения скріпка вкладення paperclip attach clip adjuntar", "микрофон мікрофон microphone micrófono", "строка сообщения рядок повідомлення message field campo de mensaje", "фон звонка пёрышки фон дзвінка call background fondo", "фон звонка фон дзвінка call background fondo", "фон звонка фон дзвінка call background fondo"};

  private static String oldNames (int itemId) {
    StringBuilder b = new StringBuilder();
    for (int k = 0; k < EVERYDAY_IDS.length; k++) if (EVERYDAY_IDS[k] == itemId) b.append(EVERYDAY[k]).append(' ');
    for (int[] old : OLD_NAMES) if (old[0] == itemId) b.append(Lang.getString(old[1])).append(' ');
    return b.toString();
  }

  private static String plain (String s) {
    return s.toLowerCase(Locale.ROOT).replace('ё', 'е');
  }

  private static final String[] ENDINGS = {"ами", "ями", "ого", "его", "ому", "ему", "ов", "ев", "ей", "ах", "ях", "ом", "ем", "ам", "ям", "ый", "ий", "ой", "ая", "яя", "ое", "ее", "ые", "ие", "ых", "их", "ую", "юю",
    "а", "е", "и", "о", "у", "ы", "ю", "я", "й", "ь", "і", "ї", "є", "s"};

  /** the word without its ending: «поле» finds «Вид поля ввода» */
  private static String stem (String word) {
    for (String end : ENDINGS) if (word.length() - end.length() >= 3 && word.endsWith(end)) return word.substring(0, word.length() - end.length());
    return word;
  }

  private static List<Screen_> screens;
  private static List<Entry> index;
  private static String indexLanguage;

  public static void open (ViewController<?> c) {
    c.navigateTo(new Tgx101SettingsSearch(c.context(), c.tdlib()));
  }

  public Tgx101SettingsSearch (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101SettingsSearch;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Tgx101SettingsSearch);
  }

  @Override
  protected int getBackButton () {
    return org.thunderdog.challegram.navigation.BackHeaderButton.TYPE_BACK;
  }

  private static List<Screen_> screens (Context context) {
    if (screens != null) return screens;
    List<Screen_> list = new ArrayList<>();
    String settings = Lang.getString(R.string.Settings);
    String magix = Lang.getString(R.string.Tgx101Settings);
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.Notifications), SettingsNotificationController::new).icon(R.drawable.baseline_notifications_24));
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.PrivacySettings), SettingsPrivacyController::new).icon(R.drawable.baseline_lock_24));
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.DataSettings), SettingsDataController::new).icon(R.drawable.baseline_data_usage_24));
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.ThemeSettings), SettingsThemeController::new).icon(R.drawable.baseline_palette_24));
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.TweakSettings), (ctx, tdlib) -> {
      SettingsThemeController c = new SettingsThemeController(ctx, tdlib);
      c.setArguments(new SettingsThemeController.Args(SettingsThemeController.MODE_INTERFACE_OPTIONS));
      return c;
    }).icon(R.drawable.baseline_extension_24));
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.ChatFolders), SettingsFoldersController::new).icon(R.drawable.baseline_folder_24));
    // (user 2026-12-05 «по поиску цвет и узор не показывает ничего»): the account's screen — name, bio, «Colour and pattern»
    list.add(new Screen_(settings + " → " + Lang.getString(R.string.Tgx101Account), Tgx101AccountController::new).icon(R.drawable.baseline_person_24));
    // MagiX's own first screen: its sections and «Settings backup» (user 2026-10-16 «в поиске это не ищется»)
    list.add(new Screen_(Lang.getString(R.string.Settings) + " → " + magix, (ctx, tdlib) -> {
      SettingsDataController c = new SettingsDataController(ctx, tdlib);
      c.setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101));
      return c;
    }).icon(R.drawable.tgx101_magix_24));
    list.add(new Screen_(magix + " → " + Lang.getString(R.string.Tgx101Backup), Tgx101BackupController::new).icon(R.drawable.baseline_import_export_24));
    final int[] sections = {Tgx101MagixMap.LIST, Tgx101MagixMap.CHAT, Tgx101MagixMap.FIELD, Tgx101MagixMap.CHANNELS, Tgx101MagixMap.MEDIA, Tgx101MagixMap.MOTION, Tgx101MagixMap.CALLS, Tgx101MagixMap.TEXT,
      Tgx101MagixMap.GESTURES, Tgx101MagixMap.FEATURES, Tgx101MagixMap.TRY, Tgx101MagixMap.LANGUAGE, Tgx101MagixMap.NOTIFICATIONS, Tgx101MagixMap.REPLIES, Tgx101MagixMap.EARLIER};
    for (final int section : sections) {
      final String from = section == Tgx101MagixMap.REPLIES ? magix + " → " + Lang.getString(Tgx101MagixMap.title(Tgx101MagixMap.CALLS)) : magix;
      list.add(new Screen_(from + " → " + Lang.getString(Tgx101MagixMap.title(section)), (ctx, tdlib) -> {
        SettingsDataController c = new SettingsDataController(ctx, tdlib);
        c.setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101).setTgx101Section(section)
          .setTgx101Reveal(section == Tgx101MagixMap.EARLIER ? Tgx101MagixMap.REVEAL_ALL : 0)); // the settings taken off the menus are still found
        return c;
      }).icon(Tgx101MagixMap.icon(section)).section(section));
    }
    list.add(new Screen_(magix + " → " + Lang.getString(R.string.Tgx101Gestures), Tgx101GesturesController::new).icon(R.drawable.baseline_gesture_24));
    list.add(new Screen_(Lang.getString(R.string.Tgx101SavedOpenHome) + " → " + Lang.getString(R.string.Settings), Tgx101SavedSettingsController::new).icon(R.drawable.baseline_bookmark_24));
    list.add(new Screen_(settings, Tgx101SupportController::new).icon(R.drawable.baseline_favorite_24)); // opened as a whole
    // (2026-12-31): «vpn», «proxy» found nothing of this page. Made for the index, it would ping every proxy — so its rows are told here
    Screen_ proxy = new Screen_(settings + " → " + Lang.getString(R.string.DataSettings) + " → " + Lang.getString(R.string.Proxy), SettingsProxyController::new).icon(R.drawable.baseline_security_24);
    final int[] auto = {R.id.btn_proxyAutoSwitch, R.string.ProxyAutoSwitch}, direct = {R.id.btn_proxyReturnDirect, R.string.ProxyReturnDirect},
      vpn = {R.id.btn_tgx101VpnPause, R.string.Tgx101VpnPause}, sponsor = {R.id.btn_hideProxySponsor, R.string.ProxyHideSponsor}, ping = {R.id.btn_tgx101ProxyPingMain, R.string.Tgx101ProxyPingMain};
    list.add(org.thunderdog.challegram.proxy.Tgx101VpnPause.isSupported() ? proxy.rows(auto, direct, vpn, sponsor, ping) : proxy.rows(auto, direct, sponsor, ping));
    screens = list;
    return list;
  }

  /** the choices of a setting and its fuller name: found by them too */
  private static String lookWords (int itemId) {
    final Tgx101Look.Item item = Tgx101Look.item(itemId);
    if (item == null) return "";
    StringBuilder words = new StringBuilder(Lang.getString(item.title));
    for (int name : item.names) words.append(' ').append(Lang.getString(name));
    return words.toString();
  }

  /** reads each screen's own list once (and again after a language change) */
  // (a person's journal 2026-12-27, Android 4.2): 20 screens made in one go stood for 1.3 s. A few at a time now, and the
  // search looks through what is there already
  private static final long BUILD_SLICE = 12;
  private @Nullable List<Entry> building;
  private int buildAt;
  private String buildLanguage;

  private static String indexKey () {
    org.thunderdog.challegram.unsorted.Settings s = org.thunderdog.challegram.unsorted.Settings.instance();
    return Lang.packId() + "+" + Tgx101MagixMap.changedCount() + "+" + s.tgx101MessageMenuBlocks() + s.tgx101NavCapsule() +
      s.tgx101TranslateEngine() + "+" + s.tgx101SpeechEngine(); // the settings some rows depend on (Tgx101MagixMap.isShown)
  }

  private final Runnable buildStep = this::buildIndex;

  private void buildIndex () {
    if (isDestroyed()) return;
    String language = building != null ? buildLanguage : indexKey();
    if (index != null && language.equals(indexLanguage)) return;
    if (building == null) {
      screens = null;
      building = new ArrayList<>();
      buildAt = 0;
      buildLanguage = language;
    }
    List<Screen_> all = screens(context);
    long until = android.os.SystemClock.uptimeMillis() + BUILD_SLICE;
    do {
      if (buildAt < all.size()) indexScreen(building, all.get(buildAt), buildAt);
      buildAt++;
    } while (buildAt < all.size() && android.os.SystemClock.uptimeMillis() < until);
    if (buildAt < all.size()) {
      UI.post(buildStep, 8); // a frame in between
      return;
    }
    // a dropped setting that has another place too is found there
    java.util.Set<Integer> placed = new java.util.HashSet<>();
    for (Entry e : building) if (all.get(e.screen).section != Tgx101MagixMap.EARLIER) placed.add(e.itemId);
    for (int k = building.size() - 1; k >= 0; k--) {
      Entry e = building.get(k);
      if (all.get(e.screen).section == Tgx101MagixMap.EARLIER && placed.contains(e.itemId)) building.remove(k);
    }
    index = building;
    indexLanguage = language;
    building = null;
    org.thunderdog.challegram.Tgx101Diag.mark("settings search: " + index.size() + " items from " + all.size() + " screens");
    if (field != null && field.length() > 0) pendingSearch.run(); // typed meanwhile
  }

  private void indexScreen (List<Entry> out, Screen_ screen, int s) {
    if (screen.rows != null) {
      for (int[] row : screen.rows) out.add(new Entry(Lang.getString(row[1]), screen.path, s, row[0]));
      return;
    }
    ViewController<?> c = null;
    try {
      c = screen.factory.make(context, tdlib);
      if (c instanceof Tgx101SupportController) {
        out.add(new Entry(Lang.getString(R.string.Tgx101Support), screen.path, s, R.id.btn_tgx101Support, "Boosty " + Lang.getString(R.string.Tgx101SupportShow)));
        return;
      }
      c.getValue(); // builds the screen's list
      if (!(c instanceof RecyclerViewController)) return;
      RecyclerView rv = ((RecyclerViewController<?>) c).getRecyclerView();
      if (rv == null || !(rv.getAdapter() instanceof SettingsAdapter)) return;
      String section = null;
      for (ListItem item : ((SettingsAdapter) rv.getAdapter()).getItems()) {
        CharSequence text = item.getString();
        if (text == null || text.length() == 0) continue;
        String t = text.toString().replace('\n', ' ').trim();
        if (item.getViewType() == ListItem.TYPE_HEADER) {
          section = t;
          continue;
        }
        if (item.getId() == 0 || item.getViewType() == ListItem.TYPE_DESCRIPTION) continue;
        if (t.length() > 80) t = t.substring(0, 80) + "…";
        Entry entry = new Entry(t, section != null ? screen.path + " → " + section : screen.path, s, item.getId(), lookWords(item.getId()));
        entry.longId = item.getLongId();
        out.add(entry);
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("settings search: skipped " + screen.path + " — " + t.getClass().getSimpleName());
    } finally {
      if (c != null) {
        try {
          c.destroy();
        } catch (Throwable ignored) { }
      }
    }
  }

  private EditText field;
  private LinearLayout results;
  private TextView empty;

  /** TGx101: goes down under the player's bar (user 2026-12-25: a playing track covered the search field of the settings) */
  @Override
  protected boolean tgx101PadUnderPlayer () {
    return true;
  }

  @Override
  protected View onCreateView (Context context) {
    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setBackgroundColor(Theme.backgroundColor());
    field = new org.thunderdog.challegram.widget.Tgx101Field(context);
    field.setHint(Lang.getString(R.string.Tgx101SettingsSearchHint));
    field.setSingleLine(true);
    field.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    Tgx101SavedHomeController.styleField(field, false);
    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(46f));
    fp.setMargins(Screen.dp(12f), Screen.dp(10f), Screen.dp(12f), Screen.dp(6f));
    column.addView(field, fp);
    ScrollView scroll = new ScrollView(context);
    results = new LinearLayout(context);
    results.setOrientation(LinearLayout.VERTICAL);
    results.setPadding(0, 0, 0, Screen.dp(24f));
    scroll.addView(results);
    column.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    empty = Tgx101SavedHomeController.text(context, 14f, Theme.textDecentColor(), false);
    empty.setGravity(Gravity.CENTER);
    empty.setPadding(Screen.dp(32f), Screen.dp(32f), Screen.dp(32f), 0);
    empty.setText(Lang.getString(R.string.Tgx101SettingsSearchEmpty));
    showRecent();
    field.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
      @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }

      @Override
      public void afterTextChanged (Editable s) {
        // (user 2026-10-31 «лаги в поиске»): typed fast, only the last letter's search runs
        field.removeCallbacks(pendingSearch);
        field.postDelayed(pendingSearch, 90);
      }
    });
    field.requestFocus();
    // (user 2026-12-08 «когда нажимаешь поиск в настройках должна выезжать клавиатура сразу»): 250 ms after creation the
    // screen was still sliding in — not «focused» yet, so the keyboard was skipped. The screen's own focus view shows it the
    // moment the screen is in (and not after a quick «back»)
    setLockFocusView(field);
    // the index reads 23 screens on the UI thread (~140 ms) — after the keyboard has come up, not under it (a 73 ms frame)
    UI.post(this::buildIndex, 650);
    return column;
  }

  /** the page is painted when it is made: a theme changed over it is put on here */
  @Override
  public void onThemeColorsChanged (boolean areTemp, org.thunderdog.challegram.theme.ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (field == null) return;
    ((View) field.getParent()).setBackgroundColor(Theme.backgroundColor());
    field.setBackground(Tgx101SavedHomeController.bubble(false));
    field.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);
    field.setTextColor(Theme.textAccentColor());
    field.setHintTextColor(Theme.textDecentColor());
    if (areTemp) return;
    empty.setTextColor(Theme.textDecentColor());
    rowPool.clear();
    pendingSearch.run();
  }

  private final Runnable pendingSearch = () -> {
    if (field != null) search(field.getText().toString());
  };

  /** rows made once and filled again on every letter — making up to 60 rows per letter gave 40–56 ms frames */
  private final List<View> rowPool = new ArrayList<>();

  private void search (String query) {
    if (isDestroyed()) return;
    if (building == null) buildIndex();
    List<Entry> index = building != null ? building : Tgx101SettingsSearch.index; // what is ready of it, for now
    results.removeAllViews();
    String q = plain(query.trim());
    if (q.isEmpty()) {
      showRecent();
      return;
    }
    String[] words = q.split("\\s+");
    List<Entry> found = new ArrayList<>();
    for (Entry e : index) {
      boolean all = true;
      for (String w : words) if (!e.has(w)) all = false;
      if (!all) continue;
      e.rank = rank(e, q, words);
      found.add(e);
    }
    // the item's own name first, then where it lives
    // (a person's journal 2026-12-27, Android 4.2): the names were cut into words anew for every comparison of the sort — the
    // screen stood for 3.4 s after each letter. Ranked once each, on words cut when the index is made
    java.util.Collections.sort(found, (a, b) -> a.rank < b.rank ? -1 : a.rank == b.rank ? 0 : 1);
    if (found.isEmpty()) {
      if (building != null) return; // not «nothing» yet
      TextView none = Tgx101SavedHomeController.text(context, 14f, Theme.textDecentColor(), false);
      none.setGravity(Gravity.CENTER);
      none.setPadding(Screen.dp(32f), Screen.dp(32f), Screen.dp(32f), 0);
      none.setText(Lang.getString(R.string.Tgx101SettingsSearchNothing));
      results.addView(none);
      return;
    }
    int n = 0;
    for (Entry e : found) {
      if (n >= 60) break;
      View r;
      if (n < rowPool.size()) {
        r = rowPool.get(n);
      } else {
        r = row();
        rowPool.add(r);
      }
      bindRow(r, e, q);
      results.addView(r);
      n++;
    }
  }

  private static int rank (Entry e, String q, String[] words) {
    String t = e.plainTitle;
    if (t.startsWith(q)) return 0;
    if (t.contains(q)) return 1;
    boolean all = true;
    for (String w : words) if (!t.contains(w) && !e.titleStems.contains(stem(w))) all = false;
    if (all) return 2; // the same words in other forms
    return e.haystack.contains(q) ? 3 : 4;
  }

  private View row () {
    LinearLayout r = new LinearLayout(context);
    r.setOrientation(LinearLayout.VERTICAL);
    r.setPadding(Screen.dp(18f), Screen.dp(10f), Screen.dp(18f), Screen.dp(10f));
    Views.setClickable(r);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(r);
    r.setOnClickListener(v -> {
      if (v.getTag() instanceof Entry) openEntry((Entry) v.getTag());
    });
    TextView t = Tgx101SavedHomeController.text(context, 16f, Theme.textAccentColor(), false);
    r.addView(t);
    TextView p = Tgx101SavedHomeController.text(context, 12f, Theme.textDecentColor(), false);
    p.setSingleLine(true);
    p.setEllipsize(TextUtils.TruncateAt.START);
    r.addView(p);
    return r;
  }

  private void bindRow (View row, Entry e, String q) {
    LinearLayout r = (LinearLayout) row;
    r.setTag(e);
    ((TextView) r.getChildAt(0)).setText(Tgx101SavedListController.highlighted(e.title, q));
    ((TextView) r.getChildAt(1)).setText(e.path);
  }

  /** the screen opens, scrolls to the item and lights it up twice */
  // TGx101 (user 2026-11-30, the reference's «History of search»): with the field empty, one card of the settings last
  // opened through the search — the section's icon, the name, where it lives — a tap opens it right away. «⋮» by the
  // title clears it or stops / starts keeping it (the old list of typed words, 2026-11-15 «простыня», is gone)
  private static final String KEY_HISTORY = "tgx101_settings_history", KEY_HISTORY_ON = "tgx101_settings_history_on", KEY_RECENT = "tgx101_settings_search_recent";
  private static final int HISTORY_MAX = 6;

  private static boolean historyOn () {
    return org.thunderdog.challegram.unsorted.Settings.instance().pmc().getBoolean(KEY_HISTORY_ON, true);
  }

  /** [title, where, screen path, item id] */
  private static List<String[]> history () {
    List<String[]> out = new ArrayList<>();
    if (org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString(KEY_RECENT, null) != null) {
      org.thunderdog.challegram.unsorted.Settings.instance().pmc().remove(KEY_RECENT); // the old typed words
    }
    String raw = org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString(KEY_HISTORY, null);
    if (raw == null || raw.isEmpty()) return out;
    for (String line : raw.split("\n")) {
      String[] parts = line.split("\t", -1);
      if (parts.length >= 4 && !parts[0].isEmpty()) out.add(parts);
    }
    return out;
  }

  private static String clean (String s) {
    return s.replace('\t', ' ').replace('\n', ' ');
  }

  private static long longIdOf (String[] item) {
    try {
      return item.length > 4 ? Long.parseLong(item[4]) : 0; // lines of earlier versions have none
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private void remember (Entry e) {
    if (!historyOn()) return;
    Screen_ screen = screens(context).get(e.screen);
    String line = clean(e.title) + "\t" + clean(e.path) + "\t" + clean(screen.path) + "\t" + e.itemId + "\t" + e.longId;
    StringBuilder b = new StringBuilder(line);
    int n = 1;
    for (String[] old : history()) {
      if (n >= HISTORY_MAX) break;
      if (old[2].equals(screen.path) && old[3].equals(String.valueOf(e.itemId)) && longIdOf(old) == e.longId) continue;
      b.append('\n').append(old[0]).append('\t').append(old[1]).append('\t').append(old[2]).append('\t').append(old[3]).append('\t').append(longIdOf(old));
      n++;
    }
    org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString(KEY_HISTORY, b.toString());
  }

  private int screenByPath (String path) {
    List<Screen_> all = screens(context);
    for (int i = 0; i < all.size(); i++) if (all.get(i).path.equals(path)) return i;
    return -1;
  }

  /** «Settings → MagiX → Messages and menu → Message menu» → «Messages and menu · Message menu» */
  private static String where (String path) {
    String[] parts = path.split(" → ");
    if (parts.length <= 1) return path;
    StringBuilder b = new StringBuilder();
    for (int i = Math.max(1, parts.length - 2); i < parts.length; i++) {
      if (b.length() > 0) b.append(" · ");
      b.append(parts[i]);
    }
    return b.toString();
  }

  private void showRecent () {
    results.removeAllViews();
    List<String[]> list = historyOn() ? history() : new ArrayList<>();
    // the title row: «History of search» and its «⋮»
    LinearLayout head = new LinearLayout(context);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.setPadding(Screen.dp(20f), Screen.dp(8f), Screen.dp(6f), 0);
    TextView title = Tgx101SavedHomeController.text(context, 14f, Theme.getColor(org.thunderdog.challegram.theme.ColorId.textLight), true);
    title.setText(Lang.getString(R.string.Tgx101SearchHistory));
    head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    android.widget.ImageView more = new android.widget.ImageView(context);
    more.setImageResource(R.drawable.baseline_more_vert_24);
    more.setColorFilter(Theme.iconColor());
    more.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    Views.setClickable(more);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(more);
    more.setContentDescription(Lang.getString(R.string.Tgx101SearchHistory));
    more.setOnClickListener(v -> showHistoryMenu(!list.isEmpty()));
    head.addView(more, new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(40f)));
    results.addView(head);
    if (!historyOn() || list.isEmpty()) {
      TextView note = Tgx101SavedHomeController.text(context, 14f, Theme.textDecentColor(), false);
      note.setText(Lang.getString(historyOn() ? R.string.Tgx101SettingsSearchEmpty : R.string.Tgx101SearchHistoryIsOff));
      note.setPadding(Screen.dp(20f), Screen.dp(8f), Screen.dp(20f), 0);
      results.addView(note);
      return;
    }
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(Theme.fillingColor());
    bg.setCornerRadius(Screen.dp(16f));
    card.setBackground(bg);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) card.setClipToOutline(true); // the ripples keep to the corners
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    cp.setMargins(Screen.dp(12f), Screen.dp(4f), Screen.dp(12f), 0);
    for (String[] item : list) {
      final int screen = screenByPath(item[2]);
      final int itemId = parseInt(item[3]);
      if (screen < 0) continue;
      LinearLayout r = new LinearLayout(context);
      r.setOrientation(LinearLayout.HORIZONTAL);
      r.setGravity(Gravity.CENTER_VERTICAL);
      r.setPadding(Screen.dp(16f), Screen.dp(9f), Screen.dp(16f), Screen.dp(9f));
      Views.setClickable(r);
      org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(r);
      android.widget.ImageView icon = new android.widget.ImageView(context);
      int res = screens(context).get(screen).icon;
      if (res != 0) icon.setImageResource(res);
      icon.setColorFilter(Theme.iconColor());
      LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f));
      ip.rightMargin = Screen.dp(20f);
      r.addView(icon, ip);
      LinearLayout texts = new LinearLayout(context);
      texts.setOrientation(LinearLayout.VERTICAL);
      TextView t = Tgx101SavedHomeController.text(context, 16f, Theme.textAccentColor(), false);
      t.setText(item[0]);
      t.setSingleLine(true);
      t.setEllipsize(TextUtils.TruncateAt.END);
      texts.addView(t);
      TextView p = Tgx101SavedHomeController.text(context, 13f, Theme.textDecentColor(), false);
      p.setText(where(item[1]));
      p.setSingleLine(true);
      p.setEllipsize(TextUtils.TruncateAt.END);
      texts.addView(p);
      r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      final String title2 = item[0], path2 = item[1];
      final long longId = longIdOf(item);
      r.setOnClickListener(v -> {
        Entry entry = new Entry(title2, path2, screen, itemId);
        entry.longId = longId;
        openEntry(entry);
      });
      card.addView(r);
    }
    if (card.getChildCount() > 0) results.addView(card, cp);
  }

  private static int parseInt (String s) {
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private void showHistoryMenu (boolean hasItems) {
    boolean on = historyOn();
    List<Integer> ids = new ArrayList<>();
    List<String> titles = new ArrayList<>();
    if (on && hasItems) { ids.add(R.id.btn_tgx101SearchHistoryClear); titles.add(Lang.getString(R.string.Tgx101SearchHistoryClear)); }
    ids.add(R.id.btn_tgx101SearchHistoryToggle);
    titles.add(Lang.getString(on ? R.string.Tgx101SearchHistoryOff : R.string.Tgx101SearchHistoryOn));
    int[] idArray = new int[ids.size()];
    for (int i = 0; i < idArray.length; i++) idArray[i] = ids.get(i);
    showOptions(null, idArray, titles.toArray(new String[0]), (v, id) -> {
      if (id == R.id.btn_tgx101SearchHistoryClear) {
        org.thunderdog.challegram.unsorted.Settings.instance().pmc().remove(KEY_HISTORY);
        org.thunderdog.challegram.Tgx101Diag.mark("settings search: history cleared");
      } else if (id == R.id.btn_tgx101SearchHistoryToggle) {
        org.thunderdog.challegram.unsorted.Settings.instance().pmc().putBoolean(KEY_HISTORY_ON, !on);
        if (on) org.thunderdog.challegram.unsorted.Settings.instance().pmc().remove(KEY_HISTORY); // not kept means not kept
        org.thunderdog.challegram.Tgx101Diag.mark("settings search: history " + (on ? "off" : "on"));
      }
      if (field != null && field.getText().toString().trim().isEmpty()) showRecent();
      return true;
    });
  }

  // (user's video 2026-11-06 15:42, vivo): «back» from the search left its keyboard up over the settings for 8 s, until the
  // chat list put it away; the search takes its keyboard with it whenever it stops being the screen on top
  @Override
  public void onBlur () {
    super.onBlur();
    if (field != null) {
      field.clearFocus();
      org.thunderdog.challegram.tool.Keyboard.hide(field);
    }
  }

  private void openEntry (Entry e) {
    remember(e);
    org.thunderdog.challegram.tool.Keyboard.hide(field);
    Screen_ screen = screens(context).get(e.screen);
    if (screen.section == Tgx101MagixMap.EARLIER) { // kept in the history from when the setting was still there
      for (Screen_ other : screens(context)) {
        if (other.section == Tgx101MagixMap.EARLIER) continue;
        for (int id : Tgx101MagixMap.rows(other.section)) if (id == e.itemId) screen = other;
      }
    }
    ViewController<?> c = screen.factory.make(context, tdlib);
    if (screen.section == Tgx101MagixMap.EARLIER) { // only the one that was looked for, beside the changed ones
      ((SettingsDataController) c).setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101).setTgx101Section(screen.section).setTgx101Reveal(e.itemId));
    }
    navigateTo(c);
    UI.post(() -> highlight(c, e.itemId, e.longId, 0), 420);
  }

  static void highlight (ViewController<?> c, int itemId, long longId, int attempt) {
    if (c.isDestroyed() || !(c instanceof RecyclerViewController)) return;
    RecyclerView rv = ((RecyclerViewController<?>) c).getRecyclerView();
    if (rv == null || !(rv.getAdapter() instanceof SettingsAdapter)) return;
    SettingsAdapter adapter = (SettingsAdapter) rv.getAdapter();
    int position = longId != 0 ? adapter.indexOfView(item -> item.getId() == itemId && item.getLongId() == longId) : -1;
    if (position < 0) position = adapter.indexOfViewById(itemId);
    if (position < 0) {
      if (attempt < 5) UI.post(() -> highlight(c, itemId, longId, attempt + 1), 200); // lists that fill in a moment
      return;
    }
    if (rv.getLayoutManager() instanceof LinearLayoutManager) {
      ((LinearLayoutManager) rv.getLayoutManager()).scrollToPositionWithOffset(position, rv.getHeight() / 3);
    }
    final int row = position;
    rv.postDelayed(() -> {
      RecyclerView.ViewHolder h = rv.findViewHolderForAdapterPosition(row);
      if (h == null) return;
      View v = h.itemView;
      v.setPressed(true);
      v.postDelayed(() -> v.setPressed(false), 450);
      v.postDelayed(() -> v.setPressed(true), 650);
      v.postDelayed(() -> v.setPressed(false), 1100);
    }, 160);
  }
}

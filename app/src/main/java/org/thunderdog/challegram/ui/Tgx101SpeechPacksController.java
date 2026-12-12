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
import android.view.View;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101SpeechModels;
import org.thunderdog.challegram.dictation.Tgx101Asr;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.Nullable;

/**
 * TGx101 (user 2026-12-11 «Разве вот так должно выглядеть? Голосовые в текст. Я думаю, должно быть списком»): the
 * speech packs from Telegram's server as a list — those on the phone first (delete), then the rest (download), each
 * with its languages and size; on top, the text shown while a voice message is recorded.
 */
public class Tgx101SpeechPacksController extends RecyclerViewController<Void> implements View.OnClickListener, Tgx101SpeechModels.Listener {
  public Tgx101SpeechPacksController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101SpeechPacks;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Tgx101SpeechPacks);
  }

  private SettingsAdapter adapter;
  private TdApi.SpeechRecognitionModels list;
  private boolean loading, failed;

  private static String packName (TdApi.SpeechRecognitionModel m) {
    return android.text.TextUtils.join("-", m.languageCodes);
  }

  private static String megabytes (long bytes) {
    return Math.max(1, Math.round(bytes / 1048576f)) + " " + Lang.getString(R.string.Tgx101Megabytes);
  }

  private static long size (TdApi.SpeechRecognitionModel m) {
    TdApi.File f = m.document.document;
    return f.size != 0 ? f.size : f.expectedSize;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (android.view.ViewGroup parent, int customViewType) {
        return new SettingHolder(customViewType == 1 ? languageRow(parent.getContext()) : introView(parent.getContext()));
      }

      @Override
      protected void modifyCustom (SettingHolder holder, int position, ListItem item, int customViewType, android.view.View view, boolean isUpdate) {
        if (customViewType == 1) bindLanguageRow(view, item);
      }

      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        int id = item.getId();
        if (id == R.id.btn_tgx101LiveDictation) {
          view.setAllowMultiLineName(true); // (user 2026-12-12 «должно помещаться полностью… на две строки»)
          view.getToggler().setRadioEnabled(Tgx101SpeechModels.liveDictation(), isUpdate);
        } else if (id == R.id.btn_tgx101SpeechPack) {
          String code = (String) item.getData();
          String name = packOf.get(code);
          int percent = name != null ? Tgx101SpeechModels.packProgress(name) : -1;
          if (percent >= 0) {
            view.setData(Lang.getString(R.string.Tgx101SpeechModelDownloading, percent));
          } else if (name != null && Tgx101Asr.downloadedPacks().contains(name)) {
            view.setData(Lang.getString(code.equals(chosenLanguage()) ? R.string.Tgx101SpeechPackChosen : R.string.Tgx101SpeechPackDownloaded));
          } else {
            Long sz = name != null ? packSize.get(name) : null;
            view.setData(sz != null ? megabytes(sz) : "");
          }
        } else if (id == R.id.btn_tgx101SpeechAuto) {
          view.setData(org.thunderdog.challegram.dictation.Tgx101LiveDictation.AUTO.equals(chosenLanguage()) ? Lang.getString(R.string.Tgx101SpeechPackChosen) : "");
        } else if (id == R.id.btn_tgx101SpeechAbout) {
          view.setData(item.getStringValue());
        } else if (id == R.id.btn_tgx101SpeechPacksRetry) {
          view.setData(Lang.getString(failed ? R.string.Tgx101SpeechPacksFailed : R.string.Tgx101SpeechPacksLoading));
        }
      }
    };
    recyclerView.setAdapter(adapter);
    buildList();
    Tgx101SpeechModels.addListener(this);
    load();
  }

  // (user 2026-12-12, the reference's list: «галочка и кнопочки») — a language row: its name, under it «Chosen» /
  // «Downloaded» / the size, on the right a check for the chosen one, «Choose» for one on the phone, «Download» for the rest
  private static final int ROW = ListItem.TYPE_CUSTOM - 1;

  private android.view.View languageRow (Context context) {
    android.widget.LinearLayout row = new android.widget.LinearLayout(context);
    row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    row.setGravity(android.view.Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(org.thunderdog.challegram.tool.Screen.dp(64f));
    row.setPadding(org.thunderdog.challegram.tool.Screen.dp(18f), org.thunderdog.challegram.tool.Screen.dp(8f), org.thunderdog.challegram.tool.Screen.dp(16f), org.thunderdog.challegram.tool.Screen.dp(8f));
    row.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
    org.thunderdog.challegram.tool.Views.setClickable(row);
    org.thunderdog.challegram.support.RippleSupport.setSimpleWhiteBackground(row, this);
    row.setOnClickListener(this);
    android.widget.LinearLayout texts = new android.widget.LinearLayout(context);
    texts.setOrientation(android.widget.LinearLayout.VERTICAL);
    android.widget.TextView title = new android.widget.TextView(context);
    title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
    title.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    title.setTextColor(org.thunderdog.challegram.theme.Theme.textAccentColor());
    title.setSingleLine(true);
    title.setEllipsize(android.text.TextUtils.TruncateAt.END);
    texts.addView(title);
    android.widget.TextView sub = new android.widget.TextView(context);
    sub.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f);
    sub.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    sub.setTextColor(org.thunderdog.challegram.theme.Theme.textDecentColor());
    sub.setPadding(0, org.thunderdog.challegram.tool.Screen.dp(2f), 0, 0);
    texts.addView(sub);
    row.addView(texts, new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    android.widget.ImageView check = new android.widget.ImageView(context);
    check.setImageResource(R.drawable.baseline_check_24);
    check.setColorFilter(org.thunderdog.challegram.theme.Theme.textLinkColor());
    android.widget.LinearLayout.LayoutParams cp = new android.widget.LinearLayout.LayoutParams(org.thunderdog.challegram.tool.Screen.dp(24f), org.thunderdog.challegram.tool.Screen.dp(24f));
    cp.rightMargin = org.thunderdog.challegram.tool.Screen.dp(8f);
    row.addView(check, cp);
    android.widget.TextView pill = new android.widget.TextView(context);
    pill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
    pill.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    pill.setTextColor(0xffffffff);
    pill.setGravity(android.view.Gravity.CENTER);
    pill.setPadding(org.thunderdog.challegram.tool.Screen.dp(16f), 0, org.thunderdog.challegram.tool.Screen.dp(16f), 0);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setCornerRadius(org.thunderdog.challegram.tool.Screen.dp(18f));
    bg.setColor(org.thunderdog.challegram.theme.Theme.textLinkColor());
    pill.setBackground(bg);
    pill.setMinWidth(org.thunderdog.challegram.tool.Screen.dp(88f));
    row.addView(pill, new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, org.thunderdog.challegram.tool.Screen.dp(36f)));
    return row;
  }

  private void bindLanguageRow (android.view.View view, ListItem item) {
    android.widget.LinearLayout row = (android.widget.LinearLayout) view;
    android.widget.LinearLayout texts = (android.widget.LinearLayout) row.getChildAt(0);
    android.widget.TextView title = (android.widget.TextView) texts.getChildAt(0);
    android.widget.TextView sub = (android.widget.TextView) texts.getChildAt(1);
    android.view.View check = row.getChildAt(1);
    android.widget.TextView pill = (android.widget.TextView) row.getChildAt(2);
    row.setId(item.getId());
    row.setTag(item);
    String code = (String) item.getData();
    boolean auto = org.thunderdog.challegram.dictation.Tgx101LiveDictation.AUTO.equals(code);
    boolean chosen = code.equals(chosenLanguage());
    String name = auto ? null : packOf.get(code);
    boolean onPhone = auto || (name != null && Tgx101Asr.downloadedPacks().contains(name));
    int percent = name != null ? Tgx101SpeechModels.packProgress(name) : -1;
    title.setText(auto ? Lang.getString(R.string.Tgx101SpeechAuto) : fullName(code));
    String subText;
    if (percent >= 0) subText = Lang.getString(R.string.Tgx101SpeechModelDownloading, percent);
    else if (auto) subText = null;
    else if (onPhone) subText = Lang.getString(chosen ? R.string.Tgx101SpeechPackChosen : R.string.Tgx101SpeechPackDownloaded);
    else {
      Long sz = name != null ? packSize.get(name) : null;
      subText = sz != null ? megabytes(sz) : null;
    }
    sub.setText(subText);
    sub.setVisibility(subText != null ? android.view.View.VISIBLE : android.view.View.GONE);
    check.setVisibility(chosen ? android.view.View.VISIBLE : android.view.View.GONE);
    if (chosen || percent >= 0) {
      pill.setVisibility(android.view.View.GONE);
    } else {
      pill.setVisibility(android.view.View.VISIBLE);
      pill.setText(Lang.getString(onPhone ? R.string.Tgx101SpeechPackChoose : R.string.Tgx101SpeechModelDownload));
      pill.setOnClickListener(v -> {
        if (onPhone) {
          choose(code);
          buildList();
        } else if (name != null && Tgx101SpeechModels.packProgress(name) < 0) {
          TdApi.SpeechRecognitionModel m = find(name);
          if (m != null) Tgx101SpeechModels.downloadPack(tdlib, list, m);
        }
      });
    }
  }

  /** the two lines on top: a title and its text below it, the text on as many lines as it needs */
  private android.view.View introView (Context context) {
    android.widget.LinearLayout box = new android.widget.LinearLayout(context);
    box.setOrientation(android.widget.LinearLayout.VERTICAL);
    box.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
    box.setPadding(0, org.thunderdog.challegram.tool.Screen.dp(6f), 0, org.thunderdog.challegram.tool.Screen.dp(6f));
    org.thunderdog.challegram.support.ViewSupport.setThemedBackground(box, org.thunderdog.challegram.theme.ColorId.filling, this);
    int[][] rows = {
      {R.drawable.baseline_mic_24, R.string.Tgx101SpeechIntroDictation, R.string.Tgx101SpeechIntroDictationText},
      {R.drawable.baseline_lock_24, R.string.Tgx101SpeechIntroPrivate, R.string.Tgx101SpeechIntroPrivateText},
    };
    for (int[] r : rows) {
      android.widget.LinearLayout row = new android.widget.LinearLayout(context);
      row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
      row.setPadding(org.thunderdog.challegram.tool.Screen.dp(18f), org.thunderdog.challegram.tool.Screen.dp(10f), org.thunderdog.challegram.tool.Screen.dp(17f), org.thunderdog.challegram.tool.Screen.dp(10f));
      android.widget.ImageView icon = new android.widget.ImageView(context);
      icon.setImageResource(r[0]);
      icon.setColorFilter(org.thunderdog.challegram.theme.Theme.iconColor());
      android.widget.LinearLayout.LayoutParams ip = new android.widget.LinearLayout.LayoutParams(org.thunderdog.challegram.tool.Screen.dp(24f), org.thunderdog.challegram.tool.Screen.dp(24f));
      ip.topMargin = org.thunderdog.challegram.tool.Screen.dp(2f);
      ip.rightMargin = org.thunderdog.challegram.tool.Screen.dp(32f);
      row.addView(icon, ip);
      android.widget.LinearLayout texts = new android.widget.LinearLayout(context);
      texts.setOrientation(android.widget.LinearLayout.VERTICAL);
      android.widget.TextView title = new android.widget.TextView(context);
      title.setText(Lang.getString(r[1]));
      title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
      title.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      title.setTextColor(org.thunderdog.challegram.theme.Theme.textAccentColor());
      texts.addView(title);
      android.widget.TextView body = new android.widget.TextView(context);
      body.setText(Lang.getString(r[2]));
      body.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
      body.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      body.setTextColor(org.thunderdog.challegram.theme.Theme.textDecentColor());
      body.setPadding(0, org.thunderdog.challegram.tool.Screen.dp(2f), 0, 0);
      texts.addView(body);
      row.addView(texts, new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      box.addView(row);
    }
    return box;
  }

  private void load () {
    if (loading) return;
    loading = true;
    failed = false;
    new Thread(() -> {
      TdApi.SpeechRecognitionModels l = Tgx101Asr.list(tdlib);
      UI.post(() -> {
        loading = false;
        if (isDestroyed()) return;
        list = l;
        failed = l == null;
        buildList();
      });
    }, "SpeechPacks").start();
  }

  /** language code → its pack's name, size and whether it is on the phone (several languages may share a pack) */
  private final java.util.LinkedHashMap<String, String> packOf = new java.util.LinkedHashMap<>();
  private final java.util.HashMap<String, Long> packSize = new java.util.HashMap<>();
  private String query = "";

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  // (user 2026-12-12 «нужен поиск по языкам», then «она открывает поиск по чатам»): the search in the header looks
  // through the languages of this screen — RecyclerViewController's own search flag means the chats search
  @Override
  protected int getMenuId () {
    return R.id.menu_search;
  }

  @Override
  public void fillMenuItems (int id, org.thunderdog.challegram.navigation.HeaderView header, android.widget.LinearLayout menu) {
    if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      if (headerView != null) headerView.openSearchMode();
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    }
  }

  @Override
  protected int getSearchHint () {
    return R.string.Tgx101SpeechLanguages;
  }

  @Override
  protected void onSearchInputChanged (String query) {
    super.onSearchInputChanged(query);
    this.query = query.trim();
    buildList();
  }

  @Override
  protected void onLeaveSearchMode () {
    query = "";
    buildList();
  }

  private void buildList () {
    List<ListItem> items = new ArrayList<>();
    boolean searching = !query.isEmpty();
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    if (!searching) {
      // (user 2026-12-11, the reference's «Расшифровка звука» screen → «только в MagiX»): what it is, on top, in full
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_CUSTOM));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101LiveDictation, 0, R.string.Tgx101LiveDictation));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101LiveDictationHint));
    }

    // (user 2026-12-12, the screen: «Английский, русский, украинский» was one row, no language could be chosen) — one row
    // per language as the reference has them; download and delete still take the whole pack
    packOf.clear();
    packSize.clear();
    List<String> onPhone = Tgx101Asr.downloadedPacks();
    if (list != null) {
      for (TdApi.SpeechRecognitionModel m : list.models) {
        if (m.languageCodes.length == 1 && "tinypar".equals(m.languageCodes[0])) continue; // paragraphs, not a language
        String name = packName(m);
        packSize.put(name, size(m));
        for (String code : m.languageCodes) if (!packOf.containsKey(code)) packOf.put(code, name);
      }
    }
    for (String name : onPhone) { // offline: what's on the phone still shows (and can be deleted)
      String[] codes = Tgx101Asr.packCodes(name);
      if (codes == null) continue;
      if (!packSize.containsKey(name)) packSize.put(name, Tgx101Asr.modelFile(name).length());
      for (String code : codes) if (!packOf.containsKey(code)) packOf.put(code, name);
    }
    List<String> have = new ArrayList<>(), rest = new ArrayList<>();
    for (java.util.Map.Entry<String, String> e : packOf.entrySet()) {
      String title = fullName(e.getKey());
      if (searching && !matches(e.getKey(), title, query)) continue;
      (onPhone.contains(e.getValue()) ? have : rest).add(e.getKey());
    }
    java.util.Comparator<String> byName = (a, b) -> fullName(a).compareToIgnoreCase(fullName(b));
    java.util.Collections.sort(have, byName);
    java.util.Collections.sort(rest, byName);

    boolean autoShown = !onPhone.isEmpty() && (!searching || me.vkryl.core.StringUtils.containsIgnoreCase(Lang.getString(R.string.Tgx101SpeechAuto), query));
    if (autoShown || !have.isEmpty() || !rest.isEmpty()) {
      items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101SpeechLanguages));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      boolean first = true;
      if (autoShown) {
        items.add(new ListItem(ROW, R.id.btn_tgx101SpeechAuto).setData(org.thunderdog.challegram.dictation.Tgx101LiveDictation.AUTO));
        first = false;
      }
      for (List<String> part : java.util.Arrays.asList(have, rest)) {
        for (String code : part) {
          if (!first) items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          first = false;
          items.add(new ListItem(ROW, R.id.btn_tgx101SpeechPack).setData(code));
        }
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    if (list == null && !searching) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101SpeechPacksRetry, 0, R.string.Tgx101SpeechPacks));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    if (!searching) items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101SpeechPacksHint));
    adapter.setItems(items, false);
  }

  @Override
  public void onSpeechModelChanged (Tgx101SpeechModels.Model model) {
    if (isDestroyed() || adapter == null) return;
    // a download finished or a pack went: the order (downloaded first) may change
    buildList();
  }

  @Override
  public void destroy () {
    super.destroy();
    Tgx101SpeechModels.removeListener(this);
  }

  /** (user 2026-12-12 «ita ital тоже должно работать»): the name shown, the English one, its own one, or the code */
  private static boolean matches (String code, String title, String query) {
    if (me.vkryl.core.StringUtils.containsIgnoreCase(title, query)) return true;
    String q = query.toLowerCase(java.util.Locale.ROOT);
    if (code.toLowerCase(java.util.Locale.ROOT).startsWith(q)) return true;
    java.util.Locale l = new java.util.Locale(code.split("[-_]")[0]);
    return me.vkryl.core.StringUtils.containsIgnoreCase(l.getDisplayLanguage(java.util.Locale.ENGLISH), query)
      || me.vkryl.core.StringUtils.containsIgnoreCase(l.getDisplayLanguage(l), query);
  }

  /** (user 2026-12-12, the screen: «Арабский» ten times) — a dialect says its country (or script) in brackets */
  private static String fullName (String code) {
    String name = Tgx101Asr.languageName(code);
    String[] p = code.split("[-_]");
    if (p.length < 2) return name;
    java.util.Locale ui = Lang.locale();
    if ("ru".equals(ui.getLanguage()) || "uk".equals(ui.getLanguage())) {
      // regions the phone has no name for
      boolean uk = "uk".equals(ui.getLanguage());
      switch (p[1].toLowerCase(java.util.Locale.ROOT)) {
        case "gulf": return name + (uk ? " (Перська затока)" : " (Персидский залив)");
        case "levantine": case "levant": return name + (uk ? " (Левант)" : " (Левант)");
        case "maghrebi": return name + " (Магриб)";
      }
    }
    String extra = p[1].length() == 4 && android.os.Build.VERSION.SDK_INT >= 21 ? new java.util.Locale.Builder().setLanguage(p[0]).setScript(p[1]).build().getDisplayScript(ui)
      : new java.util.Locale(p[0], p[1]).getDisplayCountry(ui);
    return extra == null || extra.isEmpty() || extra.equalsIgnoreCase(p[1]) && p[1].length() > 3 ? name + " (" + p[1] + ")" : name + " (" + extra + ")";
  }

  private static String chosenLanguage () {
    return org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString("tgx101_live_language", org.thunderdog.challegram.dictation.Tgx101LiveDictation.AUTO);
  }

  /** a one-language pack whose language is the one dictation starts in */

  private static void choose (String code) {
    org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString("tgx101_live_language", code);
  }

  @Nullable
  private TdApi.SpeechRecognitionModel find (String name) {
    if (list == null) return null;
    for (TdApi.SpeechRecognitionModel m : list.models) if (packName(m).equals(name)) return m;
    return null;
  }

  @Override
  public void onClick (View v) {
    int id = v.getId();
    if (id == R.id.btn_tgx101LiveDictation) {
      Tgx101SpeechModels.setLiveDictation(adapter.toggleView(v));
    } else if (id == R.id.btn_tgx101SpeechPacksRetry) {
      if (!loading) {
        load();
        adapter.updateValuedSettingById(R.id.btn_tgx101SpeechPacksRetry);
      }
    } else if (id == R.id.btn_tgx101SpeechAuto) {
      choose(org.thunderdog.challegram.dictation.Tgx101LiveDictation.AUTO);
      buildList();
    } else if (id == R.id.btn_tgx101SpeechPack) {
      ListItem item = (ListItem) v.getTag();
      String code = (String) item.getData();
      String name = packOf.get(code);
      if (name == null || Tgx101SpeechModels.packProgress(name) >= 0) return;
      if (Tgx101Asr.downloadedPacks().contains(name)) {
        boolean canChoose = !code.equals(chosenLanguage());
        String[] codes = Tgx101Asr.packCodes(name);
        Long sz = packSize.get(name);
        // deleting takes the whole pack: its title says which languages go with it
        String title = (codes != null ? Tgx101Asr.packTitle(codes) : name) + (sz != null ? " · " + megabytes(sz) : "");
        int[] ids = canChoose ? new int[] {R.id.btn_done, R.id.btn_delete, R.id.btn_cancel} : new int[] {R.id.btn_delete, R.id.btn_cancel};
        String[] titles = canChoose ? new String[] {Lang.getString(R.string.Tgx101SpeechPackChoose), Lang.getString(R.string.Tgx101SpeechModelDelete), Lang.getString(R.string.Cancel)}
          : new String[] {Lang.getString(R.string.Tgx101SpeechModelDelete), Lang.getString(R.string.Cancel)};
        int[] colors = canChoose ? new int[] {OptionColor.NORMAL, OptionColor.RED, OptionColor.NORMAL} : new int[] {OptionColor.RED, OptionColor.NORMAL};
        int[] icons = canChoose ? new int[] {R.drawable.baseline_check_24, R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24} : new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24};
        showOptions(title, ids, titles, colors, icons, (view, optionId) -> {
          if (optionId == R.id.btn_done) {
            choose(code);
            buildList();
          } else if (optionId == R.id.btn_delete) {
            if (codes != null && java.util.Arrays.asList(codes).contains(chosenLanguage())) choose(org.thunderdog.challegram.dictation.Tgx101LiveDictation.AUTO);
            Tgx101SpeechModels.deletePack(name);
            buildList();
          }
          return true;
        });
      } else {
        TdApi.SpeechRecognitionModel m = find(name);
        if (m != null) Tgx101SpeechModels.downloadPack(tdlib, list, m);
      }
    }
  }
}

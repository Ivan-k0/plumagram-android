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
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-10-26, screenshots 21:31 of the official app): the stories kept on a profile — album chips on top
 * («All stories», the albums, «+ Add album» on one's own), the pinned ones first with a pin, each tile with its video
 * length and views; on one's own a long press adds to / removes from an album or (un)pins, and «Add» posts a new story
 * (into the album that is open). The own archive is the same grid without albums.
 */
public class Tgx101PostsController extends ViewController<Tgx101PostsController.Args> implements org.thunderdog.challegram.telegram.StoryListener {
  public static class Args {
    final long chatId;
    boolean archive;
    final @Nullable Runnable onChanged; // the profile under this screen: its number of posts may be another now

    public Args (long chatId, boolean archive, @Nullable Runnable onChanged) {
      this.chatId = chatId;
      this.archive = archive;
      this.onChanged = onChanged;
    }
  }

  public Tgx101PostsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private static final int ARCHIVE = -1;

  /** One grid: all stories (0), an album (its id) or the archive. Each keeps its own rows and its own place in the list, so
   *  going between them is two real grids moving side by side (user 2026-12-26 «переключение в публикациях между папками
   *  можешь сделать красивой?», «из архива в публикацию тоже делай плавно»): it was one grid emptied half-way, and the new
   *  tiles jumped in when the answer came */
  private final class Page {
    final int key;
    final List<TdApi.Story> stories = new ArrayList<>();
    final Set<Integer> pinned = new HashSet<>();
    final FrameLayout view;
    final RecyclerView list;
    final TextView empty;
    final RecyclerView.Adapter<RecyclerView.ViewHolder> adapter;
    boolean loading, ended, loaded, fresh;
    int generation;
    @Nullable Runnable onLoaded;

    Page (int key) {
      this.key = key;
      view = new FrameLayout(context);
      list = new org.thunderdog.challegram.v.CustomRecyclerView(context);
      list.setLayoutManager(new GridLayoutManager(context, 3));
      int gap = Screen.dp(1.5f);
      list.addItemDecoration(new RecyclerView.ItemDecoration() {
        @Override
        public void getItemOffsets (@NonNull android.graphics.Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
          outRect.set(gap, gap, gap, gap);
        }
      });
      adapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
          Tile tile = new Tile(parent.getContext());
          tile.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
          return new RecyclerView.ViewHolder(tile) { };
        }

        @Override
        public void onBindViewHolder (@NonNull RecyclerView.ViewHolder holder, int position) {
          Tile tile = (Tile) holder.itemView;
          TdApi.Story story = stories.get(position);
          tile.bind(story, pinned.contains(story.id));
          loadThumb(tile, story);
          tile.setOnClickListener(v -> open(Page.this, holder.getBindingAdapterPosition()));
          tile.setOnLongClickListener(v -> {
            storyOptions(Page.this, holder.getBindingAdapterPosition());
            return true;
          });
          if (position > stories.size() - 7) loadMore();
        }

        @Override
        public int getItemCount () {
          return stories.size();
        }
      };
      list.setAdapter(adapter);
      list.setPadding(0, 0, 0, Screen.dp(72f) + MainController.tgx101CapsuleSpace());
      list.setClipToPadding(false);
      view.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      empty = new TextView(context);
      empty.setTextColor(Theme.textDecentColor());
      empty.setTextSize(15f);
      empty.setGravity(Gravity.CENTER);
      empty.setPadding(Screen.dp(24f), 0, Screen.dp(24f), 0);
      empty.setVisibility(View.GONE);
      view.addView(empty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    boolean isArchive () {
      return key == ARCHIVE;
    }

    /** asks for the first stories again; what is shown stays until the answer comes, and stays for good if nothing changed */
    void reload () {
      generation++;
      loading = false;
      fresh = true;
      load();
    }

    void loadMore () {
      if (!ended && !fresh) load();
    }

    private void load () {
      if (loading) return;
      loading = true;
      final int gen = generation;
      final boolean first = fresh || stories.isEmpty();
      long chatId = getArgumentsStrict().chatId;
      int from = first ? 0 : stories.get(stories.size() - 1).id;
      TdApi.Function<TdApi.Stories> f = isArchive() ? new TdApi.GetChatArchivedStories(chatId, from, 30)
        : key != 0 ? new TdApi.GetStoryAlbumStories(chatId, key, first ? 0 : stories.size(), 30)
        : new TdApi.GetChatPostedToChatPageStories(chatId, from, 30);
      tdlib.send(f, (result, error) -> runOnUiThreadOptional(() -> {
        if (gen != generation) return;
        loading = fresh = false;
        if (error != null || result == null) {
          // what is shown stays, and the end isn't reached: the next row that comes on screen asks again
          org.thunderdog.challegram.Tgx101Diag.mark("posts: not loaded" + (error != null ? " — " + error.message : ""));
          if (stories.isEmpty()) ended = true;
          loaded = true;
          checkEmpty();
          if (stories.isEmpty() && error != null) empty.setText(org.thunderdog.challegram.data.TD.toErrorString(error));
          Runnable then = onLoaded;
          onLoaded = null;
          if (then != null) then.run();
          return;
        }
        TdApi.Story[] got = result.stories;
        Set<Integer> pins = new HashSet<>();
        if (result.pinnedStoryIds != null) for (int id : result.pinnedStoryIds) pins.add(id);
        if (first) {
          if (!loaded || !startsWith(got) || !pins.equals(pinned)) {
            stories.clear();
            pinned.clear();
            java.util.Collections.addAll(stories, got);
            pinned.addAll(pins);
            ended = got.length == 0 || stories.size() >= result.totalCount;
            adapter.notifyDataSetChanged();
          } else {
            // the end may have come on screen meanwhile, and no row asks again
            int last = ((GridLayoutManager) list.getLayoutManager()).findLastVisibleItemPosition();
            if (last > stories.size() - 7) list.post(this::loadMore);
          }
        } else if (got.length == 0) {
          ended = true;
        } else {
          int start = stories.size();
          java.util.Collections.addAll(stories, got);
          pinned.addAll(pins);
          adapter.notifyItemRangeInserted(start, got.length);
          if (stories.size() >= result.totalCount) ended = true;
        }
        loaded = true;
        checkEmpty();
        Runnable after = onLoaded;
        onLoaded = null;
        if (after != null) after.run();
        if (this == current) prepareNeighbours();
      }));
    }

    private boolean startsWith (TdApi.Story[] got) {
      if (got.length > stories.size() || (got.length == 0) != stories.isEmpty()) return false;
      for (int i = 0; i < got.length; i++) if (got[i].id != stories.get(i).id) return false;
      return true;
    }

    void checkEmpty () {
      if (stories.isEmpty()) empty.setText(Lang.getString(isArchive() ? R.string.Tgx101PostsArchiveEmpty : R.string.Tgx101PostsEmpty));
      empty.setVisibility(stories.isEmpty() ? View.VISIBLE : View.GONE);
    }
  }

  private final List<TdApi.StoryAlbum> albums = new ArrayList<>();
  private int albumId; // 0 — all stories; in the archive — the album one comes back to
  private final android.util.SparseArray<Page> pages = new android.util.SparseArray<>();
  private Page current;
  private @Nullable Page beside; // the grid that moves next to the current one, under the finger or by itself
  private FrameLayout pagesWrap;
  private LinearLayout chips;
  private HorizontalScrollView chipScroll;
  private View addButton;
  private TextView tabPosts, tabArchive;
  private float tabFactor; // 0 — «Posts», 1 — «Archive»
  private @Nullable android.animation.ValueAnimator slide;
  private @Nullable Page waited; // the grid whose first answer the slide waits for
  private int slideWait;
  private int chipsTop; // the chips' height, 0 — there are none

  private boolean isOwn () {
    return getArgumentsStrict().chatId == tdlib.selfChatId();
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101Posts;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(getArgumentsStrict().archive ? R.string.Tgx101PostsArchive : R.string.Tgx101Posts);
  }

  // TGx101 (user 2026-10-26 «архив вынести в окно самих публикаций отдельным переключением вверху, нативно, по тапу»):
  // on one's own profile the title is a two-way switch «Posts | Archive»
  private LinearLayout headerSwitch;

  @Override
  public View getCustomHeaderCell () {
    if (!isOwn()) return null;
    if (headerSwitch == null) {
      headerSwitch = new LinearLayout(context) {
        private final Paint pill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final android.graphics.Path clip = new android.graphics.Path();

        // the white pill goes from one word to the other together with the grids, the letters change colour right at its edge
        @Override
        protected void dispatchDraw (@NonNull Canvas c) {
          super.dispatchDraw(c);
          r.set(tabPosts.getLeft() + (tabArchive.getLeft() - tabPosts.getLeft()) * tabFactor, tabPosts.getTop(),
            tabPosts.getRight() + (tabArchive.getRight() - tabPosts.getRight()) * tabFactor, tabPosts.getBottom());
          pill.setColor(0xffffffff);
          c.drawRoundRect(r, Screen.dp(15f), Screen.dp(15f), pill);
          c.save();
          if (android.os.Build.VERSION.SDK_INT >= 18) {
            clip.rewind();
            clip.addRoundRect(r, Screen.dp(15f), Screen.dp(15f), android.graphics.Path.Direction.CW);
            c.clipPath(clip);
          } else {
            c.clipRect(r); // Android 4.1–4.2 throw on a path clip when the view is drawn by the GPU
          }
          for (TextView t : new TextView[] {tabPosts, tabArchive}) {
            android.text.Layout layout = t.getLayout();
            if (layout == null) continue;
            int color = layout.getPaint().getColor();
            layout.getPaint().setColor(Theme.headerColor());
            c.save();
            c.translate(t.getLeft() + t.getTotalPaddingLeft(), t.getTop() + t.getTotalPaddingTop());
            layout.draw(c);
            c.restore();
            layout.getPaint().setColor(color);
          }
          c.restore();
        }
      };
      headerSwitch.setOrientation(LinearLayout.HORIZONTAL);
      headerSwitch.setGravity(Gravity.CENTER_VERTICAL);
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(0x26ffffff);
      bg.setCornerRadius(Screen.dp(18f));
      headerSwitch.setBackground(bg);
      headerSwitch.setPadding(Screen.dp(3f), Screen.dp(3f), Screen.dp(3f), Screen.dp(3f));
      tabPosts = headerTab(R.string.Tgx101Posts, false);
      tabArchive = headerTab(R.string.Tgx101PostsArchiveShort, true);
      FrameLayout wrap = new FrameLayout(context);
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(36f), Gravity.CENTER_VERTICAL | Gravity.START);
      lp.leftMargin = Screen.dp(68f);
      wrap.addView(headerSwitch, lp);
      // (crash 2026-10-26 21:52): the header sets a top margin on its custom cell — the params must take margins
      wrap.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, org.thunderdog.challegram.navigation.HeaderView.getSize(false)));
      paintHeaderTabs(getArgumentsStrict().archive ? 1f : 0f);
      return wrap;
    }
    return (View) headerSwitch.getParent();
  }

  private TextView headerTab (int text, boolean archive) {
    TextView t = new TextView(context);
    t.setText(Lang.getString(text));
    t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    t.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    t.setTextColor(0xccffffff);
    t.setGravity(Gravity.CENTER);
    t.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
    t.setOnClickListener(v -> setArchive(archive));
    headerSwitch.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
    return t;
  }

  private void paintHeaderTabs (float factor) {
    tabFactor = factor;
    if (tabPosts == null) return;
    headerSwitch.invalidate();
  }

  private void setArchive (boolean archive) {
    Args args = getArgumentsStrict();
    if (args.archive == archive) return;
    args.archive = archive;
    slideTo(archive ? ARCHIVE : albumId, archive ? 1 : -1);
  }

  // (user 2026-10-26 «свайп в публикациях должен переключать папки; назад — только на первой»)
  private int albumPosition () {
    return albumIndex(albumId);
  }

  private int albumAt (int position) {
    return position <= 0 || position > albums.size() ? 0 : albums.get(position - 1).id;
  }

  private boolean hasAlbum (int dir) {
    int next = albumPosition() + dir;
    return next >= 0 && next <= albums.size();
  }

  private boolean canSwipeAlbums (int dir) {
    return !getArgumentsStrict().archive && !albums.isEmpty() && !(dir == -1 && albumId == 0);
  }

  @Override
  public boolean canSlideBackFrom (org.thunderdog.challegram.navigation.NavigationController navigationController, float x, float y) {
    return getArgumentsStrict().archive || albumId == 0 || albums.isEmpty() || x <= Screen.dp(16f);
  }

  /** TGx101: goes down under the player's bar (user 2026-12-25: a playing track covered the search field of the settings) */
  @Override
  protected boolean tgx101PadUnderPlayer () {
    return true;
  }

  @Override
  protected View onCreateView (Context context) {
    FrameLayout root = new FrameLayout(context);
    org.thunderdog.challegram.support.ViewSupport.setThemedBackground(root, ColorId.background, this);
    HorizontalScrollView chipScroll = new HorizontalScrollView(context);
    this.chipScroll = chipScroll;
    chipScroll.setHorizontalScrollBarEnabled(false);
    chips = new LinearLayout(context);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setPadding(Screen.dp(8f), Screen.dp(8f), Screen.dp(8f), Screen.dp(8f));
    chipScroll.addView(chips);
    chipScroll.setVisibility(View.GONE);

    // (user 2026-10-26 «свайп в публикациях работает плохо, а где пусто — не работает вовсе»): the whole area under the
    // chips takes the sideways swipe, the grid follows the finger and goes on to the next album or springs back
    pagesWrap = new FrameLayout(context) {
      private float downX, downY;
      private boolean decided, dragging;
      private @Nullable android.view.VelocityTracker velocity;
      private final int slop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();

      @Override
      public boolean dispatchTouchEvent (android.view.MotionEvent e) {
        switch (e.getActionMasked()) {
          case android.view.MotionEvent.ACTION_DOWN:
            downX = e.getX();
            downY = e.getY();
            dragging = false;
            decided = !current.isArchive() && downY < chipsHeight(); // the chips scroll by themselves
            if (velocity != null) velocity.recycle();
            velocity = android.view.VelocityTracker.obtain();
            velocity.addMovement(e);
            super.dispatchTouchEvent(e);
            return true; // the empty area too
          case android.view.MotionEvent.ACTION_MOVE: {
            if (velocity != null) velocity.addMovement(e);
            float dx = e.getX() - downX, dy = e.getY() - downY;
            if (!decided && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
              decided = true;
              if (Math.abs(dx) > Math.abs(dy) * 1.2f && canSwipeAlbums(dx < 0 ? 1 : -1)) {
                dragging = true;
                downX = e.getX();
                endSlide();
                android.view.MotionEvent cancel = android.view.MotionEvent.obtain(e);
                cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
              }
            }
            if (dragging) {
              float t = e.getX() - downX;
              int dir = t < 0 ? 1 : -1;
              boolean has = t != 0 && hasAlbum(dir);
              setBeside(has ? page(albumAt(albumPosition() + dir)) : null);
              if (!has) t /= 3f; // the end: it only gives a little
              if (dir == -1 && albumId == 0) t = 0;
              place(t, dir);
              return true;
            }
            break;
          }
          case android.view.MotionEvent.ACTION_UP:
          case android.view.MotionEvent.ACTION_CANCEL: {
            if (dragging) {
              dragging = false;
              float t = current.view.getTranslationX();
              float vx = 0;
              if (velocity != null) {
                velocity.addMovement(e);
                velocity.computeCurrentVelocity(1000);
                vx = velocity.getXVelocity();
              }
              int dir = t < 0 ? 1 : -1;
              boolean along = Math.signum(vx) == Math.signum(t);
              boolean go = e.getActionMasked() == android.view.MotionEvent.ACTION_UP && beside != null
                && (Math.abs(vx) > Screen.dp(500f) ? along : Math.abs(t) > getWidth() * .25f);
              if (go) albumId = beside.key;
              slide(t, dir, go, vx);
              return true;
            }
            break;
          }
        }
        return super.dispatchTouchEvent(e);
      }
    };
    root.addView(pagesWrap, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    current = page(getArgumentsStrict().archive ? ARCHIVE : albumId);
    current.view.setVisibility(View.VISIBLE);
    pagesWrap.addView(chipScroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

    if (isOwn()) {
      TextView add = new TextView(context);
      addButton = add;
      if (getArgumentsStrict().archive) add.setVisibility(View.GONE);
      add.setText(Lang.getString(R.string.Tgx101PostsAdd));
      add.setTextColor(0xffffffff);
      add.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      add.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      add.setGravity(Gravity.CENTER);
      add.setPadding(Screen.dp(22f), 0, Screen.dp(22f), 0);
      add.setCompoundDrawablePadding(Screen.dp(8f));
      android.graphics.drawable.Drawable cam = org.thunderdog.challegram.tool.Drawables.get(R.drawable.baseline_camera_alt_24);
      if (cam != null) {
        cam = cam.mutate();
        cam.setColorFilter(new android.graphics.PorterDuffColorFilter(0xffffffff, android.graphics.PorterDuff.Mode.SRC_IN));
        add.setCompoundDrawablesWithIntrinsicBounds(cam, null, null, null);
      }
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(Theme.getColor(ColorId.fillingPositive));
      bg.setCornerRadius(Screen.dp(24f));
      add.setBackground(bg);
      add.setOnClickListener(v -> {
        Tgx101StoryEditor.tgx101TargetAlbumId = albumId;
        Tgx101StoryEditor.pickAndOpen((BaseActivity) context, tdlib);
      });
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(48f), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
      lp.bottomMargin = Screen.dp(16f) + MainController.tgx101CapsuleSpace();
      root.addView(add, lp);
    }

    loadAlbums();
    tdlib.listeners().subscribeForGlobalUpdates(this);
    return root;
  }

  /** a story posted from here comes up in the grids once it is uploaded (the grid stayed empty until it was opened again) */
  @Override
  public void onStorySendSucceeded (@NonNull TdApi.Story story, int oldStoryId) {
    runOnUiThreadOptional(() -> {
      if (story.posterChatId != getArgumentsStrict().chatId) return;
      for (int i = 0; i < pages.size(); i++) pages.valueAt(i).reload();
    });
  }

  @Override
  public void onStoryUpdated (@NonNull TdApi.Story story) { }

  @Override
  public void onStoryDeleted (long storySenderChatId, int storyId) { }

  @Override
  public void destroy () {
    super.destroy();
    tdlib.listeners().unsubscribeFromGlobalUpdates(this);
    if (slide != null) slide.cancel();
  }

  // Grids

  private Page page (int key) {
    Page page = pages.get(key);
    if (page == null) {
      page = new Page(key);
      pages.put(key, page);
      page.view.setVisibility(View.INVISIBLE);
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
      lp.topMargin = page.isArchive() ? 0 : chipsHeight();
      pagesWrap.addView(page.view, 0, lp);
      page.reload();
    }
    return page;
  }

  private void removePage (Page page) {
    page.generation++; // its answer is of no use any more
    pages.remove(page.key);
    pagesWrap.removeView(page.view);
  }

  /** the grids a swipe or two, or a tap in the header, away are ready before they are asked for; far ones are let go */
  private void prepareNeighbours () {
    if (slide != null || beside != null) return; // once the grids stand still
    Set<Integer> near = new HashSet<>();
    near.add(current.key);
    near.add(albumId);
    if (!current.isArchive()) {
      // two on each side: quick swipes one after another ran ahead of the answers into empty grids
      for (int d = -2; d <= 2; d++) if (hasAlbum(d)) near.add(albumAt(albumPosition() + d));
    }
    if (isOwn()) near.add(ARCHIVE);
    for (int key : near) page(key);
    for (int i = pages.size() - 1; i >= 0 && pages.size() > 8; i--) {
      Page page = pages.valueAt(i);
      if (!near.contains(page.key)) removePage(page);
    }
  }

  private void setBeside (@Nullable Page page) {
    if (beside == page) return;
    if (beside != null) beside.view.setVisibility(View.INVISIBLE);
    beside = page;
    if (page != null) page.view.setVisibility(View.VISIBLE);
  }

  /** the current grid moved by t, the one beside it follows edge to edge; chips, header and button go along */
  private void place (float t, int dir) {
    float width = Math.max(1, pagesWrap.getWidth());
    current.view.setTranslationX(t);
    if (beside == null) return;
    beside.view.setTranslationX(t + dir * width);
    float p = Math.min(1f, Math.abs(t) / width);
    if (current.isArchive() || beside.isArchive()) {
      float archive = current.isArchive() ? 1f - p : p;
      paintHeaderTabs(archive);
      chipScroll.setVisibility(chipsTop == 0 ? View.GONE : View.VISIBLE);
      chipScroll.setTranslationX((current.isArchive() ? beside : current).view.getTranslationX());
      if (addButton != null) {
        addButton.setVisibility(archive < 1f ? View.VISIBLE : View.GONE);
        addButton.setAlpha(1f - archive);
        addButton.setTranslationY(Screen.dp(24f) * archive);
      }
    } else {
      paintChips(current.key, beside.key, p);
    }
  }

  private void slideTo (int key, int dir) {
    endSlide();
    if (current.key == key) return;
    Page next = page(key);
    if (next.loaded) next.reload(); // what is there is shown at once, news replace it
    Runnable start = () -> {
      waited = null;
      slideWait++;
      setBeside(next);
      slide(0f, dir, true, 0f);
    };
    if (next.loaded || pagesWrap.getWidth() == 0) {
      start.run();
      return;
    }
    // first time here: the grid comes with its tiles; a slow answer is not waited for longer than a moment
    waited = next;
    int wait = ++slideWait;
    next.onLoaded = () -> pagesWrap.post(() -> {
      if (wait == slideWait && waited == next) start.run();
    });
    pagesWrap.postDelayed(() -> {
      if (wait == slideWait && waited == next) start.run();
    }, 250);
  }

  private void slide (float from, int dir, boolean go, float velocity) {
    float width = pagesWrap.getWidth(), to = go ? -dir * width : 0f;
    if (width == 0 || from == to) {
      finishSlide(go);
      return;
    }
    long duration = velocity == 0f ? 300 : 280;
    if (Math.abs(velocity) > Screen.dp(500f)) duration = Math.max(150, Math.min(280, Math.round(2500f * Math.abs(to - from) / Math.abs(velocity))));
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(from, to);
    slide = a;
    a.setDuration(duration);
    a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
    a.addUpdateListener(x -> place((float) x.getAnimatedValue(), dir));
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (slide == a) {
          slide = null;
          if (!isDestroyed()) finishSlide(go);
        }
      }
    });
    if (go) showChip(beside.key);
    a.start();
  }

  private void finishSlide (boolean go) {
    if (go && beside != null) {
      current.view.setVisibility(View.INVISIBLE);
      current = beside;
      beside = null;
    } else {
      setBeside(null);
    }
    current.view.setVisibility(View.VISIBLE);
    current.view.setTranslationX(0f);
    settle();
    prepareNeighbours();
  }

  /** a new touch or tap: the grids take their places at once */
  private void endSlide () {
    if (slide != null) {
      slide.end();
    } else if (waited != null) {
      Page next = waited;
      waited = null;
      slideWait++;
      setBeside(next);
      finishSlide(true);
    }
  }

  private int chipsHeight () {
    if (chips == null || chips.getChildCount() == 0 || (albums.isEmpty() && !isOwn())) return 0;
    chips.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    return chips.getMeasuredHeight();
  }

  /** everything around the grids as it is with the current one at rest */
  private void settle () {
    boolean archive = current.isArchive();
    paintHeaderTabs(archive ? 1f : 0f);
    paintChips(albumId, albumId, 1f);
    int top = chipsTop = chipsHeight();
    chipScroll.setTranslationX(archive ? -pagesWrap.getWidth() : 0f);
    chipScroll.setVisibility(top == 0 || (archive && pagesWrap.getWidth() == 0) ? View.GONE : View.VISIBLE);
    for (int i = 0; i < pages.size(); i++) {
      Page page = pages.valueAt(i);
      FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) page.view.getLayoutParams();
      int margin = page.isArchive() ? 0 : top;
      if (lp.topMargin != margin) {
        lp.topMargin = margin;
        page.view.setLayoutParams(lp);
      }
    }
    if (addButton != null) {
      addButton.setVisibility(archive ? View.GONE : View.VISIBLE);
      addButton.setAlpha(1f);
      addButton.setTranslationY(0f);
    }
  }

  // Albums

  private void loadAlbums () {
    tdlib.send(new TdApi.GetChatStoryAlbums(getArgumentsStrict().chatId), (result, error) -> runOnUiThreadOptional(() -> {
      endSlide();
      albums.clear();
      if (result != null) java.util.Collections.addAll(albums, result.albums);
      buildChips();
      settle();
      chipScroll.post(() -> showChip(albumId)); // the row may have become shorter
      if (current.loaded) prepareNeighbours();
    }));
  }

  private void buildChips () {
    chips.removeAllViews();
    addChip(Lang.getString(R.string.Tgx101PostsAll), 0, v -> selectAlbum(0));
    for (TdApi.StoryAlbum album : albums) {
      addChip(album.name, album.id, v -> selectAlbum(album.id)).setOnLongClickListener(v -> {
        if (isOwn()) albumOptions(album);
        return isOwn();
      });
    }
    if (isOwn()) addChip("+ " + Lang.getString(R.string.Tgx101PostsAddAlbum), null, v -> askAlbumName(null, null));
  }

  /** the mark goes from one chip to the other as the grids move */
  private void paintChips (int from, int to, float p) {
    for (int i = 0; i < chips.getChildCount(); i++) {
      TextView chip = (TextView) chips.getChildAt(i);
      Object key = chip.getTag();
      float on = key == null ? 0f : (int) key == to ? p : (int) key == from ? 1f - p : 0f;
      chip.setTextColor(ColorUtils.fromToArgb(Theme.textDecentColor(), Theme.textAccentColor(), on));
      ((GradientDrawable) chip.getBackground()).setColor(ColorUtils.alphaColor(.12f * on, Theme.textAccentColor()));
    }
  }

  private void showChip (int key) {
    for (int i = 0; i < chips.getChildCount(); i++) {
      View chip = chips.getChildAt(i);
      if (chip.getTag() != null && (int) chip.getTag() == key) {
        chipScroll.smoothScrollTo(chip.getLeft() + chip.getWidth() / 2 - chipScroll.getWidth() / 2, 0);
      }
    }
  }

  private TextView addChip (String text, @Nullable Integer key, View.OnClickListener onClick) {
    TextView chip = new TextView(context);
    chip.setText(text);
    chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    chip.setSingleLine(true);
    chip.setPadding(Screen.dp(14f), Screen.dp(7f), Screen.dp(14f), Screen.dp(7f));
    chip.setTag(key);
    chip.setTextColor(Theme.textDecentColor());
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(0);
    bg.setCornerRadius(Screen.dp(18f));
    chip.setBackground(bg);
    chip.setOnClickListener(onClick);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.rightMargin = Screen.dp(4f);
    chips.addView(chip, lp);
    return chip;
  }

  private int albumIndex (int id) {
    for (int i = 0; i < albums.size(); i++) if (albums.get(i).id == id) return i + 1;
    return 0;
  }

  private void selectAlbum (int id) {
    endSlide();
    if (albumId == id) return;
    int dir = albumIndex(id) > albumIndex(albumId) ? 1 : -1;
    albumId = id;
    slideTo(id, dir);
  }

  private void askAlbumName (@Nullable TdApi.StoryAlbum album, @Nullable int[] storyIds) {
    // the app's own window (it was the system's old-looking one, in the phone's language)
    openInputAlert(Lang.getString(album != null ? R.string.Tgx101PostsRenameAlbum : R.string.Tgx101PostsAddAlbum), Lang.getString(R.string.Tgx101PostsAlbumName),
      R.string.Done, R.string.Cancel, album != null ? album.name : null, (view, result) -> {
        String name = result.trim();
        if (name.isEmpty()) return false;
        long chatId = getArgumentsStrict().chatId;
        if (album != null) {
          tdlib.send(new TdApi.SetStoryAlbumName(chatId, album.id, name), (r, e) -> afterAlbumChange(e));
        } else {
          tdlib.send(new TdApi.CreateStoryAlbum(chatId, name, storyIds != null ? storyIds : new int[0]), (r, e) -> afterAlbumChange(e));
        }
        return true;
      }, true).getEditText().setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
  }

  private void afterAlbumChange (@Nullable TdApi.Error error) {
    runOnUiThreadOptional(() -> {
      if (error != null) UI.showError(error);
      endSlide();
      Page now = page(getArgumentsStrict().archive ? ARCHIVE : albumId);
      if (now != current) { // the open album was deleted: over to all stories
        setBeside(now);
        finishSlide(true);
      } else {
        now.reload();
      }
      dropOthers();
      loadAlbums();
      tellChanged();
    });
  }

  private void tellChanged () {
    Runnable onChanged = getArgumentsStrict().onChanged;
    if (onChanged != null) onChanged.run();
  }

  /** stories moved between the grids: the ones not on screen are asked for again */
  private void dropOthers () {
    for (int i = pages.size() - 1; i >= 0; i--) if (pages.valueAt(i) != current) removePage(pages.valueAt(i));
  }

  private void albumOptions (TdApi.StoryAlbum album) {
    showOptions(album.name, new int[] {R.id.btn_edit, R.id.btn_delete}, new String[] {Lang.getString(R.string.Tgx101PostsRenameAlbum), Lang.getString(R.string.Tgx101PostsDeleteAlbum)},
      new int[] {OptionColor.NORMAL, OptionColor.RED}, new int[] {R.drawable.baseline_edit_24, R.drawable.baseline_delete_24}, (v, id) -> {
        if (id == R.id.btn_edit) {
          askAlbumName(album, null);
        } else if (id == R.id.btn_delete) {
          if (albumId == album.id) albumId = 0;
          tdlib.send(new TdApi.DeleteStoryAlbum(getArgumentsStrict().chatId, album.id), (r, e) -> afterAlbumChange(e));
        }
        return true;
      });
  }

  // Stories

  private void open (Page page, int position) {
    List<TdApi.Story> stories = page.stories;
    if (position < 0 || position >= stories.size()) return;
    List<TdApi.StoryInfo> infos = new ArrayList<>();
    for (int i = position; i < stories.size(); i++) {
      TdApi.Story s = stories.get(i);
      infos.add(new TdApi.StoryInfo(s.id, s.date, false, false));
    }
    TdApi.ChatActiveStories person = new TdApi.ChatActiveStories(getArgumentsStrict().chatId, null, 0, false, 0, infos.toArray(new TdApi.StoryInfo[0]));
    List<TdApi.ChatActiveStories> people = new ArrayList<>();
    people.add(person);
    new Tgx101StoryViewer(context, tdlib, people, 0, true).show();
  }

  private void storyOptions (Page page, int position) {
    List<TdApi.Story> stories = page.stories;
    Set<Integer> pinned = page.pinned;
    // TGx101 (user 2026-12-04 «нет возможности удалять истории, публикации… зажимаешь, а там нет такого пункта; в архиве по
    // зажатию вообще ничего»): the archive has its menu too, and both can delete and move between the profile and the archive
    if (!isOwn() || position < 0 || position >= stories.size()) return;
    final boolean inArchive = page.isArchive();
    TdApi.Story story = stories.get(position);
    long chatId = getArgumentsStrict().chatId;
    List<Integer> ids = new ArrayList<>();
    List<String> names = new ArrayList<>();
    List<Integer> icons = new ArrayList<>();
    List<Integer> colors = new ArrayList<>();
    boolean isPinned = pinned.contains(story.id);
    if (!inArchive) {
      ids.add(R.id.btn_pinUnpin); names.add(Lang.getString(isPinned ? R.string.Tgx101PostsUnpin : R.string.Tgx101PostsPin)); icons.add(R.drawable.deproko_baseline_pin_24); colors.add(OptionColor.NORMAL);
      if (story.canBeAddedToAlbum) {
        ids.add(R.id.btn_addToFolder); names.add(Lang.getString(R.string.Tgx101PostsToAlbum)); icons.add(R.drawable.baseline_folder_24); colors.add(OptionColor.NORMAL);
      }
      if (page.key != 0) {
        ids.add(R.id.btn_removeFromFolder); names.add(Lang.getString(R.string.Tgx101PostsFromAlbum)); icons.add(R.drawable.baseline_remove_circle_24); colors.add(OptionColor.NORMAL);
      }
    }
    if (story.canToggleIsPostedToChatPage) {
      ids.add(R.id.btn_archive); names.add(Lang.getString(inArchive ? R.string.Tgx101PostsToProfile : R.string.Tgx101PostsToArchive)); icons.add(inArchive ? R.drawable.baseline_unarchive_24 : R.drawable.baseline_archive_24); colors.add(OptionColor.NORMAL);
    }
    if (story.canBeDeleted) {
      ids.add(R.id.btn_delete); names.add(Lang.getString(R.string.Delete)); icons.add(R.drawable.baseline_delete_24); colors.add(OptionColor.RED);
    }
    if (ids.isEmpty()) return;
    int[] idArr = new int[ids.size()], iconArr = new int[ids.size()], colorArr = new int[ids.size()];
    for (int i = 0; i < idArr.length; i++) { idArr[i] = ids.get(i); iconArr[i] = icons.get(i); colorArr[i] = colors.get(i); }
    showOptions(null, idArr, names.toArray(new String[0]), colorArr, iconArr, (v, id) -> {
      if (id == R.id.btn_archive) {
        tdlib.send(new TdApi.ToggleStoryIsPostedToChatPage(chatId, story.id, inArchive), (r, e) -> afterStoryGone(page, story.id, e));
        return true;
      }
      if (id == R.id.btn_delete) {
        showOptions(Lang.getString(R.string.Tgx101PostsDeleteConfirm), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Delete), Lang.getString(R.string.Cancel)},
          new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (v2, id2) -> {
            if (id2 == R.id.btn_delete) {
              tdlib.send(new TdApi.DeleteStory(chatId, story.id), (r, e) -> afterStoryGone(page, story.id, e));
            }
            return true;
          });
        return true;
      }
      if (id == R.id.btn_pinUnpin) {
        List<Integer> now = new ArrayList<>(pinned);
        if (isPinned) now.remove(Integer.valueOf(story.id)); else now.add(0, story.id);
        int[] arr = new int[now.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = now.get(i);
        tdlib.send(new TdApi.SetChatPinnedStories(chatId, arr), (r, e) -> afterAlbumChange(e));
      } else if (id == R.id.btn_addToFolder) {
        chooseAlbum(story);
      } else if (id == R.id.btn_removeFromFolder) {
        tdlib.send(new TdApi.RemoveStoryAlbumStories(chatId, page.key, new int[] {story.id}), (r, e) -> afterAlbumChange(e));
      }
      return true;
    });
  }

  /** The story left this grid (deleted, or moved between the profile and the archive) */
  private void afterStoryGone (Page page, int storyId, @Nullable TdApi.Error error) {
    runOnUiThreadOptional(() -> {
      if (error != null) {
        UI.showError(error);
        return;
      }
      for (int i = 0; i < page.stories.size(); i++) {
        if (page.stories.get(i).id == storyId) {
          page.stories.remove(i);
          page.pinned.remove(storyId);
          page.adapter.notifyItemRemoved(i);
          break;
        }
      }
      page.checkEmpty();
      endSlide();
      dropOthers();
      tellChanged();
      prepareNeighbours();
    });
  }

  private void chooseAlbum (TdApi.Story story) {
    int n = albums.size() + 1;
    int[] ids = new int[n], icons = new int[n];
    String[] names = new String[n];
    for (int i = 0; i < albums.size(); i++) {
      ids[i] = i + 1;
      names[i] = albums.get(i).name;
      icons[i] = R.drawable.baseline_folder_24;
    }
    ids[n - 1] = -1;
    names[n - 1] = "+ " + Lang.getString(R.string.Tgx101PostsAddAlbum);
    icons[n - 1] = R.drawable.baseline_add_24;
    showOptions(Lang.getString(R.string.Tgx101PostsToAlbum), ids, names, null, icons, (v, id) -> {
      if (id == -1) {
        askAlbumName(null, new int[] {story.id});
      } else {
        TdApi.StoryAlbum album = albums.get(id - 1);
        tdlib.send(new TdApi.AddStoryAlbumStories(getArgumentsStrict().chatId, album.id, new int[] {story.id}), (r, e) -> runOnUiThreadOptional(() -> {
          if (e != null) UI.showError(e);
          else {
            UI.showToast(Lang.getString(R.string.Tgx101PostsAdded, album.name), android.widget.Toast.LENGTH_SHORT);
            Page there = pages.get(album.id);
            if (there != null) there.reload();
            tellChanged(); // one from the archive is on the profile now
          }
        }));
      }
      return true;
    });
  }

  // Tiles

  private static final class Tile extends ImageView {
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG), shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pill = new RectF();
    private String duration, views;
    private boolean isPinned;
    int storyId;

    Tile (Context context) {
      super(context);
      setScaleType(ScaleType.CENTER_CROP);
      setBackgroundColor(Theme.getColor(ColorId.placeholder));
      text.setColor(0xffffffff);
      text.setTextSize(Screen.dp(12.5f));
      text.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      shade.setColor(0x66000000);
    }

    void bind (TdApi.Story story, boolean pinned) {
      storyId = story.id;
      setImageBitmap(null);
      isPinned = pinned;
      duration = story.content instanceof TdApi.StoryContentVideo && ((TdApi.StoryContentVideo) story.content).video != null
        ? Strings.buildDuration(Math.round(((TdApi.StoryContentVideo) story.content).video.duration)) : null;
      views = story.interactionInfo != null && story.interactionInfo.viewCount > 0 ? Strings.buildCounter(story.interactionInfo.viewCount) : null;
      invalidate();
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, widthMeasureSpec);
      setMeasuredDimension(getMeasuredWidth(), Math.round(getMeasuredWidth() * 1.25f));
    }

    @Override
    protected void onDraw (Canvas c) {
      super.onDraw(c);
      float pad = Screen.dp(6f), h = getHeight(), w = getWidth(), base = h - pad - Screen.dp(4f);
      if (duration != null) drawPill(c, "▶ " + duration, pad, base, false);
      if (views != null) drawPill(c, "◉ " + views, w - pad, base, true);
      if (isPinned) {
        pill.set(w - Screen.dp(26f), Screen.dp(4f), w - Screen.dp(4f), Screen.dp(26f));
        c.drawRoundRect(pill, Screen.dp(11f), Screen.dp(11f), shade);
        android.graphics.drawable.Drawable pin = org.thunderdog.challegram.tool.Drawables.get(R.drawable.deproko_baseline_pin_24);
        if (pin != null) {
          pin.setColorFilter(new android.graphics.PorterDuffColorFilter(0xffffffff, android.graphics.PorterDuff.Mode.SRC_IN));
          int s = Screen.dp(16f), cx = (int) pill.centerX(), cy = (int) pill.centerY();
          pin.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2);
          pin.draw(c);
        }
      }
    }

    private void drawPill (Canvas c, String s, float x, float baseline, boolean alignRight) {
      float tw = text.measureText(s), padX = Screen.dp(6f);
      float left = alignRight ? x - tw - padX * 2 : x;
      pill.set(left, baseline - Screen.dp(14f), left + tw + padX * 2, baseline + Screen.dp(5f));
      c.drawRoundRect(pill, Screen.dp(9f), Screen.dp(9f), shade);
      c.drawText(s, left + padX, baseline, text);
    }
  }

  private static @Nullable TdApi.File thumbFile (TdApi.Story story) {
    TdApi.StoryContent content = story.content;
    if (content instanceof TdApi.StoryContentPhoto) {
      TdApi.Photo photo = ((TdApi.StoryContentPhoto) content).photo;
      if (photo == null || photo.sizes == null || photo.sizes.length == 0) return null;
      TdApi.PhotoSize best = null;
      for (TdApi.PhotoSize size : photo.sizes) {
        if (best == null || (Math.min(size.width, size.height) >= 320 && size.width * size.height < best.width * best.height) || Math.min(best.width, best.height) < 320 && size.width > best.width) best = size;
      }
      return best != null ? best.photo : null;
    }
    if (content instanceof TdApi.StoryContentVideo) {
      TdApi.StoryVideo video = ((TdApi.StoryContentVideo) content).video;
      return video != null && video.thumbnail != null ? video.thumbnail.file : null;
    }
    return null;
  }

  private void loadThumb (Tile tile, TdApi.Story story) {
    TdApi.Minithumbnail mini = Tgx101Stories.minithumbnail(story.content);
    if (mini != null && mini.data != null) {
      tile.setImageBitmap(BitmapFactory.decodeByteArray(mini.data, 0, mini.data.length));
    }
    TdApi.File file = thumbFile(story);
    if (file == null) return;
    final int storyId = story.id;
    tdlib.send(new TdApi.DownloadFile(file.id, 16, 0, 0, true), (f, error) -> {
      if (f == null || !f.local.isDownloadingCompleted) return;
      // (audit 2026-12-13): decoded on a background thread, not on TDLib's — that one also carries every chat's updates
      final String path = f.local.path;
      org.thunderdog.challegram.core.Background.instance().post(() -> {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 2;
        Bitmap b;
        try {
          b = BitmapFactory.decodeFile(path, o);
        } catch (Throwable t) {
          return;
        }
        if (b == null) return;
        UI.post(() -> {
          if (tile.storyId == storyId) tile.setImageBitmap(b);
        });
      });
    });
  }
}

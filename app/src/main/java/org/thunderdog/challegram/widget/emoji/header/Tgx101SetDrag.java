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
package org.thunderdog.challegram.widget.emoji.header;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.data.TGStickerSetInfo;

/**
 * TGx101 (user 2026-12-04 «наборы смайлов, стикеров по удержанию надо дать возможность перемещать», then «пусть окно
 * вылазит, но возле иконки набора появляются стрелочки; когда начинаешь передвигать — окно скрывается»): a held set in
 * the strip over the emoji / stickers panel opens its menu as before and shows ‹ › by its icon; the first move of the
 * finger closes the menu and the set follows the finger to its new place. The new order goes to Telegram
 */
public final class Tgx101SetDrag {
  public interface Host {
    /** the set at this adapter position, or null where there's no movable set (sections, recents, not installed) */
    @Nullable TGStickerSetInfo setAt (int adapterPosition);
    /** moves the data and tells the adapter */
    void move (int fromPosition, int toPosition);
    /** done moving: the installed sets in the strip's new order */
    void onReordered (long[] installedSetIds);
    long[] installedSetIds ();
  }

  private final Host host;
  private final ItemTouchHelper helper;
  private boolean moved;
  private @Nullable Runnable onMoveStart;
  private final android.graphics.Paint arrowPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  private final android.graphics.Path arrowPath = new android.graphics.Path();
  private @Nullable RecyclerView.ViewHolder dragging;

  public Tgx101SetDrag (RecyclerView recyclerView, Host host) {
    this.host = host;
    this.helper = new ItemTouchHelper(new ItemTouchHelper.Callback() {
      @Override
      public int getMovementFlags (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        TGStickerSetInfo info = host.setAt(viewHolder.getBindingAdapterPosition());
        return info != null ? makeMovementFlags(ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, 0) : 0;
      }

      @Override
      public boolean onMove (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) {
        int a = from.getBindingAdapterPosition(), b = to.getBindingAdapterPosition();
        if (a == RecyclerView.NO_POSITION || b == RecyclerView.NO_POSITION || host.setAt(b) == null) return false;
        host.move(a, b);
        moved = true;
        return true;
      }

      @Override
      public void onChildDraw (@NonNull android.graphics.Canvas c, @NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
        if (actionState != ItemTouchHelper.ACTION_STATE_DRAG || !isCurrentlyActive || viewHolder != dragging) return;
        if (Math.abs(dX) > org.thunderdog.challegram.tool.Screen.dp(8f) && onMoveStart != null) { // the finger went (not a tremble): the menu goes
          Runnable r = onMoveStart;
          onMoveStart = null;
          r.run();
        }
        // ‹ › by the held icon: it can be moved
        View v = viewHolder.itemView;
        float cx = v.getLeft() + dX + v.getWidth() / 2f, cy = v.getTop() + dY + v.getHeight() / 2f;
        float half = v.getWidth() * 1.15f / 2f;
        float s = org.thunderdog.challegram.tool.Screen.dp(3.5f);
        arrowPaint.setStyle(android.graphics.Paint.Style.STROKE);
        arrowPaint.setStrokeWidth(org.thunderdog.challegram.tool.Screen.dp(2f));
        arrowPaint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        arrowPaint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        arrowPaint.setColor(org.thunderdog.challegram.theme.Theme.getColor(org.thunderdog.challegram.theme.ColorId.iconActive));
        arrowPath.reset();
        float lx = cx - half - org.thunderdog.challegram.tool.Screen.dp(2f), rx = cx + half + org.thunderdog.challegram.tool.Screen.dp(2f);
        arrowPath.moveTo(lx, cy - s); arrowPath.lineTo(lx - s, cy); arrowPath.lineTo(lx, cy + s);
        arrowPath.moveTo(rx, cy - s); arrowPath.lineTo(rx + s, cy); arrowPath.lineTo(rx, cy + s);
        c.drawPath(arrowPath, arrowPaint);
      }

      @Override
      public void onSwiped (@NonNull RecyclerView.ViewHolder viewHolder, int direction) { }

      @Override
      public boolean isLongPressDragEnabled () {
        return false; // started by the long click, which knows what to do without a move
      }

      @Override
      public void onSelectedChanged (@Nullable RecyclerView.ViewHolder viewHolder, int actionState) {
        super.onSelectedChanged(viewHolder, actionState);
        if (viewHolder != null && actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
          viewHolder.itemView.animate().scaleX(1.15f).scaleY(1.15f).setDuration(150).start();
          org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK); // the only one: the icon's own long-press buzz is off
        }
      }

      @Override
      public void clearView (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        viewHolder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
        finish();
      }
    });
    helper.attachToRecyclerView(recyclerView);
    this.recyclerView = recyclerView;
  }

  private final RecyclerView recyclerView;

  /** from a long click on a set: starts the drag (the menu is opened by the caller); {@code onMoveStart} — the finger went */
  public boolean start (View itemView, @Nullable Runnable onMoveStart) {
    RecyclerView.ViewHolder holder = recyclerView.findContainingViewHolder(itemView);
    if (holder == null || host.setAt(holder.getBindingAdapterPosition()) == null) return false;
    this.moved = false;
    this.onMoveStart = onMoveStart;
    this.dragging = holder;
    helper.startDrag(holder);
    return true;
  }

  private void finish () {
    if (dragging == null) return;
    dragging = null;
    onMoveStart = null;
    if (moved) {
      moved = false;
      org.thunderdog.challegram.Tgx101Diag.mark("sets: reordered by a drag in the panel's strip");
      host.onReordered(host.installedSetIds());
    }
  }
}

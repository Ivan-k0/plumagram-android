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
 * File created on 10/06/2017
 */
package org.thunderdog.challegram.voip.gui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

public class BetterRatingView extends View {
  private Drawable filledStar, hollowStar;
  private Paint paint=new Paint();
  private final Paint tgx101StarPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private int tgx101StarColor;

  private Paint tgx101StarPaint () {
    int color = Theme.getColor(org.thunderdog.challegram.theme.ColorId.fillingPositive);
    if (color != tgx101StarColor || tgx101StarPaint.getColorFilter() == null) {
      tgx101StarColor = color;
      tgx101StarPaint.setColorFilter(new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN));
    }
    return tgx101StarPaint;
  }
  private int numStars=5;
  private int selectedRating=0;
  private OnRatingChangeListener listener;

  public BetterRatingView(Context context){
    super(context);
    filledStar = Drawables.get(R.drawable.baseline_star_24);
    hollowStar = Drawables.get(R.drawable.baseline_star_border_24);
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec){
    setMeasuredDimension(numStars * Screen.dp(32f)+(numStars-1) * Screen.dp(16), Screen.dp(32));
  }

  @Override
  protected void onDraw(Canvas c){
    for(int i=0;i<numStars;i++){
      paint.setColor(Theme.iconColor());
      // TGx101 (crash 2026-12-08, OSCAL Tiger 12, 0.3.400: «IllegalArgumentException: 12» in onDraw): PorterDuffPaint.get knows only
      // its own list of colours and fillingPositive (12) isn't one — a chosen star crashed the app; it gets its own tinted paint
      Drawables.draw(c, i<selectedRating ? filledStar : hollowStar, i*Screen.dp(32+16), 0, i<selectedRating ? tgx101StarPaint() : Paints.getIconGrayPorterDuffPaint());
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event){
    float offset=Screen.dp(-8);
    for(int i=0;i<numStars;i++){
      if(event.getX()>offset && event.getX()<offset+Screen.dp(32+16)){
        if(selectedRating!=i+1){
          selectedRating=i+1;
          if(listener!=null)
            listener.onRatingChanged(selectedRating);
          invalidate();
          break;
        }
      }
      offset+=Screen.dp(32+16);
    }
    return true;
  }

  public int getRating(){
    return selectedRating;
  }

  public void setOnRatingChangeListener(OnRatingChangeListener l){
    listener=l;
  }

  public interface OnRatingChangeListener{
    void onRatingChanged(int newRating);
  }
}

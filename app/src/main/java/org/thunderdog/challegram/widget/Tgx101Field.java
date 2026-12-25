package org.thunderdog.challegram.widget;

import android.content.Context;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

/** TGx101: the system's text field, typed in where it stands on a phone on its side too, see {@link org.thunderdog.challegram.v.EditText#tgx101InPlace} */
public class Tgx101Field extends android.widget.EditText {
  public Tgx101Field (Context context) {
    super(context);
  }

  @Override
  public InputConnection onCreateInputConnection (EditorInfo outAttrs) {
    return org.thunderdog.challegram.v.EditText.tgx101InPlace(super.onCreateInputConnection(outAttrs), outAttrs);
  }
}

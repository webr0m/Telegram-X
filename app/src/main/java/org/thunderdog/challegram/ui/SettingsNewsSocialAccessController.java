package org.thunderdog.challegram.ui;

import android.content.Context;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Build;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.widget.MaterialEditTextGroup;
import org.thunderdog.challegram.unsorted.NewsSources;
import org.thunderdog.challegram.unsorted.NewsSocialCredentials;
import org.thunderdog.challegram.v.CustomRecyclerView;
import java.util.ArrayList;
import me.vkryl.annotation.MadeByLLM;

/** Optional one-time API configuration; adding each feed only needs its username. */
@MadeByLLM(value = "gpt-6", id = "social-news-sources")
public class SettingsNewsSocialAccessController extends RecyclerViewController<Void> implements View.OnClickListener {
  private SettingsAdapter adapter;
  private long account;
  public SettingsNewsSocialAccessController (Context context, Tdlib tdlib) { super(context, tdlib); addDisallowScreenshotReason(() -> true); }
  @Override public int getId () { return R.id.controller_tgxNewsSocialAccess; }
  @Override public CharSequence getName () { return Lang.getString(R.string.TgxNewsSocialAccess); }
  @Override protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    account = tdlib.myUserId();
    adapter = new SettingsAdapter(this) {
      @Override protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (item.getData() instanceof String) {
          view.setData(Lang.getString(NewsSocialCredentials.get(account, (String) item.getData()).isEmpty() ? R.string.TgxNewsAccessMissing : R.string.TgxNewsAccessConfigured));
        }
      }
    };
    recyclerView.setAdapter(adapter); render();
  }
  private void render () {
    ArrayList<ListItem> rows = new ArrayList<>();
    rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxNewsAccessHint));
    if (Build.VERSION.SDK_INT < 23) { rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxNewsAccessSession)); }
    rows.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgxNewsAccessField, R.drawable.baseline_public_24, R.string.TgxNewsServiceUrl).setData("service_url"));
    rows.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgxNewsAccessField, 0, R.string.TgxNewsServiceKey).setData("service_token"));
    rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxNewsDirectAccessHint));
    for (String type : new String[]{NewsSources.X, NewsSources.FACEBOOK, NewsSources.INSTAGRAM}) {
      rows.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgxNewsAccessField, R.drawable.baseline_settings_24, NewsSources.platform(type)).setData(type));
    }
    rows.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgxNewsAccessField, 0, R.string.TgxNewsInstagramId).setData("instagram_id"));
    rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAccessHelp, R.drawable.baseline_public_24, R.string.TgxNewsAccessHelp));
    rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAccessClear, 0, R.string.TgxNewsAccessClear));
    adapter.setItems(rows, false);
  }
  @Override public void onClick (View view) {
    if (isDestroyed() || account == 0 || account != tdlib.myUserId()) { return; }
    if (view.getId() == R.id.btn_tgxNewsAccessClear) {
      try { NewsSocialCredentials.clear(account); render(); }
      catch (Exception ignored) { UI.showToast(R.string.TgxNewsAccessSaveFailed, Toast.LENGTH_LONG); }
    } else if (view.getId() == R.id.btn_tgxNewsAccessHelp) {
      showOptions(Lang.getString(R.string.TgxNewsAccessHelp), new int[]{4, 1, 2, 3}, new String[]{Lang.getString(R.string.TgxNewsOwnService), "X", "Facebook", "Instagram"}, null, null, (v, action) -> {
        if (action == 4) { openAlert(R.string.TgxNewsOwnService, Lang.getString(R.string.TgxNewsServiceSetup)); return true; }
        String url = action == 1 ? "https://docs.x.com/x-api/getting-started/getting-access" : action == 2 ? "https://developers.facebook.com/docs/features-reference/page-public-content-access/" : "https://developers.facebook.com/docs/instagram-platform/instagram-api-with-facebook-login/business-discovery/";
        tdlib.ui().openUrl(this, url, null); return true;
      });
    } else if (view.getId() == R.id.btn_tgxNewsAccessField && view.getTag() instanceof ListItem) {
      String field = (String) ((ListItem) view.getTag()).getData();
      boolean id = "instagram_id".equals(field);
      boolean serviceUrl = "service_url".equals(field), serviceKey = "service_token".equals(field);
      MaterialEditTextGroup input = new MaterialEditTextGroup(context(), tdlib);
      input.setHint(Lang.getString(serviceUrl ? R.string.TgxNewsServiceUrlHint : serviceKey ? R.string.TgxNewsServiceKeyHint : id ? R.string.TgxNewsInstagramIdHint : R.string.TgxNewsAccessTokenHint));
      input.getEditText().setInputType(id ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT | (serviceUrl ? InputType.TYPE_TEXT_VARIATION_URI : InputType.TYPE_TEXT_VARIATION_PASSWORD) | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
      if (serviceUrl) { input.setText(NewsSocialCredentials.get(account, field)); }
      input.getEditText().setLongClickable(true);
      AlertDialog dialog = showAlert(new AlertDialog.Builder(context(), Theme.dialogTheme())
        .setTitle(Lang.getString(serviceUrl ? R.string.TgxNewsServiceUrl : serviceKey ? R.string.TgxNewsServiceKey : id ? R.string.TgxNewsInstagramId : R.string.TgxNewsAccessTokenHint))
        .setView(input).setPositiveButton(Lang.getString(R.string.Done), null)
        .setNegativeButton(Lang.getString(R.string.Cancel), null));
      if (dialog == null) { return; }
      if (dialog.getWindow() != null) { dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); }
      dialog.setOnDismissListener(ignored -> input.getEditText().setText(""));
      dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(button -> {
        if (isDestroyed() || account != tdlib.myUserId()) { dialog.dismiss(); return; }
        try { NewsSocialCredentials.set(account, field, input.getText().toString()); render(); dialog.dismiss(); }
        catch (Exception ignored) { input.setInErrorState(true); UI.showToast(R.string.TgxNewsAccessSaveFailed, Toast.LENGTH_LONG); }
      });
    }
  }
}

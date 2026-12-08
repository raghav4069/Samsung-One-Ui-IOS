package com.raghav.oneui95;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Frosted app drawer: search, categories, favourites, recents. Slides up from the bottom. */
final class DrawerView extends FrameLayout {
    private final Palette p;
    private final AppRepository repo;
    private final AppHost host;
    private final Runnable onState;
    private final View scrim;
    private final LinearLayout sheet;
    private final EditText search;
    private final LinearLayout chips;
    private final GridView grid;
    private final TextView empty;
    private final Adapter adapter = new Adapter();
    private final List<AppEntry> shown = new ArrayList<>();
    private String cat = "All";
    private boolean open;
    private int insetBottom;

    DrawerView(Context c, Palette palette, AppRepository repo, AppHost host, Runnable onState) {
        super(c);
        this.p = palette;
        this.repo = repo;
        this.host = host;
        this.onState = onState;
        setVisibility(GONE);

        scrim = new View(c);
        scrim.setBackgroundColor(p.scrim);
        scrim.setOnClickListener(v -> close());
        addView(scrim, new LayoutParams(-1, -1));

        sheet = new LinearLayout(c);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(p.glassCorners(32, 32, 0, 0));
        sheet.setClickable(true);
        addView(sheet, new LayoutParams(-1, -1));

        // drag handle (tap or swipe down to close)
        FrameLayout handleBox = new FrameLayout(c);
        View bar = new View(c);
        bar.setBackground(p.fill(p.dark ? 0x66FFFFFF : 0x40000000, 3));
        handleBox.addView(bar, new LayoutParams(p.dp(40), p.dp(5), Gravity.CENTER));
        handleBox.setOnTouchListener(new SwipeCloser(c, true));
        sheet.addView(handleBox, new LinearLayout.LayoutParams(-1, p.dp(30)));

        // search field
        search = new EditText(c);
        search.setHint("Search apps");
        search.setHintTextColor(p.text2);
        search.setTextColor(p.text);
        search.setTextSize(16);
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setBackground(p.fill(p.chip, 24));
        search.setPadding(p.dp(18), 0, p.dp(18), 0);
        search.setCompoundDrawablePadding(p.dp(10));
        search.setCompoundDrawablesWithIntrinsicBounds(tinted(R.drawable.ic_search), null, null, null);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, p.dp(48));
        sp.setMargins(p.dp(18), 0, p.dp(18), p.dp(10));
        sheet.addView(search, sp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) { refilter(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        search.setOnEditorActionListener((v, id, ev) -> {
            if (shown.size() >= 1) host.launch(shown.get(0), search);
            return true;
        });

        // category chips
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        chips = new LinearLayout(c);
        chips.setPadding(p.dp(14), 0, p.dp(14), 0);
        hs.addView(chips);
        sheet.addView(hs, new LinearLayout.LayoutParams(-1, p.dp(40)));

        // grid
        FrameLayout gridBox = new FrameLayout(c);
        grid = new GridView(c);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(p.dp(6));
        grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        grid.setHorizontalScrollBarEnabled(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setClipToPadding(false);
        grid.setPadding(p.dp(10), p.dp(10), p.dp(10), p.dp(24));
        grid.setAdapter(adapter);
        grid.setOnTouchListener(new SwipeCloser(c, false));
        gridBox.addView(grid, new LayoutParams(-1, -1));
        empty = Ui.text(c, "No apps found", 15, p.text2, false);
        empty.setGravity(Gravity.CENTER);
        gridBox.addView(empty, new LayoutParams(-1, -1));
        sheet.addView(gridBox, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    private android.graphics.drawable.Drawable tinted(int res) {
        android.graphics.drawable.Drawable d = getContext().getDrawable(res).mutate();
        d.setTint(p.text2);
        d.setBounds(0, 0, p.dp(20), p.dp(20));
        return d;
    }

    void setInsets(int top, int bottom) {
        insetBottom = bottom;
        LayoutParams lp = (LayoutParams) sheet.getLayoutParams();
        lp.topMargin = top + p.dp(14);
        sheet.setLayoutParams(lp);
        grid.setPadding(p.dp(10), p.dp(10), p.dp(10), bottom + p.dp(24));
    }

    boolean isOpen() { return open; }

    /** Called when the installed-app list changed. */
    void onAppsChanged() { buildChips(); refilter(); }

    void open(boolean focusSearch) {
        if (open) return;
        open = true;
        cat = "All";
        search.setText("");
        buildChips();
        refilter();
        setVisibility(VISIBLE);
        int h = getHeight() > 0 ? getHeight() : getResources().getDisplayMetrics().heightPixels;
        sheet.setTranslationY(h);
        scrim.setAlpha(0f);
        sheet.animate().translationY(0).setDuration(330).setInterpolator(new DecelerateInterpolator(1.8f)).start();
        scrim.animate().alpha(1f).setDuration(260).start();
        if (focusSearch) {
            postDelayed(() -> {
                search.requestFocus();
                InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(search, 0);
            }, 280);
        }
        onState.run();
    }

    void close() {
        if (!open) return;
        open = false;
        hideKeyboard();
        int h = getHeight() > 0 ? getHeight() : getResources().getDisplayMetrics().heightPixels;
        sheet.animate().translationY(h).setDuration(240).setInterpolator(new DecelerateInterpolator()).start();
        scrim.animate().alpha(0f).setDuration(220).withEndAction(() -> { if (!open) setVisibility(GONE); }).start();
        onState.run();
    }

    /** Back button: first clear search, then close. */
    void back() {
        if (search.length() > 0) search.setText("");
        else close();
    }

    private void hideKeyboard() {
        search.clearFocus();
        InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private void buildChips() {
        chips.removeAllViews();
        List<String> names = new ArrayList<>();
        names.add("All");
        if (!repo.favourites().isEmpty()) names.add("Favourites");
        if (!repo.recents().isEmpty()) names.add("Recent");
        for (String c : AppRepository.CATEGORIES) {
            for (AppEntry e : repo.all()) if (e.category.equals(c)) { names.add(c); break; }
        }
        if (!names.contains(cat)) cat = "All";
        for (String n : names) {
            TextView t = Ui.text(getContext(), n, 13.5f, n.equals(cat) ? p.onAccent : p.text, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(p.dp(16), 0, p.dp(16), 0);
            t.setBackground(n.equals(cat) ? p.accentFill(18) : p.fill(p.chip, 18));
            Ui.press(t);
            t.setOnClickListener(v -> { cat = n; buildChips(); refilter(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, p.dp(34));
            lp.setMargins(p.dp(4), p.dp(3), p.dp(4), p.dp(3));
            chips.addView(t, lp);
        }
    }

    private void refilter() {
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<AppEntry> base;
        if (cat.equals("Favourites")) base = repo.favourites();
        else if (cat.equals("Recent")) base = repo.recents();
        else {
            base = new ArrayList<>();
            for (AppEntry e : repo.all()) if (cat.equals("All") || e.category.equals(cat)) base.add(e);
        }
        shown.clear();
        if (q.isEmpty()) shown.addAll(base);
        else {
            List<AppEntry> starts = new ArrayList<>(), contains = new ArrayList<>();
            for (AppEntry e : repo.all()) { // searching always looks through every app
                String l = e.label.toLowerCase(Locale.ROOT);
                if (l.startsWith(q)) starts.add(e);
                else if (l.contains(q) || e.pkg.toLowerCase(Locale.ROOT).contains(q)) contains.add(e);
            }
            shown.addAll(starts);
            shown.addAll(contains);
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(shown.isEmpty() ? VISIBLE : GONE);
        empty.setText(!repo.isLoaded() ? "Loading apps…" : "No apps found");
    }

    private final class Adapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup parent) {
            AppCell cell = (AppCell) v;
            if (cell == null) cell = new AppCell(getContext(), host, 54, true, p.text, false);
            cell.bind(shown.get(i));
            return cell;
        }
    }

    /** Swipe down to dismiss, either from the handle or when the grid is already at the top. */
    private final class SwipeCloser implements OnTouchListener {
        private final float threshold;
        private final boolean handle;
        private float downY;
        private boolean fired, tracking;

        SwipeCloser(Context c, boolean handle) {
            this.handle = handle;
            this.threshold = Ui.dp(c, handle ? 36 : 110);
        }

        @Override public boolean onTouch(View v, MotionEvent ev) {
            int a = ev.getActionMasked();
            // A GridView only sees the gesture's DOWN when no cell consumed it, so start tracking on first sight.
            if (!tracking && a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL) {
                tracking = true;
                downY = ev.getRawY();
                fired = false;
            }
            switch (a) {
                case MotionEvent.ACTION_MOVE:
                    if (!fired && ev.getRawY() - downY > threshold && (handle || !grid.canScrollVertically(-1))) {
                        fired = true;
                        close();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    if (handle && !fired && Math.abs(ev.getRawY() - downY) < Ui.dp(getContext(), 8)) close();
                    tracking = false;
                    break;
                case MotionEvent.ACTION_CANCEL:
                    tracking = false;
                    break;
            }
            return handle;
        }
    }
}

package com.sheltersync.app;

// Source acknowledgement: Initial app scaffold and local sign-in layout assisted by ChatGPT (OpenAI).

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private int RED;
    private int RED_DARK;
    private int INK;
    private int MUTED;
    private int PAPER;
    private int LINE;
    private int GREEN;
    private int AMBER;
    private int BLUE;

    private ShelterSyncDb database;
    private WeatherClient weatherClient;
    private FrameLayout screenContainer;
    private BottomNavigationView bottomNavigation;
    private MaterialButton languageButton;
    private MaterialButton easyReadButton;
    private SharedPreferences preferences;
    private boolean sinhala;
    private boolean easyRead;
    private boolean mapScreenOpen;
    private static final String ACCOUNT_EMAIL_KEY = "account_email";
    private static final String CREATE_ACCOUNT_STATE = "create_account";
    private final ExecutorService accountWorker = Executors.newSingleThreadExecutor();
    private LocalAccounts accounts;
    private String accountEmail;
    private boolean creatingAccount;
    private int mapReturnTab = R.id.nav_home;

    private final List<Shelter> shelters = new ArrayList<>();
    private final List<Shelter> localShelters = new ArrayList<>();

    private void applyPalette() {
        RED = getColor(R.color.shelter_red);
        RED_DARK = getColor(R.color.shelter_red_dark);
        INK = getColor(R.color.ink);
        MUTED = getColor(R.color.muted);
        PAPER = getColor(R.color.warm_white);
        LINE = getColor(R.color.line);
        GREEN = getColor(R.color.green);
        AMBER = getColor(R.color.amber);
        BLUE = getColor(R.color.blue);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        applyPalette();
        database = new ShelterSyncDb(this);
        weatherClient = new WeatherClient();
        preferences = getSharedPreferences("shelter_sync_settings", MODE_PRIVATE);
        sinhala = preferences.getBoolean("sinhala", false);
        easyRead = preferences.getBoolean("easy_read", false);
        seedDemoShelters();
        localShelters.addAll(database.getLocalShelters());
        accounts = new LocalAccounts(this);
        accountEmail = preferences.getString(ACCOUNT_EMAIL_KEY, "");
        creatingAccount = savedInstanceState != null
                && savedInstanceState.getBoolean(CREATE_ACCOUNT_STATE);
        if (accountEmail.isEmpty()) {
            showLoginScreen("");
        } else {
            buildApplicationShell();
        }
    }

    private void showLoginScreen(String previousEmail) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);
        LinearLayout page = newPage();
        page.setFocusableInTouchMode(true);

        LinearLayout banner = horizontal(Gravity.CENTER_VERTICAL);
        banner.setPadding(dp(20), dp(22), dp(20), dp(22));
        GradientDrawable bannerBackground = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{RED_DARK, RED});
        bannerBackground.setCornerRadius(dp(20));
        banner.setBackground(bannerBackground);
        ImageView mark = iconImage(R.drawable.ic_shelter, Color.WHITE, 40);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        banner.addView(mark, new LinearLayout.LayoutParams(dp(46), dp(46)));
        TextView brand = makeText("Shelter Sync", 24, Color.WHITE, true);
        LinearLayout.LayoutParams brandLayout = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        brandLayout.setMarginStart(dp(14));
        banner.addView(brand, brandLayout);
        page.addView(banner, matchWrap());
        addSpace(page, 16);

        MaterialCardView card = card();
        LinearLayout form = vertical(0);
        boolean register = creatingAccount;
        String actionLabel = register ? "Create account" : "Sign in";
        form.addView(makeText(actionLabel, 23, INK, true), matchWrap());
        addSpace(form, 12);
        EditText name = register ? addInputField(form, "Your name", "Full name",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, true) : null;
        EditText email = addInputField(form, "Email address", "you@example.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, true);
        email.setText(previousEmail);
        int passwordType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        EditText password = addInputField(form, "Password", register ? "At least 6 characters" : "",
                passwordType, true);
        EditText confirmation = register ? addInputField(form, "Confirm password", "",
                passwordType, true) : null;
        EditText lastField = register ? confirmation : password;
        lastField.setImeOptions(EditorInfo.IME_ACTION_DONE);

        TextView feedback = makeText("", 13, RED_DARK, false);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        feedback.setVisibility(View.GONE);
        form.addView(feedback, matchWrap());
        addSpace(form, 14);
        MaterialButton submit = primaryButton(actionLabel);
        form.addView(submit, matchWrap());
        addSpace(form, 8);
        MaterialButton switchMode = secondaryButton(
                register ? "Back to sign in" : "Create an account", R.drawable.ic_person);
        form.addView(switchMode, matchWrap());
        card.addView(form);
        page.addView(card, matchWrap());
        addSpace(page, 12);
        page.addView(makeText("Accounts are stored on this device.", 12, MUTED, false));

        switchMode.setOnClickListener(v -> {
            creatingAccount = !register;
            showLoginScreen(value(email));
        });
        submit.setOnClickListener(v -> {
            feedback.setVisibility(View.GONE);
            String fullName = name == null ? "" : value(name);
            String address = LocalAccounts.normalizeEmail(value(email));
            String secret = password.getText().toString();
            if (register && fullName.isEmpty()) {
                showFieldError(name, "Enter your name");
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
                showFieldError(email, "Enter a valid email address");
                return;
            }
            if (secret.isEmpty() || (register && secret.length() < 6)) {
                showFieldError(password, register ? "At least 6 characters" : "Enter your password");
                return;
            }
            if (register && !secret.equals(confirmation.getText().toString())) {
                showFieldError(confirmation, "Passwords must match");
                return;
            }
            submit.setEnabled(false);
            switchMode.setEnabled(false);
            submit.setText(tr(register ? "Creating account…" : "Signing in…"));
            accountWorker.execute(() -> {
                String error = null;
                try {
                    boolean success = register ? accounts.register(fullName, address, secret)
                            : accounts.authenticate(address, secret);
                    if (!success) {
                        error = register ? "This email is already registered."
                                : "Incorrect email or password.";
                    }
                } catch (java.security.GeneralSecurityException | android.database.sqlite.SQLiteException exception) {
                    error = "Could not access your account. Try again.";
                }
                String message = error;
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing()) return;
                    submit.setEnabled(true);
                    switchMode.setEnabled(true);
                    submit.setText(tr(actionLabel));
                    if (message != null) {
                        feedback.setText(tr(message));
                        feedback.setVisibility(View.VISIBLE);
                        return;
                    }
                    accountEmail = address;
                    preferences.edit().putString(ACCOUNT_EMAIL_KEY, address).apply();
                    creatingAccount = false;
                    android.view.inputmethod.InputMethodManager keyboard =
                            getSystemService(android.view.inputmethod.InputMethodManager.class);
                    if (keyboard != null) keyboard.hideSoftInputFromWindow(submit.getWindowToken(), 0);
                    buildApplicationShell();
                });
            });
        });
        lastField.setOnEditorActionListener((view, action, event) ->
                action == EditorInfo.IME_ACTION_DONE && submit.isEnabled() && submit.performClick());
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        page.requestFocus();
    }

    private void showFieldError(EditText field, String message) {
        field.setError(tr(message));
        field.requestFocus();
    }

    private boolean isValidContactNumber(String phone) {
        if (!Pattern.matches("[+0-9()\\-\\s]{7,25}", phone)) return false;
        int digits = phone.replaceAll("[^0-9]", "").length();
        return digits >= 7 && digits <= 15;
    }

    private void buildApplicationShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PAPER);

        root.addView(createTopBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));

        screenContainer = new FrameLayout(this);
        screenContainer.setId(View.generateViewId());
        root.addView(screenContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        bottomNavigation = new BottomNavigationView(this);
        bottomNavigation.inflateMenu(R.menu.bottom_nav);
        bottomNavigation.setLabelVisibilityMode(BottomNavigationView.LABEL_VISIBILITY_LABELED);
        bottomNavigation.setItemHorizontalTranslationEnabled(false);
        bottomNavigation.setItemActiveIndicatorEnabled(false);
        bottomNavigation.setBackgroundColor(Color.WHITE);
        bottomNavigation.setElevation(dp(2));
        int[][] navigationStates = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        bottomNavigation.setItemIconTintList(new ColorStateList(
                navigationStates, new int[]{RED, MUTED}));
        bottomNavigation.setItemTextColor(new ColorStateList(
                navigationStates, new int[]{RED, MUTED}));
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) showHome();
            else if (id == R.id.nav_shelters) showShelters();
            else if (id == R.id.nav_requests) showRequests();
            else if (id == R.id.nav_reports) showReports();
            else return false;
            return true;
        });
        root.addView(bottomNavigation, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        setContentView(root);
        updateNavigationLabels();
        bottomNavigation.setSelectedItemId(R.id.nav_home);
        if (screenContainer.getChildCount() == 0) showHome();
    }

    private View createTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(6), dp(12), dp(6));
        bar.setBackgroundColor(Color.WHITE);

        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_shelter);
        mark.setImageTintList(ColorStateList.valueOf(RED));
        mark.setContentDescription("Shelter Sync");
        bar.addView(mark, new LinearLayout.LayoutParams(dp(30), dp(30)));

        TextView name = makeText("Shelter Sync", 18, INK, true);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        nameParams.leftMargin = dp(9);
        bar.addView(name, nameParams);

        languageButton = new MaterialButton(this);
        languageButton.setText(sinhala ? "EN" : "සිං");
        languageButton.setTextSize(12);
        languageButton.setAllCaps(false);
        languageButton.setMinWidth(dp(48));
        languageButton.setMinHeight(dp(48));
        languageButton.setInsetTop(0);
        languageButton.setInsetBottom(0);
        languageButton.setIconResource(R.drawable.ic_translate);
        languageButton.setIconTint(ColorStateList.valueOf(RED));
        languageButton.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.red_soft)));
        languageButton.setTextColor(RED_DARK);
        languageButton.setContentDescription(tr("Change app language"));
        languageButton.setOnClickListener(v -> {
            sinhala = !sinhala;
            preferences.edit().putBoolean("sinhala", sinhala).apply();
            updateNavigationLabels();
            refreshCurrentScreen();
        });
        bar.addView(languageButton);

        easyReadButton = new MaterialButton(this);
        easyReadButton.setText("Aa");
        easyReadButton.setTextSize(13);
        easyReadButton.setAllCaps(false);
        easyReadButton.setMinWidth(dp(44));
        easyReadButton.setMinHeight(dp(48));
        easyReadButton.setInsetTop(0);
        easyReadButton.setInsetBottom(0);
        easyReadButton.setIconResource(R.drawable.ic_accessibility);
        easyReadButton.setIconTint(ColorStateList.valueOf(INK));
        easyReadButton.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.neutral_soft)));
        easyReadButton.setTextColor(INK);
        easyReadButton.setContentDescription(tr("Toggle larger text and controls"));
        easyReadButton.setOnClickListener(v -> {
            easyRead = !easyRead;
            preferences.edit().putBoolean("easy_read", easyRead).apply();
            refreshCurrentScreen();
            showToast(easyRead ? "Easy Read enabled" : "Easy Read disabled");
        });
        LinearLayout.LayoutParams easyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        easyParams.leftMargin = dp(5);
        bar.addView(easyReadButton, easyParams);
        return bar;
    }

    private String tr(String value) {
        return AppText.translate(value, sinhala);
    }

    private float textScale() {
        return easyRead ? 1.22f : 1f;
    }

    private void updateNavigationLabels() {
        if (bottomNavigation == null) return;
        bottomNavigation.getMenu().findItem(R.id.nav_home).setTitle(tr("Home"));
        bottomNavigation.getMenu().findItem(R.id.nav_shelters).setTitle(tr("Shelters"));
        bottomNavigation.getMenu().findItem(R.id.nav_requests).setTitle(tr("Requests"));
        bottomNavigation.getMenu().findItem(R.id.nav_reports).setTitle(tr("Reports"));
        if (languageButton != null) {
            languageButton.setText(sinhala ? "EN" : "සිං");
            languageButton.setContentDescription(tr("Change app language"));
        }
        if (easyReadButton != null) easyReadButton.setContentDescription(tr("Toggle larger text and controls"));
    }

    private void refreshCurrentScreen() {
        if (bottomNavigation == null) { showHome(); return; }
        int id = bottomNavigation.getSelectedItemId();
        if (id == R.id.nav_shelters) showShelters();
        else if (id == R.id.nav_requests) showRequests();
        else if (id == R.id.nav_reports) showReports();
        else showHome();
    }

    private void showHome() {
        mapScreenOpen = false;
        LinearLayout page = newPage();
        addPageTitle(page, "How can we help?", "Find a safe place. Get help. Stay informed.");
        LinearLayout accountRow = horizontal(Gravity.CENTER_VERTICAL);
        TextView accountName = makeText("Account", 11, MUTED, false);
        accountRow.addView(accountName, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        accountRow.addView(makeText(accountEmail, 11, MUTED, false));
        MaterialButton signOut = smallTextButton("Sign out", R.drawable.ic_person);
        signOut.setOnClickListener(v -> signOut());
        accountRow.addView(signOut);
        page.addView(accountRow, matchWrap());
        addSpace(page, 8);

        ImageView hero = new ImageView(this);
        hero.setImageResource(R.drawable.emergency_hero);
        hero.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hero.setContentDescription("Shelter Sync emergency support illustration");
        hero.setBackground(makeRounded(Color.WHITE, 18));
        page.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(easyRead ? 145 : 126)));
        addSpace(page, 12);

        MaterialCardView safetyCard = card();
        safetyCard.setCardBackgroundColor(getColor(R.color.red_soft));
        safetyCard.setStrokeWidth(0);
        LinearLayout safetyRow = horizontal(Gravity.CENTER_VERTICAL);
        ImageView alertIcon = iconImage(R.drawable.ic_alert, RED, 30);
        safetyRow.addView(alertIcon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout safetyCopy = vertical(2);
        safetyCopy.setPadding(dp(10), dp(2), dp(2), dp(2));
        safetyCopy.addView(makeText("Emergency help", 14, RED_DARK, true));
        TextView instruction = makeText("Follow official instructions. This app does not contact emergency services.",
                11, INK, false);
        instruction.setLineSpacing(dp(2), 1f);
        safetyCopy.addView(instruction);
        safetyRow.addView(safetyCopy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        safetyCard.addView(safetyRow);
        page.addView(safetyCard, matchWrap());

        addSpace(page, 18);
        LinearLayout weatherHeading = horizontal(Gravity.CENTER_VERTICAL);
        weatherHeading.addView(makeText("Current conditions", 16, INK, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        ImageView refreshWeather = iconImage(R.drawable.ic_refresh, RED, 23);
        refreshWeather.setContentDescription(tr("Refresh weather information"));
        refreshWeather.setClickable(true);
        refreshWeather.setFocusable(true);
        refreshWeather.setPadding(dp(10), dp(10), dp(10), dp(10));
        refreshWeather.setBackground(makeRounded(Color.WHITE, 12));
        refreshWeather.setOnClickListener(v -> showHome());
        weatherHeading.addView(refreshWeather, new LinearLayout.LayoutParams(dp(48), dp(48)));
        page.addView(weatherHeading);
        MaterialCardView weatherCard = card();
        LinearLayout weatherBody = vertical(10);
        LinearLayout weatherTop = horizontal(Gravity.CENTER_VERTICAL);
        weatherTop.addView(iconImage(R.drawable.ic_weather, BLUE, 32),
                new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout weatherText = vertical(1);
        TextView temperature = makeText("--°C", 27, INK, true);
        temperature.setContentDescription("Current temperature");
        TextView condition = makeText("Loading weather…", 13, MUTED, false);
        weatherText.addView(temperature);
        weatherText.addView(condition);
        LinearLayout.LayoutParams weatherTextParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        weatherTextParams.leftMargin = dp(10);
        weatherTop.addView(weatherText, weatherTextParams);
        weatherBody.addView(weatherTop);
        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        weatherBody.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        LinearLayout weatherMeta = horizontal(Gravity.CENTER_VERTICAL);
        TextView wind = makeText("Wind: --", 12, MUTED, false);
        TextView rain = makeText("Rain: --", 12, MUTED, false);
        weatherMeta.addView(wind, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        weatherMeta.addView(rain);
        weatherBody.addView(weatherMeta);
        weatherBody.addView(makeText("Weather for Colombo · Open-Meteo", 10, MUTED, false));
        weatherCard.addView(weatherBody);
        page.addView(weatherCard, matchWrap());

        weatherClient.fetch(new WeatherClient.Callback() {
            @Override public void onSuccess(String temp, String currentCondition, String windText, String rainText) {
                temperature.setText(temp);
                condition.setText(tr(currentCondition));
                wind.setText(sinhala
                        ? "සුළඟ: " + windText.replace(" km/h wind", " km/h වේගය")
                        : windText);
                rain.setText(sinhala
                        ? "වැසි: " + rainText.replace(" mm rain", " mm")
                        : rainText);
            }
            @Override public void onError(String message) {
                condition.setText(tr("Forecast unavailable"));
                wind.setText(tr("Wind: --"));
                rain.setText(tr("Rain: --"));
            }
        });

        addSpace(page, 18);
        addSectionTitle(page, "What do you need?");
        LinearLayout actionsRow1 = horizontal(Gravity.CENTER_VERTICAL);
        actionsRow1.addView(iconActionCard("Find a shelter", R.drawable.ic_shelter, RED,
                () -> bottomNavigation.setSelectedItemId(R.id.nav_shelters)), weighted());
        actionsRow1.addView(iconActionCard("Request evacuation help", R.drawable.ic_help, RED,
                () -> bottomNavigation.setSelectedItemId(R.id.nav_requests)), weightedWithLeftMargin());
        page.addView(actionsRow1, matchWrap());
        addSpace(page, 9);
        LinearLayout actionsRow2 = horizontal(Gravity.CENTER_VERTICAL);
        actionsRow2.addView(iconActionCard("Open shelter map", R.drawable.ic_map, BLUE,
                this::showShelterMap), weighted());
        actionsRow2.addView(iconActionCard("Report a hazard", R.drawable.ic_report, AMBER,
                () -> bottomNavigation.setSelectedItemId(R.id.nav_reports)), weightedWithLeftMargin());
        page.addView(actionsRow2, matchWrap());

        addSpace(page, 18);
        LinearLayout mapHead = horizontal(Gravity.CENTER_VERTICAL);
        mapHead.addView(makeText("Map preview", 16, INK, true), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        MaterialButton mapButton = smallTextButton("Open map", R.drawable.ic_directions);
        mapButton.setOnClickListener(v -> showShelterMap());
        mapHead.addView(mapButton);
        page.addView(mapHead);
        MaterialCardView mapCard = card();
        mapCard.setRadius(dp(16));
        mapCard.setClipToOutline(true);
        LinearLayout mapContent = vertical(4);
        ImageView mapImage = new ImageView(this);
        mapImage.setImageResource(R.drawable.map_preview);
        mapImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mapImage.setContentDescription(tr("Illustrative shelter map preview. Select a shelter for directions."));
        mapContent.addView(mapImage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(easyRead ? 155 : 132)));
        mapContent.addView(makeText("Choose a shelter for directions", 10, MUTED, false));
        mapCard.addView(mapContent);
        mapCard.setOnClickListener(v -> showShelterMap());
        page.addView(mapCard, matchWrap());

        addSpace(page, 18);
        addSectionTitle(page, "Emergency contacts");
        LinearLayout contactRow1 = horizontal(Gravity.CENTER_VERTICAL);
        contactRow1.addView(emergencyTile("Police", "119", R.drawable.ic_phone), weighted());
        contactRow1.addView(emergencyTile("Fire & Rescue", "110", R.drawable.ic_alert), weightedWithLeftMargin());
        page.addView(contactRow1, matchWrap());
        addSpace(page, 8);
        LinearLayout contactRow2 = horizontal(Gravity.CENTER_VERTICAL);
        contactRow2.addView(emergencyTile("Ambulance", "1990", R.drawable.ic_medical), weighted());
        contactRow2.addView(emergencyTile("Disaster Management", "117", R.drawable.ic_help), weightedWithLeftMargin());
        page.addView(contactRow2, matchWrap());

        addSpace(page, 18);
        addSectionTitle(page, "Recent activity");
        addActivityList(page, database.getRecentActivity(3), "Your requests and reports appear here.");
        addSpace(page, 10);
        TextView disclaimer = makeText("Bundled shelters are illustrative; community listings are not verified. Requests, reports and check-ins remain on this device and are not sent to responders.",
                10, MUTED, false);
        disclaimer.setLineSpacing(dp(2), 1f);
        page.addView(disclaimer);
        setScreen(page);
    }

    private void showShelters() {
        mapScreenOpen = false;
        LinearLayout page = newPage();
        addPageTitle(page, "Shelter directory", "Search by name, area or facility");
        MaterialButton addShelterButton = primaryButton("Add a shelter");
        addShelterButton.setOnClickListener(v -> showAddShelterDialog());
        page.addView(addShelterButton, matchWrap());
        addSpace(page, 7);
        MaterialButton mapViewButton = smallTextButton("Open map", R.drawable.ic_map);
        mapViewButton.setOnClickListener(v -> showShelterMap());
        page.addView(mapViewButton, matchWrap());
        addSpace(page, 8);
        EditText search = addInputField(page, "Search shelters", "Search by name, area or facility",
                InputType.TYPE_CLASS_TEXT, true);
        search.setCompoundDrawablePadding(dp(8));
        android.graphics.drawable.Drawable searchIcon = getDrawable(R.drawable.ic_search);
        if (searchIcon != null) {
            searchIcon.setTint(MUTED);
            search.setCompoundDrawablesWithIntrinsicBounds(searchIcon, null, null, null);
        }

        LinearLayout filterHeading = horizontal(Gravity.CENTER_VERTICAL);
        filterHeading.addView(iconImage(R.drawable.ic_filter, MUTED, 19),
                new LinearLayout.LayoutParams(dp(24), dp(24)));
        filterHeading.addView(makeText("Filters", 12, INK, true));
        page.addView(filterHeading);
        ChipGroup filters = new ChipGroup(this);
        filters.setSingleSelection(true);
        filters.setSelectionRequired(true);
        filters.setChipSpacingHorizontal(dp(5));
        filters.setChipSpacingVertical(dp(4));
        String[] labels = {"All", "Available", "Accessible", "Medical"};
        String[] keys = {"all", "available", "accessible", "medical"};
        for (int i = 0; i < labels.length; i++) {
            Chip chip = new Chip(this);
            chip.setText(tr(labels[i]));
            chip.setCheckable(true);
            chip.setTextSize(12);
            chip.setMinHeight(dp(48));
            chip.setChipBackgroundColorResource(android.R.color.white);
            chip.setChipStrokeColor(ColorStateList.valueOf(LINE));
            chip.setChipStrokeWidth(dp(1));
            chip.setTag(keys[i]);
            filters.addView(chip);
            if (i == 0) chip.setChecked(true);
        }
        page.addView(filters);

        TextView count = makeText(allShelters().size() + " locations", 11, MUTED, false);
        count.setPadding(0, dp(7), 0, dp(8));
        page.addView(count);
        RecyclerView recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setNestedScrollingEnabled(false);
        recyclerView.setItemAnimator(null);
        ShelterAdapter adapter = new ShelterAdapter(this, allShelters(), this::openShelterDetails);
        recyclerView.setAdapter(adapter);
        page.addView(recyclerView, matchWrap());
        LinearLayout noResults = vertical(4);
        noResults.setGravity(Gravity.CENTER);
        noResults.setPadding(dp(14), dp(18), dp(14), dp(18));
        ImageView emptyIllustration = new ImageView(this);
        emptyIllustration.setImageResource(R.drawable.empty_shelter);
        emptyIllustration.setScaleType(ImageView.ScaleType.FIT_CENTER);
        emptyIllustration.setContentDescription("Empty shelter search illustration");
        noResults.addView(emptyIllustration, new LinearLayout.LayoutParams(dp(105), dp(76)));
        TextView noResultText = makeText("No shelters match your search.", 12, MUTED, false);
        noResults.addView(noResultText);
        page.addView(noResults, matchWrap());

        final String[] activeFilter = {"all"};
        Runnable[] apply = new Runnable[1];
        apply[0] = () -> {
            String query = search.getText().toString().trim().toLowerCase();
            List<Shelter> filtered = new ArrayList<>();
            for (Shelter shelter : allShelters()) {
                String searchable = (shelter.name + " " + shelter.address + " " + shelter.facilities).toLowerCase();
                boolean matchesText = searchable.contains(query);
                String f = activeFilter[0];
                boolean matchesFilter = "all".equals(f)
                        || ("available".equals(f) && shelter.available > 0)
                        || ("accessible".equals(f) && shelter.facilities.toLowerCase().contains("accessible"))
                        || ("medical".equals(f) && (shelter.facilities.toLowerCase().contains("first aid")
                            || shelter.facilities.toLowerCase().contains("medical")));
                if (matchesText && matchesFilter) filtered.add(shelter);
            }
            adapter.setItems(filtered);
            noResults.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
            recyclerView.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
            count.setText(filtered.size() + (sinhala ? " ස්ථාන" : " locations"));
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { apply[0].run(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        filters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            Chip chosen = group.findViewById(checkedIds.get(0));
            if (chosen != null) {
                activeFilter[0] = String.valueOf(chosen.getTag());
                apply[0].run();
            }
        });

        addSpace(page, 10);
        MaterialCardView info = card();
        LinearLayout infoRow = horizontal(Gravity.CENTER_VERTICAL);
        infoRow.addView(iconImage(R.drawable.ic_alert, AMBER, 23),
                new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView note = makeText("Community-submitted shelters are not verified. Confirm location and availability before travelling. Bundled sample listings are illustrative.",
                10, MUTED, false);
        note.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        noteParams.leftMargin = dp(7);
        infoRow.addView(note, noteParams);
        info.addView(infoRow);
        page.addView(info, matchWrap());
        setScreen(page);
    }

    private List<Shelter> allShelters() {
        List<Shelter> all = new ArrayList<>(shelters);
        all.addAll(localShelters);
        return all;
    }

    private void signOut() {
        preferences.edit().remove(ACCOUNT_EMAIL_KEY).apply();
        String previousEmail = accountEmail;
        accountEmail = "";
        mapScreenOpen = false;
        bottomNavigation = null;
        screenContainer = null;
        showLoginScreen(previousEmail);
    }

    private void showAddShelterDialog() {
        LinearLayout form = vertical(8);
        EditText name = addInputField(form, "Shelter name", "For example, Community Hall",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, true);
        EditText address = addInputField(form, "Shelter address", "Street, area and city",
                InputType.TYPE_CLASS_TEXT, false);
        EditText contact = addInputField(form, "Shelter contact number", "Public enquiry number",
                InputType.TYPE_CLASS_PHONE, true);
        EditText capacity = addInputField(form, "Total capacity", "Number of people",
                InputType.TYPE_CLASS_NUMBER, true);
        EditText available = addInputField(form, "Available spaces", "Number of spaces available",
                InputType.TYPE_CLASS_NUMBER, true);
        EditText facilities = addInputField(form, "Facilities", "Water, accessible entrance, first aid, etc.",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, false);
        facilities.setMinLines(2);
        facilities.setGravity(Gravity.TOP | Gravity.START);
        EditText notes = addInputField(form, "Additional details", "Hours, restrictions or other useful notes",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                false);
        notes.setMinLines(2);
        notes.setGravity(Gravity.TOP | Gravity.START);
        int coordinateInput = InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED;
        EditText latitude = addInputField(form, "Latitude (optional)", "For example, 6.9271",
                coordinateInput, true);
        EditText longitude = addInputField(form, "Longitude (optional)", "For example, 79.8612",
                coordinateInput, true);
        TextView privacy = makeText("This listing and its contact number are saved on this device. Confirm the details before travelling.",
                11, AMBER, false);
        privacy.setLineSpacing(dp(2), 1f);
        form.addView(privacy);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(tr("Add a shelter"))
                .setView(wrapDialogContent(form))
                .setNegativeButton(tr("Cancel"), null)
                .setPositiveButton(tr("Save shelter"), null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(RED_DARK);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String nameValue = value(name);
                String addressValue = value(address);
                String contactValue = value(contact);
                String facilitiesValue = value(facilities);
                String notesValue = value(notes);
                int capacityValue;
                int availableValue;
                try {
                    capacityValue = Integer.parseInt(value(capacity));
                } catch (NumberFormatException exception) {
                    capacityValue = 0;
                }
                try {
                    availableValue = Integer.parseInt(value(available));
                } catch (NumberFormatException exception) {
                    availableValue = -1;
                }

                if (nameValue.length() < 3 || nameValue.length() > 120) {
                    name.setError(tr("Enter a shelter name between 3 and 120 characters"));
                    name.requestFocus();
                    return;
                }
                if (addressValue.length() < 5 || addressValue.length() > 300) {
                    address.setError(tr("Enter a complete shelter address"));
                    address.requestFocus();
                    return;
                }
                if (!isValidContactNumber(contactValue)) {
                    contact.setError(tr("Enter a valid public contact number"));
                    contact.requestFocus();
                    return;
                }
                if (capacityValue < 1 || capacityValue > 10000) {
                    capacity.setError(tr("Enter a capacity from 1 to 10000"));
                    capacity.requestFocus();
                    return;
                }
                if (availableValue < 0 || availableValue > capacityValue) {
                    available.setError(tr("Available spaces must be between 0 and total capacity"));
                    available.requestFocus();
                    return;
                }
                if (facilitiesValue.length() < 2 || facilitiesValue.length() > 1000) {
                    facilities.setError(tr("Describe the available facilities"));
                    facilities.requestFocus();
                    return;
                }
                if (notesValue.length() > 1000) {
                    notes.setError(tr("Keep additional details under 1000 characters"));
                    notes.requestFocus();
                    return;
                }

                String latitudeText = value(latitude);
                String longitudeText = value(longitude);
                Double latitudeValue = null;
                Double longitudeValue = null;
                if (latitudeText.isEmpty() != longitudeText.isEmpty()) {
                    latitude.setError(tr("Enter both coordinates or leave both blank"));
                    latitude.requestFocus();
                    return;
                }
                if (!latitudeText.isEmpty()) {
                    try {
                        latitudeValue = Double.parseDouble(latitudeText);
                        longitudeValue = Double.parseDouble(longitudeText);
                    } catch (NumberFormatException exception) {
                        latitude.setError(tr("Enter valid map coordinates"));
                        latitude.requestFocus();
                        return;
                    }
                    if (!Double.isFinite(latitudeValue) || latitudeValue < -90 || latitudeValue > 90) {
                        latitude.setError(tr("Latitude must be between -90 and 90"));
                        latitude.requestFocus();
                        return;
                    }
                    if (!Double.isFinite(longitudeValue) || longitudeValue < -180 || longitudeValue > 180) {
                        longitude.setError(tr("Longitude must be between -180 and 180"));
                        longitude.requestFocus();
                        return;
                    }
                }

                try {
                    Shelter shelter = database.saveLocalShelter(nameValue, addressValue, contactValue,
                            capacityValue, availableValue, facilitiesValue, notesValue,
                            latitudeValue, longitudeValue);
                    localShelters.add(0, shelter);
                    dialog.dismiss();
                    showShelters();
                    showToast("Shelter saved on this device.");
                } catch (android.database.sqlite.SQLiteException exception) {
                    showToast("Shelter could not be saved. Try again.");
                }
            });
        });
        dialog.show();
    }

    private void showShelterMap() {
        mapReturnTab = bottomNavigation == null ? R.id.nav_home : bottomNavigation.getSelectedItemId();
        mapScreenOpen = true;
        LinearLayout page = newPage();
        addPageTitle(page, "Shelter map", "Choose a shelter marker or open a shelter for directions.");
        MaterialCardView mapCard = card();
        mapCard.setRadius(dp(18));
        mapCard.setClipToOutline(true);
        ImageView mapImage = new ImageView(this);
        mapImage.setImageResource(R.drawable.shelter_route_detail);
        mapImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mapImage.setContentDescription(tr("Illustrative area artwork. Destination routes open in Google Maps."));
        mapCard.addView(mapImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(easyRead ? 230 : 205)));
        page.addView(mapCard, matchWrap());
        addSpace(page, 12);
        page.addView(makeText("Select a destination", 16, INK, true));
        for (Shelter shelter : allShelters()) {
            MaterialCardView item = card();
            LinearLayout row = horizontal(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(8), dp(8), dp(8));
            row.addView(iconImage(R.drawable.ic_location, RED, 25),
                    new LinearLayout.LayoutParams(dp(34), dp(34)));
            LinearLayout details = vertical(1);
            details.setPadding(dp(7), 0, dp(4), 0);
            details.addView(makeText(shelter.name, 13, INK, true));
            details.addView(makeText(shelter.address, 10, MUTED, false));
            LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            row.addView(details, detailParams);
            MaterialButton route = smallTextButton("Route", R.drawable.ic_directions);
            route.setOnClickListener(v -> openDirections(shelter));
            row.addView(route);
            item.addView(row);
            LinearLayout.LayoutParams itemParams = matchWrap();
            itemParams.topMargin = dp(7);
            page.addView(item, itemParams);
            item.setContentDescription(shelter.name + ". " + shelter.address + ". Open shelter details.");
            item.setFocusable(true);
            item.setClickable(true);
            item.setOnClickListener(v -> openShelterDetails(shelter));
        }
        TextView note = makeText("The map artwork and bundled coordinates are illustrative. Community-submitted locations are not verified evacuation routes.",
                10, MUTED, false);
        note.setPadding(0, dp(10), 0, 0);
        page.addView(note);
        setScreen(page);
    }

    private void openShelterDetails(Shelter shelter) {
        LinearLayout body = vertical(8);
        ImageView mapThumb = new ImageView(this);
        mapThumb.setImageResource(R.drawable.shelter_route_detail);
        mapThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mapThumb.setContentDescription(tr("Illustrative route map preview"));
        body.addView(mapThumb, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(118)));
        body.addView(makeText(shelter.name, 19, INK, true));
        body.addView(makeText(shelter.address, 12, MUTED, false));
        String capacitySummary = sinhala
                ? shelter.available + " / " + shelter.capacity + " ස්ථාන හිස්"
                : shelter.available + " of " + shelter.capacity + " spaces available";
        body.addView(makeText(capacitySummary, 13, GREEN, true));
        body.addView(makeText("Facilities", 12, INK, true));
        body.addView(makeText(shelter.facilities, 12, MUTED, false));
        if (!shelter.contactNumber.isEmpty()) {
            body.addView(makeText("Public shelter contact", 12, INK, true));
            body.addView(makeText(shelter.contactNumber, 12, MUTED, false));
        }
        if (!shelter.note.isEmpty()) {
            body.addView(makeText("Additional information", 12, INK, true));
            body.addView(makeText(shelter.note, 12, MUTED, false));
        }
        body.addView(makeText(!shelter.hasCoordinates
                        ? "Community-submitted listing. Confirm its details before travelling."
                        : "Community-submitted or illustrative listing. Confirm its details before travelling.",
                11, AMBER, false));
        if (shelter.hasCoordinates) {
            body.addView(makeText("Map coordinates are not a verified evacuation route.", 10, MUTED, false));
        }

        AlertDialog[] dialogRef = new AlertDialog[1];
        MaterialButton directions = primaryButton("Get directions");
        directions.setIconResource(R.drawable.ic_directions);
        directions.setOnClickListener(v -> {
            if (dialogRef[0] != null) dialogRef[0].dismiss();
            openDirections(shelter);
        });
        MaterialButton share = secondaryButton("Share destination", R.drawable.ic_share);
        share.setOnClickListener(v -> shareShelter(shelter));
        MaterialButton checkin = secondaryButton("Record check-in", R.drawable.ic_check);
        checkin.setOnClickListener(v -> {
            if (dialogRef[0] != null) dialogRef[0].dismiss();
            promptCheckIn(shelter);
        });
        LinearLayout actions = vertical(5);
        if (!shelter.contactNumber.isEmpty()) {
            MaterialButton call = secondaryButton("Call shelter", R.drawable.ic_phone);
            call.setOnClickListener(v -> {
                Intent dial = new Intent(Intent.ACTION_DIAL,
                        Uri.fromParts("tel", shelter.contactNumber, null));
                try {
                    startActivity(dial);
                } catch (Exception exception) {
                    showToast("Phone app unavailable.");
                }
            });
            actions.addView(call, matchWrap());
        }
        actions.addView(directions, matchWrap());
        actions.addView(share, matchWrap());
        actions.addView(checkin, matchWrap());
        body.addView(actions);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(tr("Shelter details"))
                .setView(wrapDialogContent(body))
                .setNegativeButton(tr("Close"), null)
                .create();
        dialogRef[0] = dialog;
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(RED_DARK);
    }

    private void openDirections(Shelter shelter) {
        String destination = !shelter.hasCoordinates
                ? shelter.address : shelter.latitude + "," + shelter.longitude;
        Uri uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" +
                Uri.encode(destination) + "&travelmode=driving&dir_action=navigate");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (Exception exception) {
            showToast("No map application is available.");
        }
    }

    private void shareShelter(Shelter shelter) {
        String link = "https://www.google.com/maps/search/?api=1&query=" +
                Uri.encode(!shelter.hasCoordinates
                        ? shelter.address : shelter.latitude + "," + shelter.longitude);
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, shelter.name);
        share.putExtra(Intent.EXTRA_TEXT, shelter.name + "\n" + shelter.address
                + (shelter.contactNumber.isEmpty() ? "" : "\nContact: " + shelter.contactNumber)
                + "\n" + link + "\nCommunity listing; verify details before travel.");
        startActivity(Intent.createChooser(share, tr("Share destination")));
    }

    private View wrapDialogContent(View content) {
        LinearLayout wrapper = vertical(6);
        wrapper.setPadding(dp(22), dp(18), dp(22), dp(10));
        wrapper.addView(content);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(wrapper, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private void promptCheckIn(Shelter shelter) {
        EditText peopleInput = new EditText(this);
        peopleInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        peopleInput.setHint(tr("Number of people"));
        peopleInput.setText("1");
        peopleInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        new AlertDialog.Builder(this)
                .setTitle(tr("Record shelter check-in"))
                .setMessage(tr("Enter the group size to record this check-in."))
                .setView(peopleInput)
                .setNegativeButton(tr("Cancel"), null)
                .setPositiveButton(tr("Save"), (dialog, which) -> {
                    String value = peopleInput.getText().toString().trim();
                    int people;
                    try {
                        people = Integer.parseInt(value);
                    } catch (NumberFormatException exception) {
                        people = 0;
                    }
                    if (people < 1 || people > 30) {
                        showToast("Enter a number from 1 to 30");
                        return;
                    }
                    database.saveCheckIn(shelter.id, shelter.name, people);
                    showToast("Check-in saved on this device.");
                }).show();
    }

    private void showRequests() {
        mapScreenOpen = false;
        LinearLayout page = newPage();
        addPageTitle(page, "Request help", "Share your location and the support your household needs.");
        ImageView requestBanner = new ImageView(this);
        requestBanner.setImageResource(R.drawable.request_help);
        requestBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        requestBanner.setContentDescription("Illustration representing evacuation assistance");
        page.addView(requestBanner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(easyRead ? 112 : 96)));
        addSpace(page, 10);

        MaterialCardView formCard = card();
        LinearLayout form = vertical(10);
        EditText name = addInputField(form, "Your name", "Full name", InputType.TYPE_CLASS_TEXT, true);
        EditText phone = addInputField(form, "Contact number", "Phone number", InputType.TYPE_CLASS_PHONE, true);
        EditText location = addInputField(form, "Current location", "Area, street or landmark", InputType.TYPE_CLASS_TEXT, true);
        EditText people = addInputField(form, "People needing assistance", "For example, 3", InputType.TYPE_CLASS_NUMBER, true);
        Spinner support = addSpinnerField(form, "Support needed",
                new String[]{"Transport / evacuation", "Mobility assistance", "Medical support", "Food and water", "Other assistance"});
        TextView explain = makeText("Your request is saved on this device only. It is not sent to responders.",
                11, MUTED, false);
        explain.setLineSpacing(dp(2), 1f);
        form.addView(explain);
        MaterialButton submit = primaryButton("Save evacuation request");
        form.addView(submit, matchWrap());
        formCard.addView(form);
        page.addView(formCard, matchWrap());

        submit.setOnClickListener(v -> {
            String nameValue = value(name);
            String phoneValue = value(phone);
            String locationValue = value(location);
            int peopleValue;
            try { peopleValue = Integer.parseInt(value(people)); }
            catch (NumberFormatException exception) { peopleValue = 0; }

            if (nameValue.isEmpty()) { name.setError(tr("Enter your name")); name.requestFocus(); return; }
            if (phoneValue.length() < 7) { phone.setError(tr("Enter a valid contact number")); phone.requestFocus(); return; }
            if (locationValue.isEmpty()) { location.setError(tr("Enter your current location")); location.requestFocus(); return; }
            if (peopleValue < 1 || peopleValue > 30) { people.setError(tr("Enter a number from 1 to 30")); people.requestFocus(); return; }

            database.saveEvacuationRequest(nameValue, phoneValue, locationValue,
                    peopleValue, support.getSelectedItem().toString());
            showToast("Request saved on this device.");
            showRequests();
        });

        addSpace(page, 19);
        addSectionTitle(page, "Saved requests");
        addActivityList(page, database.getEvacuationRequests(),
                "No requests yet. Complete the form above to add one.");
        setScreen(page);
    }

    private void showReports() {
        mapScreenOpen = false;
        LinearLayout page = newPage();
        addPageTitle(page, "Report a hazard", "Share details about a local hazard or blocked route.");
        ImageView hazardBanner = new ImageView(this);
        hazardBanner.setImageResource(R.drawable.hazard_report);
        hazardBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hazardBanner.setContentDescription("Illustration representing a road hazard warning");
        page.addView(hazardBanner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(easyRead ? 112 : 96)));
        addSpace(page, 10);

        MaterialCardView formCard = card();
        LinearLayout form = vertical(10);
        Spinner hazard = addSpinnerField(form, "Hazard type",
                new String[]{"Flooding", "Landslide", "Fire", "Blocked road", "Damaged building", "Other"});
        Spinner severity = addSpinnerField(form, "Severity", new String[]{"Low", "Moderate", "High"});
        EditText location = addInputField(form, "Incident location", "Area, street or landmark", InputType.TYPE_CLASS_TEXT, true);
        EditText details = addInputField(form, "What happened?", "Describe what you observed", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, false);
        details.setMinLines(3);
        details.setGravity(Gravity.TOP | Gravity.START);
        TextView explain = makeText("Do not put yourself in danger to collect information. This report is saved on this device only.",
                11, MUTED, false);
        explain.setLineSpacing(dp(2), 1f);
        form.addView(explain);
        MaterialButton submit = primaryButton("Save hazard report");
        form.addView(submit, matchWrap());
        formCard.addView(form);
        page.addView(formCard, matchWrap());

        submit.setOnClickListener(v -> {
            String locationValue = value(location);
            String detailsValue = value(details);
            if (locationValue.isEmpty()) { location.setError(tr("Enter where this happened")); location.requestFocus(); return; }
            if (detailsValue.length() < 8) { details.setError(tr("Add a little more detail")); details.requestFocus(); return; }
            database.saveIncidentReport(hazard.getSelectedItem().toString(),
                    severity.getSelectedItem().toString(), locationValue, detailsValue);
            showToast("Hazard report saved on this device.");
            showReports();
        });

        addSpace(page, 19);
        addSectionTitle(page, "Saved reports");
        addActivityList(page, database.getIncidentReports(),
                "No reports yet. Use the form above to record a hazard.");
        setScreen(page);
    }

    private void addActivityList(LinearLayout parent, List<ActivityItem> items, String emptyMessage) {
        if (items.isEmpty()) {
            MaterialCardView emptyCard = card();
            LinearLayout inner = vertical(4);
            inner.setGravity(Gravity.CENTER);
            inner.setPadding(dp(15), dp(15), dp(15), dp(15));
            ImageView illustration = new ImageView(this);
            illustration.setImageResource(R.drawable.empty_shelter);
            illustration.setScaleType(ImageView.ScaleType.FIT_CENTER);
            illustration.setContentDescription("No saved activity");
            inner.addView(illustration, new LinearLayout.LayoutParams(dp(104), dp(74)));
            inner.addView(makeText("All clear for now", 14, INK, true));
            inner.addView(makeText(emptyMessage, 12, MUTED, false));
            emptyCard.addView(inner);
            parent.addView(emptyCard, matchWrap());
            return;
        }
        RecyclerView recycler = new RecyclerView(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setNestedScrollingEnabled(false);
        recycler.setItemAnimator(null);
        recycler.setAdapter(new ActivityAdapter(this, items));
        parent.addView(recycler, matchWrap());
    }

    private LinearLayout newPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = easyRead ? 22 : 20;
        page.setPadding(dp(pad), dp(easyRead ? 20 : 18), dp(pad), dp(24));
        return page;
    }

    private void addPageTitle(LinearLayout parent, String title, String subtitle) {
        TextView heading = makeText(title, 24, INK, true);
        parent.addView(heading);
        TextView copy = makeText(subtitle, 13, MUTED, false);
        copy.setLineSpacing(dp(3), 1f);
        copy.setPadding(0, dp(5), 0, dp(16));
        parent.addView(copy);
    }

    private void addSectionTitle(LinearLayout parent, String title) {
        TextView main = makeText(title, 16, INK, true);
        main.setPadding(0, 0, 0, dp(9));
        parent.addView(main);
    }

    private MaterialCardView card() {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(18));
        card.setCardElevation(dp(1));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(LINE);
        card.setCardBackgroundColor(Color.WHITE);
        card.setUseCompatPadding(false);
        return card;
    }

    private LinearLayout vertical(int spacingDp) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(15), dp(14), dp(15), dp(14));
        layout.setShowDividers(LinearLayout.SHOW_DIVIDER_NONE);
        return layout;
    }

    private LinearLayout horizontal(int gravity) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(gravity);
        return layout;
    }

    private TextView makeText(String value, float size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(tr(value));
        text.setTextSize(size * textScale());
        text.setTextColor(color);
        text.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        text.setIncludeFontPadding(true);
        return text;
    }

    private EditText addInputField(LinearLayout parent, String label, String hint, int inputType, boolean singleLine) {
        TextView labelView = makeText(label, 12, INK, true);
        parent.addView(labelView);
        EditText input = new EditText(this);
        input.setTextSize(14 * textScale());
        input.setTextColor(INK);
        input.setHintTextColor(getColor(R.color.input_hint));
        input.setHint(tr(hint));
        input.setInputType(inputType);
        input.setSingleLine(singleLine);
        input.setPadding(dp(13), dp(11), dp(13), dp(11));
        input.setMinHeight(dp(50));
        input.setBackground(inputBackground());
        int iconResource = inputIconFor(label);
        if (iconResource != 0) {
            android.graphics.drawable.Drawable leading = getDrawable(iconResource);
            if (leading != null) {
                leading.setTint(MUTED);
                input.setCompoundDrawablePadding(dp(10));
                input.setCompoundDrawablesWithIntrinsicBounds(leading, null, null, null);
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_YES);
        }
        input.setContentDescription(tr(label) + ". " + tr(hint));
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(5);
        params.bottomMargin = dp(3);
        parent.addView(input, params);
        return input;
    }

    private int inputIconFor(String label) {
        if (label.equals("Your name") || label.equals("Shelter name")) return R.drawable.ic_person;
        if (label.equals("Contact number") || label.equals("Shelter contact number")) return R.drawable.ic_phone;
        if (label.equals("Current location") || label.equals("Incident location")
                || label.equals("Shelter address")) return R.drawable.ic_location;
        if (label.equals("People needing assistance") || label.equals("Number of people")
                || label.equals("Total capacity") || label.equals("Available spaces")) return R.drawable.ic_group;
        if (label.equals("What happened?") || label.equals("Facilities")
                || label.equals("Additional details")) return R.drawable.ic_note;
        return 0;
    }

    private Spinner addSpinnerField(LinearLayout parent, String label, String[] options) {
        TextView labelView = makeText(label, 12, INK, true);
        parent.addView(labelView);
        Spinner spinner = new Spinner(this);
        String[] translatedOptions = new String[options.length];
        for (int i = 0; i < options.length; i++) translatedOptions[i] = tr(options[i]);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, translatedOptions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setPadding(dp(8), dp(4), dp(8), dp(4));
        spinner.setBackground(inputBackground());
        spinner.setMinimumHeight(dp(50));
        spinner.setContentDescription(tr(label));
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(5);
        params.bottomMargin = dp(3);
        parent.addView(spinner, params);
        return spinner;
    }

    private GradientDrawable inputBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), getColor(R.color.input_border));
        return background;
    }

    private MaterialButton primaryButton(String label) {
        MaterialButton button = new MaterialButton(this);
        button.setText(tr(label));
        button.setTextSize(14 * textScale());
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(ColorStateList.valueOf(RED));
        button.setCornerRadius(dp(13));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setMinHeight(dp(50));
        button.setContentDescription(tr(label));
        return button;
    }

    private void setScreen(LinearLayout page) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        screenContainer.removeAllViews();
        screenContainer.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private String value(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private void seedDemoShelters() {

        shelters.add(new Shelter("SH-001", "Riverside Community Hall", "North district · Illustrative area",
                180, 42, "Drinking water · Accessible entrance · First aid",
                "Family spaces are grouped together in this sample record.", 6.9416, 79.8587));
        shelters.add(new Shelter("SH-002", "Hillview School Centre", "East district · Illustrative area",
                120, 18, "Accessible toilets · Charging points · Meals",
                "A sample record for demonstrating shelter details.", 6.9340, 79.8750));
        shelters.add(new Shelter("SH-003", "Central Sports Pavilion", "Central district · Illustrative area",
                250, 96, "Large hall · Water station · First aid",
                "A sample record for demonstrating a larger shelter.", 6.9147, 79.8610));
        shelters.add(new Shelter("SH-004", "Lakeside Worship Centre", "West district · Illustrative area",
                90, 0, "Covered space · Drinking water",
                "The sample directory marks this location as full.", 6.9282, 79.8440));
        shelters.add(new Shelter("SH-005", "Greenfield Learning Hub", "South district · Illustrative area",
                110, 27, "Accessible entrance · Family area · Toilets",
                "Please verify real availability through official channels.", 6.9018, 79.8705));
    }

    private ImageView iconImage(int resource, int tint, int sizeDp) {
        ImageView image = new ImageView(this);
        image.setImageResource(resource);
        image.setImageTintList(ColorStateList.valueOf(tint));
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        image.setContentDescription(" ");
        return image;
    }

    private MaterialCardView iconActionCard(String title, int icon, int accent, Runnable action) {
        MaterialCardView tile = card();
        tile.setRadius(dp(15));
        tile.setClickable(true);
        tile.setFocusable(true);
        LinearLayout body = vertical(4);
        body.setGravity(Gravity.CENTER);
        body.setPadding(dp(7), dp(11), dp(7), dp(11));
        ImageView image = iconImage(icon, accent, 30);
        GradientDrawable iconBg = makeRounded(accent == RED ? getColor(R.color.red_soft) :
                (accent == AMBER ? getColor(R.color.amber_soft) : getColor(R.color.blue_pale)), 14);
        image.setBackground(iconBg);
        body.addView(image, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView label = makeText(title, 11, INK, true);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        body.addView(label);
        tile.addView(body);
        tile.setContentDescription(tr(title));
        tile.setOnClickListener(v -> action.run());
        return tile;
    }

    private MaterialCardView emergencyTile(String title, String number, int icon) {
        MaterialCardView tile = card();
        tile.setRadius(dp(13));
        LinearLayout row = horizontal(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(9), dp(9), dp(8), dp(9));
        row.addView(iconImage(icon, RED, 25), new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout details = vertical(1);
        details.setPadding(dp(7), 0, 0, 0);
        details.addView(makeText(title, 10, MUTED, false));
        details.addView(makeText(number, 17, INK, true));
        row.addView(details, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        tile.addView(row);
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setContentDescription(tr(title) + " " + number + ". " + tr("Tap to open phone dialler."));
        tile.setOnClickListener(v -> {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number));
            try { startActivity(dial); } catch (Exception exception) { showToast("Phone app unavailable."); }
        });
        return tile;
    }

    private MaterialButton smallTextButton(String label, int icon) {
        MaterialButton button = new MaterialButton(this);
        button.setText(tr(label));
        button.setTextSize(11 * textScale());
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setCornerRadius(dp(12));
        button.setIconResource(icon);
        button.setIconSize(dp(16));
        button.setIconTint(ColorStateList.valueOf(RED));
        button.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.red_soft)));
        button.setTextColor(RED_DARK);
        return button;
    }

    private MaterialButton secondaryButton(String label, int icon) {
        MaterialButton button = smallTextButton(label, icon);
        button.setTextSize(13 * textScale());
        button.setMinHeight(dp(48));
        button.setBackgroundTintList(ColorStateList.valueOf(PAPER));
        button.setTextColor(INK);
        button.setIconTint(ColorStateList.valueOf(INK));
        return button;
    }

    private GradientDrawable makeRounded(int color, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radiusDp));
        return shape;
    }

    private LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    }

    private LinearLayout.LayoutParams weightedWithLeftMargin() {
        LinearLayout.LayoutParams params = weighted();
        params.leftMargin = dp(8);
        return params;
    }

    private void addSpace(LinearLayout parent, int heightDp) {
        View space = new View(this);
        parent.addView(space, new LinearLayout.LayoutParams(1, dp(heightDp)));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showToast(String message) {
        Toast.makeText(this, tr(message), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (mapScreenOpen) {
            mapScreenOpen = false;
            if (mapReturnTab == R.id.nav_shelters) showShelters();
            else showHome();
            return;
        }
        if (bottomNavigation != null && bottomNavigation.getSelectedItemId() != R.id.nav_home) {
            bottomNavigation.setSelectedItemId(R.id.nav_home);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean(CREATE_ACCOUNT_STATE, creatingAccount);
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        if (accounts != null) accountWorker.execute(accounts::close);
        accountWorker.shutdown();
        if (weatherClient != null) weatherClient.shutdown();
        if (database != null) database.close();
        super.onDestroy();
    }
}

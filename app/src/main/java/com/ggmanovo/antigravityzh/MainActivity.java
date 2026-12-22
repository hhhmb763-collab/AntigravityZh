package com.ggmanovo.antigravityzh;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

public final class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);

        final View root = findViewById(R.id.root);
        final boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final WindowInsetsControllerCompat bars =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(!night);
        bars.setAppearanceLightNavigationBars(!night);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            final Insets safe = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });

        ((Chip) findViewById(R.id.badge_strings))
                .setText(getString(R.string.ui_badge_strings, BuildConfig.TRANSLATION_COUNT));
        ((Chip) findViewById(R.id.badge_plurals))
                .setText(getString(R.string.ui_badge_plurals, BuildConfig.PLURAL_COUNT));
        ((TextView) findViewById(R.id.target_package)).setText(BuildConfig.TARGET_PACKAGE);
        ((TextView) findViewById(R.id.target_version)).setText(BuildConfig.TARGET_VERSION);
        ((TextView) findViewById(R.id.footer))
                .setText(getString(R.string.ui_footer, BuildConfig.VERSION_NAME));

        findViewById(R.id.open_github).setOnClickListener(view -> openRepository(root));
        findViewById(R.id.copy_steps).setOnClickListener(view -> copySteps(root));
    }

    private void openRepository(View root) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.REPO_URL)));
        } catch (RuntimeException unavailable) {
            Snackbar.make(root, R.string.ui_open_failed, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void copySteps(View root) {
        final ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(
                    getString(R.string.ui_copy_steps_label),
                    getString(R.string.ui_copy_steps)));
        }
        Snackbar.make(root, R.string.ui_copied_toast, Snackbar.LENGTH_SHORT).show();
    }
}

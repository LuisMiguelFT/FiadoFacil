package com.fiadofacil.respaldo.ui.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.fiadofacil.respaldo.R;
import com.fiadofacil.respaldo.ui.login.LoginActivity;
import com.fiadofacil.respaldo.util.ConfigBodega;

import java.util.Locale;

/** Pantalla de bienvenida con el logo de FiadoFácil (dura 1.6 segundos). */
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        TextView tvBodega = findViewById(R.id.tvBodega);
        tvBodega.setText(new ConfigBodega(this).bodega().toUpperCase(new Locale("es", "PE")));
        findViewById(R.id.ivLogo).startAnimation(AnimationUtils.loadAnimation(this, R.anim.aparecer_logo));
        tvBodega.animate().alpha(1f).setStartDelay(450).setDuration(500).start();
        findViewById(R.id.tvLema).animate().alpha(1f).setStartDelay(750).setDuration(500).start();

        handler.postDelayed(() -> {
            startActivity(new Intent(this, LoginActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 1600);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

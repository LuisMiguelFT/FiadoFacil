package com.fiadofacil.respaldo.util;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

/** Pequeñas animaciones para que la app se sienta más viva. */
public final class Animar {

    private Animar() {
    }

    /** El monto "cuenta" desde el valor anterior hasta el nuevo (S/ 0.00 → S/ 245.50). */
    public static void monto(TextView tv, double nuevo) {
        Object previo = tv.getTag();
        double desde = previo instanceof Double ? (Double) previo : 0.0;
        tv.setTag(nuevo);
        if (Math.abs(desde - nuevo) < 0.005) {
            tv.setText(Formato.soles(nuevo));
            return;
        }
        ValueAnimator a = ValueAnimator.ofFloat((float) desde, (float) nuevo);
        a.setDuration(700);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(x -> tv.setText(Formato.soles((float) x.getAnimatedValue())));
        a.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                tv.setText(Formato.soles(nuevo));
            }
        });
        a.start();
    }

    /** Aparece subiendo suavemente. */
    public static void entrar(View v, long retraso) {
        v.setAlpha(0f);
        v.setTranslationY(40f);
        v.animate().alpha(1f).translationY(0f).setStartDelay(retraso).setDuration(400)
                .setInterpolator(new DecelerateInterpolator()).start();
    }
}

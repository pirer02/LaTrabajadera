package com.example.trabajadera.Premium;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.trabajadera.BuildConfig;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.SystemClock;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import com.example.trabajadera.Avisos.AvisosSalida;
import com.example.trabajadera.logica.FrecuenciaAnuncios;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import com.example.trabajadera.R;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdOptions;
import com.google.android.gms.ads.nativead.NativeAdView;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import java.util.ArrayList;
import java.util.List;

/**
 * Anuncios de AdMob para quien no tiene Premium: banners, tarjetas en las listas, pantalla completa en
 * las pausas y vídeos voluntarios a cambio de algo. Antes del primer anuncio se pide el consentimiento
 * con el formulario de Google (obligatorio en la UE); sin él no se carga ninguno.
 */
public final class AnunciosAdMob implements Publicidad {

    private static final String PREFERENCIAS = "anuncios";
    /** Cuándo salió el último a pantalla completa. */
    private static final String ULTIMO = "ultimoCompleto";
    private static final long CADUCA_MS = 55 * 60_000L;
    private static final long ESPERA_MS = 700;

    private final Context app;
    private final Tienda tienda;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    /** El SDK está listo y hay permiso para pedir anuncios. */
    private final MutableLiveData<Boolean> listos = new MutableLiveData<>(false);
    private boolean pidiendo;
    private boolean iniciado;
    /** El anuncio a pantalla completa ya cargado, para que salga sin hacer esperar. */
    @Nullable private InterstitialAd completo;
    private long cargadoEn;
    private boolean cargandoCompleto;
    @Nullable private Pausa pendiente;
    /** El vídeo con recompensa, también cargado por adelantado. */
    @Nullable private RewardedAd video;
    private long videoEn;
    private boolean cargandoVideo;

    public AnunciosAdMob(@NonNull Context contexto, @NonNull Tienda tienda) {
        app = contexto.getApplicationContext();
        this.tienda = tienda;
    }

    @NonNull
    private LiveData<Boolean> listos() {
        return listos;
    }

    @Override
    public void preparar(@NonNull Activity pantalla) {
        if (Boolean.TRUE.equals(tienda.premium().getValue()) || pidiendo) return;
        ConsentInformation consentimiento = UserMessagingPlatform.getConsentInformation(pantalla);
        pidiendo = true;
        consentimiento.requestConsentInfoUpdate(pantalla, new ConsentRequestParameters.Builder().build(),
                () -> {
                    if (pantalla.isFinishing() || pantalla.isDestroyed()) {
                        pidiendo = false;
                        return;
                    }
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(pantalla, error -> {
                        pidiendo = false;
                        iniciar(consentimiento);
                    });
                },
                error -> {
                    pidiendo = false;
                    iniciar(consentimiento);
                });
        // Con lo que se eligió la vez anterior ya se puede ir preparando mientras tanto
        iniciar(consentimiento);
    }

    private void iniciar(@NonNull ConsentInformation consentimiento) {
        if (iniciado || !consentimiento.canRequestAds()) return;
        iniciado = true;
        MobileAds.setRequestConfiguration(new RequestConfiguration.Builder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                .build());
        // Google pide iniciarlo fuera del hilo principal: tarda y bloquearía la pantalla
        new Thread(() -> {
            MobileAds.initialize(app);
            hilo.post(() -> {
                listos.setValue(true);
                cargarCompleto();
                cargarVideo();
            });
        }, "anuncios").start();
    }

    @Override
    public void banner(@NonNull Fragment pantalla, @NonNull FrameLayout hueco) {
        hueco.setVisibility(View.GONE);
        LifecycleOwner vida = pantalla.getViewLifecycleOwner();
        Banner banner = new Banner(pantalla.requireContext(), hueco);
        vida.getLifecycle().addObserver(banner);
        tienda.premium().observe(vida, p -> banner.actualizar(listos.getValue(), p));
        listos().observe(vida, l -> banner.actualizar(l, tienda.premium().getValue()));
        ViewCompat.setOnApplyWindowInsetsListener(hueco, (v, insets) -> {
            banner.conTeclado(insets.isVisible(WindowInsetsCompat.Type.ime()));
            return insets;
        });
    }

    @Override
    public void pausa(@NonNull Pausa cual) {
        pendiente = cual;
        cargarCompleto();
    }

    @Override
    public void enInicio(@NonNull Activity pantalla) {
        if (pendiente == null || !pendiente.enInicio()) return;
        pendiente = null;
        mostrarCompleto(pantalla);
    }

    @Override
    public void alVolver(@NonNull Activity pantalla) {
        if (pendiente != Pausa.ENVIO) return;
        pendiente = null;
        mostrarCompleto(pantalla);
    }

    private boolean sinAnuncios() {
        return Boolean.TRUE.equals(tienda.premium().getValue()) || !Boolean.TRUE.equals(listos.getValue());
    }

    /** Se carga por adelantado; Google lo da por caducado a la hora. */
    private void cargarCompleto() {
        if (sinAnuncios() || cargandoCompleto) return;
        if (completo != null && SystemClock.elapsedRealtime() - cargadoEn < CADUCA_MS) return;
        completo = null;
        cargandoCompleto = true;
        InterstitialAd.load(app, BuildConfig.ANUNCIO_PANTALLA, new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd anuncio) {
                        cargandoCompleto = false;
                        completo = anuncio;
                        cargadoEn = SystemClock.elapsedRealtime();
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        // Se vuelve a intentar en la próxima pausa
                        cargandoCompleto = false;
                    }
                });
    }

    private void mostrarCompleto(@NonNull Activity pantalla) {
        InterstitialAd anuncio = completo;
        long ahora = System.currentTimeMillis();
        if (sinAnuncios() || anuncio == null || SystemClock.elapsedRealtime() - cargadoEn >= CADUCA_MS) {
            cargarCompleto();
            return;
        }
        // En las versiones de prueba no hay días de gracia: si no, no se podría ver hasta pasados tres días
        long instalada = BuildConfig.DEBUG ? 0 : instalada();
        if (!FrecuenciaAnuncios.toca(ahora, instalada, prefs().getLong(ULTIMO, 0))
                || AvisosSalida.hoyHaySalida(app)) return;
        // Un momento después, para que antes se vea lo que acaba de pasar («Lista guardada»)
        hilo.postDelayed(() -> {
            if (completo != anuncio || sinAnuncios() || pantalla.isFinishing()
                    || !(pantalla instanceof LifecycleOwner)
                    || !((LifecycleOwner) pantalla).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                return;
            }
            completo = null;
            anuncio.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdShowedFullScreenContent() {
                    prefs().edit().putLong(ULTIMO, System.currentTimeMillis()).apply();
                }

                @Override
                public void onAdDismissedFullScreenContent() {
                    cargarCompleto();
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError error) {
                    cargarCompleto();
                }
            });
            anuncio.show(pantalla);
        }, ESPERA_MS);
    }

    /** Se carga por adelantado, como el de pantalla completa, y caduca igual. */
    private void cargarVideo() {
        if (sinAnuncios() || cargandoVideo) return;
        if (video != null && SystemClock.elapsedRealtime() - videoEn < CADUCA_MS) return;
        video = null;
        cargandoVideo = true;
        RewardedAd.load(app, BuildConfig.ANUNCIO_VIDEO, new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd anuncio) {
                        cargandoVideo = false;
                        video = anuncio;
                        videoEn = SystemClock.elapsedRealtime();
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        cargandoVideo = false;
                    }
                });
    }

    @Override
    public boolean hayVideo() {
        boolean hay = !sinAnuncios() && video != null && SystemClock.elapsedRealtime() - videoEn < CADUCA_MS;
        if (!hay) cargarVideo();
        return hay;
    }

    @Override
    public boolean verVideo(@NonNull Activity pantalla, @NonNull Runnable alGanar) {
        if (!hayVideo()) return false;
        RewardedAd anuncio = video;
        video = null;
        boolean[] ganado = {false};
        anuncio.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdShowedFullScreenContent() {
                // Cuenta como pantalla completa: así no sale otro justo después
                prefs().edit().putLong(ULTIMO, System.currentTimeMillis()).apply();
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                cargarVideo();
                // Al cerrarlo, no antes: lo que se gana tiene que verse en la app, no detrás del vídeo
                if (ganado[0]) alGanar.run();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError error) {
                cargarVideo();
            }
        });
        anuncio.show(pantalla, recompensa -> ganado[0] = true);
        return true;
    }

    @NonNull
    @Override
    public Nativos nativos(@NonNull Fragment pantalla, int cuantos) {
        NativosAdMob nativos = new NativosAdMob(pantalla.requireContext(), cuantos);
        LifecycleOwner vida = pantalla.getViewLifecycleOwner();
        vida.getLifecycle().addObserver(nativos);
        tienda.premium().observe(vida, p -> nativos.actualizar(listos.getValue(), p));
        listos().observe(vida, l -> nativos.actualizar(l, tienda.premium().getValue()));
        return nativos;
    }

    private long instalada() {
        try {
            return app.getPackageManager().getPackageInfo(app.getPackageName(), 0).firstInstallTime;
        } catch (PackageManager.NameNotFoundException e) {
            return System.currentTimeMillis(); // no pasa: es esta misma app
        }
    }

    @NonNull
    private SharedPreferences prefs() {
        return app.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }

    @Override
    public boolean hayOpcionesDePrivacidad() {
        return UserMessagingPlatform.getConsentInformation(app).getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    @Override
    public void opcionesDePrivacidad(@NonNull Activity pantalla) {
        UserMessagingPlatform.showPrivacyOptionsForm(pantalla, error -> {
            ConsentInformation consentimiento = UserMessagingPlatform.getConsentInformation(pantalla);
            iniciar(consentimiento);
        });
    }

    /**
     * Tarjetas de anuncio para una lista. Se piden una sola vez por pantalla y se destruyen con ella;
     * cada una se enseña en una sola fila.
     */
    private static final class NativosAdMob implements Nativos, DefaultLifecycleObserver {

        private final Context contexto;
        private final int cuantos;
        private final List<NativeAd> anuncios = new ArrayList<>();
        private final MutableLiveData<Integer> cargados = new MutableLiveData<>(0);
        private boolean pedidos;
        private boolean destruidos;

        NativosAdMob(@NonNull Context contexto, int cuantos) {
            this.contexto = contexto;
            this.cuantos = cuantos;
        }

        void actualizar(Boolean listo, Boolean premium) {
            if (Boolean.TRUE.equals(premium)) {
                quitar();
            } else if (Boolean.TRUE.equals(listo) && !pedidos && !destruidos) {
                pedir();
            }
        }

        private void pedir() {
            pedidos = true;
            AdLoader cargador = new AdLoader.Builder(contexto, BuildConfig.ANUNCIO_NATIVO)
                    .forNativeAd(anuncio -> {
                        if (destruidos) {
                            anuncio.destroy();
                            return;
                        }
                        anuncios.add(anuncio);
                        cargados.setValue(anuncios.size());
                    })
                    .withNativeAdOptions(new NativeAdOptions.Builder()
                            .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                            .setMediaAspectRatio(NativeAdOptions.NATIVE_MEDIA_ASPECT_RATIO_SQUARE)
                            .build())
                    .build();
            cargador.loadAds(new AdRequest.Builder().build(), cuantos);
        }

        private void quitar() {
            for (NativeAd anuncio : anuncios) anuncio.destroy();
            anuncios.clear();
            if (!Integer.valueOf(0).equals(cargados.getValue())) cargados.setValue(0);
        }

        @NonNull
        @Override
        public LiveData<Integer> cargados() {
            return cargados;
        }

        @NonNull
        @Override
        public View crear(@NonNull ViewGroup padre) {
            NativeAdView tarjeta = (NativeAdView) LayoutInflater.from(padre.getContext())
                    .inflate(R.layout.item_anuncio, padre, false);
            tarjeta.setMediaView(tarjeta.findViewById(R.id.imagenAnuncio));
            tarjeta.setHeadlineView(tarjeta.findViewById(R.id.tituloAnuncio));
            tarjeta.setBodyView(tarjeta.findViewById(R.id.textoAnuncio));
            tarjeta.setIconView(tarjeta.findViewById(R.id.iconoAnuncio));
            tarjeta.setCallToActionView(tarjeta.findViewById(R.id.botonAnuncio));
            return tarjeta;
        }

        @Override
        public void pintar(@NonNull View vista, int cual) {
            if (cual < 0 || cual >= anuncios.size() || !(vista instanceof NativeAdView)) return;
            NativeAd anuncio = anuncios.get(cual);
            NativeAdView tarjeta = (NativeAdView) vista;
            ((TextView) tarjeta.getHeadlineView()).setText(anuncio.getHeadline());
            texto((TextView) tarjeta.getBodyView(), anuncio.getBody());
            texto((Button) tarjeta.getCallToActionView(), anuncio.getCallToAction());
            ImageView icono = (ImageView) tarjeta.getIconView();
            NativeAd.Image imagen = anuncio.getIcon();
            icono.setVisibility(imagen == null ? View.GONE : View.VISIBLE);
            if (imagen != null) icono.setImageDrawable(imagen.getDrawable());
            MediaView medio = tarjeta.getMediaView();
            if (medio != null) medio.setMediaContent(anuncio.getMediaContent());
            tarjeta.setNativeAd(anuncio);
        }

        private static void texto(@NonNull TextView vista, @Nullable String texto) {
            vista.setText(texto);
            vista.setVisibility(texto == null || texto.isEmpty() ? View.GONE : View.VISIBLE);
        }

        @Override
        public void onDestroy(@NonNull LifecycleOwner owner) {
            destruidos = true;
            quitar();
        }
    }

    /** Un banner con el ciclo de vida de su pantalla: se pausa, se reanuda y se destruye con ella. */
    private static final class Banner implements DefaultLifecycleObserver {

        private final Context contexto;
        private final FrameLayout hueco;
        private AdView anuncio;
        private boolean listo;
        private boolean premium;
        private boolean teclado;
        private boolean fallado;

        Banner(@NonNull Context contexto, @NonNull FrameLayout hueco) {
            this.contexto = contexto;
            this.hueco = hueco;
        }

        void actualizar(Boolean listo, Boolean premium) {
            this.listo = Boolean.TRUE.equals(listo);
            this.premium = Boolean.TRUE.equals(premium);
            pintar();
        }

        /** Con el teclado abierto se quita: quitaría sitio justo a lo que se está buscando. */
        void conTeclado(boolean abierto) {
            if (teclado == abierto) return;
            teclado = abierto;
            pintar();
        }

        private void pintar() {
            if (premium) {
                quitar();
                return;
            }
            if (!listo || fallado) {
                hueco.setVisibility(View.GONE);
                return;
            }
            if (anuncio == null) cargar();
            hueco.setVisibility(teclado ? View.GONE : View.VISIBLE);
        }

        private void cargar() {
            DisplayMetrics pantalla = contexto.getResources().getDisplayMetrics();
            int ancho = hueco.getWidth() > 0 ? hueco.getWidth() : pantalla.widthPixels;
            AdSize medida = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(contexto,
                    (int) (ancho / pantalla.density));
            anuncio = new AdView(contexto);
            anuncio.setAdUnitId(BuildConfig.ANUNCIO_BANNER);
            anuncio.setAdSize(medida);
            // Se reserva su alto desde el principio: si el contenido saltara al llegar el
            // anuncio, se pulsaría sin querer (y AdMob lo penaliza)
            hueco.setMinimumHeight(medida.getHeightInPixels(contexto));
            hueco.addView(anuncio, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER));
            anuncio.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError error) {
                    // Sin anuncio no se deja el hueco vacío; se intentará en la próxima pantalla
                    fallado = true;
                    hueco.setVisibility(View.GONE);
                }
            });
            anuncio.loadAd(new AdRequest.Builder().build());
        }

        private void quitar() {
            if (anuncio != null) {
                anuncio.destroy();
                anuncio = null;
            }
            hueco.removeAllViews();
            hueco.setVisibility(View.GONE);
        }

        @Override
        public void onResume(@NonNull LifecycleOwner owner) {
            if (anuncio != null) anuncio.resume();
        }

        @Override
        public void onPause(@NonNull LifecycleOwner owner) {
            if (anuncio != null) anuncio.pause();
        }

        @Override
        public void onDestroy(@NonNull LifecycleOwner owner) {
            quitar();
        }
    }
}

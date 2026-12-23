package com.example.trabajadera.Premium;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.example.trabajadera.R;
import com.example.trabajadera.datos.Respuesta;
import com.example.trabajadera.logica.PlanGratis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Premium con Google Play Billing. Lo que diga Google Play manda; mientras no contesta (sin
 * conexión, por ejemplo) vale lo último que se supo, guardado en el teléfono.
 */
public final class TiendaPlay implements Tienda, PurchasesUpdatedListener {

    private static final String PREFERENCIAS = "premium";
    private static final String ACTIVO = "activo";

    private final Context app;
    private final Supplier<String> usuario;
    private final BillingClient cliente;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private final MutableLiveData<Boolean> premium;
    private final List<Runnable[]> esperando = new ArrayList<>();
    private boolean conectando;
    @Nullable private ProductDetails producto;
    @Nullable private Respuesta<Boolean> compra;

    /** @param usuario uid de Firebase, para que Google Play sepa de qué cuenta de la app es cada compra */
    public TiendaPlay(@NonNull Context contexto, @NonNull Supplier<String> usuario) {
        app = contexto.getApplicationContext();
        this.usuario = usuario;
        premium = new MutableLiveData<>(prefs().getBoolean(ACTIVO, false));
        cliente = BillingClient.newBuilder(app)
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build();
        comprobar();
    }

    @NonNull
    @Override
    public LiveData<Boolean> premium() {
        return premium;
    }

    @Override
    public void comprobar() {
        conectar(() -> cliente.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
                (resultado, compras) -> hilo.post(() -> {
                    // Si Google Play no contesta, se queda lo que había
                    if (resultado.getResponseCode() == BillingResponseCode.OK) ponerPremium(procesar(compras));
                })), () -> {});
    }

    @Override
    public void planes(@NonNull Respuesta<List<Plan>> respuesta) {
        conectar(() -> cliente.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(Collections.singletonList(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(PRODUCTO)
                                .setProductType(BillingClient.ProductType.SUBS)
                                .build())).build(),
                (resultado, detalles) -> hilo.post(() -> {
                    List<ProductDetails> lista = detalles == null ? null : detalles.getProductDetailsList();
                    if (resultado.getResponseCode() != BillingResponseCode.OK || lista == null || lista.isEmpty()) {
                        respuesta.error(R.string.premium_no_disponible);
                        return;
                    }
                    producto = lista.get(0);
                    List<Plan> planes = new ArrayList<>();
                    Plan anual = plan(producto, ANUAL);
                    Plan mensual = plan(producto, MENSUAL);
                    if (anual != null) planes.add(anual);
                    if (mensual != null) planes.add(mensual);
                    if (planes.isEmpty()) respuesta.error(R.string.premium_no_disponible);
                    else respuesta.bien(planes);
                })), () -> respuesta.error(R.string.premium_no_disponible));
    }

    /**
     * La oferta de ese plan base: la de prueba gratis si Google Play dice que aún tiene derecho
     * (solo la da a quien no la ha usado), o si no, el plan tal cual.
     */
    @Nullable
    private static Plan plan(@NonNull ProductDetails p, @NonNull String base) {
        List<ProductDetails.SubscriptionOfferDetails> ofertas = p.getSubscriptionOfferDetails();
        if (ofertas == null) return null;
        Plan elegido = null;
        for (ProductDetails.SubscriptionOfferDetails o : ofertas) {
            if (!base.equals(o.getBasePlanId())) continue;
            List<ProductDetails.PricingPhase> fases = o.getPricingPhases().getPricingPhaseList();
            if (fases.isEmpty()) continue;
            ProductDetails.PricingPhase normal = fases.get(fases.size() - 1);
            ProductDetails.PricingPhase primera = fases.get(0);
            int gratis = fases.size() > 1 && primera.getPriceAmountMicros() == 0
                    ? PlanGratis.dias(primera.getBillingPeriod()) : 0;
            Plan este = new Plan(base, normal.getFormattedPrice(), normal.getPriceAmountMicros(), gratis,
                    o.getOfferToken());
            if (elegido == null || este.diasGratis > elegido.diasGratis) elegido = este;
        }
        return elegido;
    }

    @Override
    public void comprar(@NonNull Activity pantalla, @NonNull Plan plan, @NonNull Respuesta<Boolean> resultado) {
        if (producto == null || !cliente.isReady()) {
            resultado.error(R.string.premium_no_disponible);
            return;
        }
        BillingFlowParams.Builder pago = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(producto)
                                .setOfferToken(plan.oferta)
                                .build()));
        String cuenta = resumen(usuario.get());
        if (cuenta != null) pago.setObfuscatedAccountId(cuenta);
        BillingResult abierto = cliente.launchBillingFlow(pantalla, pago.build());
        if (abierto.getResponseCode() == BillingResponseCode.OK) {
            compra = resultado;
        } else if (abierto.getResponseCode() == BillingResponseCode.ITEM_ALREADY_OWNED) {
            comprobar();
            resultado.bien(true);
        } else {
            resultado.error(R.string.premium_error_compra);
        }
    }

    @Override
    public void onPurchasesUpdated(@NonNull BillingResult resultado, @Nullable List<Purchase> compras) {
        hilo.post(() -> {
            Respuesta<Boolean> esperando = compra;
            compra = null;
            int codigo = resultado.getResponseCode();
            if (codigo == BillingResponseCode.OK && compras != null) {
                boolean activo = procesar(compras);
                if (activo) ponerPremium(true);
                if (esperando == null) return;
                if (activo) esperando.bien(true);
                else esperando.error(R.string.premium_pendiente);
            } else if (codigo == BillingResponseCode.ITEM_ALREADY_OWNED) {
                comprobar();
                if (esperando != null) esperando.bien(true);
            } else if (esperando != null) {
                if (codigo == BillingResponseCode.USER_CANCELED) esperando.bien(false);
                else esperando.error(R.string.premium_error_compra);
            }
        });
    }

    /** true si alguna da Premium. Las compras nuevas se confirman: si no, Google las devuelve a los 3 días. */
    private boolean procesar(@Nullable List<Purchase> compras) {
        boolean activo = false;
        if (compras == null) return false;
        for (Purchase c : compras) {
            if (!c.getProducts().contains(PRODUCTO) || c.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
            activo = true;
            if (!c.isAcknowledged()) {
                cliente.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(c.getPurchaseToken()).build(), r -> {});
            }
        }
        return activo;
    }

    private void ponerPremium(boolean activo) {
        prefs().edit().putBoolean(ACTIVO, activo).apply();
        if (!Boolean.valueOf(activo).equals(premium.getValue())) premium.setValue(activo);
    }

    @Override
    public void gestionar(@NonNull Activity pantalla) {
        Uri pagina = Uri.parse("https://play.google.com/store/account/subscriptions?sku=" + PRODUCTO
                + "&package=" + app.getPackageName());
        try {
            pantalla.startActivity(new Intent(Intent.ACTION_VIEW, pagina));
        } catch (ActivityNotFoundException e) {
            // Sin Google Play ni navegador no hay nada que abrir
        }
    }

    /** Ejecuta una cosa u otra según se pueda hablar con Google Play o no. */
    private void conectar(@NonNull Runnable listo, @NonNull Runnable fallo) {
        if (cliente.isReady()) {
            listo.run();
            return;
        }
        esperando.add(new Runnable[]{listo, fallo});
        if (conectando) return;
        conectando = true;
        cliente.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(@NonNull BillingResult resultado) {
                hilo.post(() -> terminar(resultado.getResponseCode() == BillingResponseCode.OK));
            }

            @Override
            public void onBillingServiceDisconnected() {
                hilo.post(() -> terminar(false));
            }
        });
    }

    private void terminar(boolean bien) {
        conectando = false;
        List<Runnable[]> pendientes = new ArrayList<>(esperando);
        esperando.clear();
        for (Runnable[] p : pendientes) (bien ? p[0] : p[1]).run();
    }

    /** Google Play pide un identificador de la cuenta que no deje ver cuál es: va resumido. */
    @Nullable
    private static String resumen(@Nullable String uid) {
        if (uid == null || uid.isEmpty()) return null;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(uid.getBytes(StandardCharsets.UTF_8));
            StringBuilder s = new StringBuilder();
            for (byte b : hash) s.append(String.format("%02x", b));
            return s.toString();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    @NonNull
    private SharedPreferences prefs() {
        return app.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }
}

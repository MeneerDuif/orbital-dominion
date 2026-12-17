package com.meneerduif.orbitaldominion;

import android.app.Activity;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClient.ProductType;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Google Play Billing for the Play Store build.
 * The game calls window.ODBilling.buy(id) / refresh() / sync();
 * this class answers by calling window.__odStore({owned, prices, event, id}).
 * Products (one-time, in-app): full_game, supporter_pack.
 */
final class Billing implements PurchasesUpdatedListener {
    static final List<String> PRODUCTS = Arrays.asList("full_game", "supporter_pack", "ancients");

    private final Activity activity;
    private final WebView web;
    private final BillingClient client;
    private final Map<String, ProductDetails> details = new HashMap<>();
    private final Set<String> owned = new HashSet<>();
    private volatile boolean ownedKnown = false;

    static void attach(Activity activity, WebView web) {
        Billing b = new Billing(activity, web);
        web.addJavascriptInterface(b.new Bridge(), "ODBilling");
        b.connect(null);
    }

    private Billing(Activity activity, WebView web) {
        this.activity = activity;
        this.web = web;
        client = BillingClient.newBuilder(activity)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build();
    }

    /** What the web page can call. Runs on a WebView thread, so hop to the UI thread. */
    final class Bridge {
        @JavascriptInterface public void buy(String id) { activity.runOnUiThread(() -> launch(id)); }
        @JavascriptInterface public void refresh() { activity.runOnUiThread(() -> refreshAll("restored")); }
        @JavascriptInterface public void sync() { activity.runOnUiThread(() -> refreshAll(null)); }
    }

    private void connect(String event) {
        client.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult r) {
                if (r.getResponseCode() == BillingResponseCode.OK) refreshAll(event);
                else if (event != null) push("unavailable", null);
            }
            @Override public void onBillingServiceDisconnected() { }
        });
    }

    private void refreshAll(String event) {
        if (!client.isReady()) { connect(event); return; }
        queryDetails();
        queryOwned(event);
    }

    private void queryDetails() {
        List<QueryProductDetailsParams.Product> list = new ArrayList<>();
        for (String id : PRODUCTS) {
            list.add(QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id).setProductType(ProductType.INAPP).build());
        }
        client.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(list).build(),
            (r, result) -> {
                if (r.getResponseCode() != BillingResponseCode.OK || result == null) return;
                synchronized (details) {
                    for (ProductDetails d : result.getProductDetailsList()) details.put(d.getProductId(), d);
                }
                push(null, null);
            });
    }

    private void queryOwned(String event) {
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build(),
            (r, purchases) -> {
                if (r.getResponseCode() != BillingResponseCode.OK) {
                    if (event != null) push("unavailable", null);
                    return;
                }
                synchronized (owned) {
                    owned.clear();
                    for (Purchase p : purchases) grant(p);
                }
                ownedKnown = true;
                push(event, null);
            });
    }

    /** Unlock a completed purchase and acknowledge it (Play refunds unacknowledged purchases after 3 days). */
    private void grant(Purchase p) {
        if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) return;
        synchronized (owned) { owned.addAll(p.getProducts()); }
        if (!p.isAcknowledged()) {
            client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(),
                r -> { });
        }
    }

    private void launch(String id) {
        if (!client.isReady()) { connect(null); push("unavailable", null); return; }
        ProductDetails d;
        synchronized (details) { d = details.get(id); }
        if (d == null) { queryDetails(); push("unavailable", null); return; }
        BillingFlowParams.ProductDetailsParams.Builder pp =
            BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d);
        List<ProductDetails.OneTimePurchaseOfferDetails> offers = d.getOneTimePurchaseOfferDetailsList();
        if (offers != null && !offers.isEmpty() && offers.get(0).getOfferToken() != null) {
            pp.setOfferToken(offers.get(0).getOfferToken());
        }
        BillingFlowParams flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(Collections.singletonList(pp.build()))
            .build();
        BillingResult r = client.launchBillingFlow(activity, flow);
        if (r.getResponseCode() == BillingResponseCode.ITEM_ALREADY_OWNED) refreshAll("restored");
        else if (r.getResponseCode() != BillingResponseCode.OK) push("error", id);
    }

    @Override
    public void onPurchasesUpdated(BillingResult r, List<Purchase> purchases) {
        int code = r.getResponseCode();
        if (code == BillingResponseCode.OK && purchases != null) {
            for (Purchase p : purchases) {
                String id = p.getProducts().isEmpty() ? null : p.getProducts().get(0);
                if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED) { grant(p); push("purchased", id); }
                else if (p.getPurchaseState() == Purchase.PurchaseState.PENDING) push("pending", id);
            }
        } else if (code == BillingResponseCode.ITEM_ALREADY_OWNED) {
            refreshAll("restored");
        } else if (code != BillingResponseCode.USER_CANCELED) {
            push("error", null);
        }
    }

    private static String price(ProductDetails d) {
        List<ProductDetails.OneTimePurchaseOfferDetails> offers = d.getOneTimePurchaseOfferDetailsList();
        if (offers == null || offers.isEmpty()) return null;
        return offers.get(0).getFormattedPrice();
    }

    private void push(String event, String id) {
        try {
            JSONObject o = new JSONObject();
            JSONArray own = new JSONArray();
            synchronized (owned) { for (String s : owned) own.put(s); }
            if (ownedKnown) o.put("owned", own);
            JSONObject prices = new JSONObject();
            synchronized (details) {
                for (ProductDetails d : details.values()) {
                    String p = price(d);
                    if (p != null) prices.put(d.getProductId(), p);
                }
            }
            o.put("prices", prices);
            if (event != null) o.put("event", event);
            if (id != null) o.put("id", id);
            final String js = "window.__odStore&&window.__odStore(" + o.toString() + ")";
            activity.runOnUiThread(() -> web.evaluateJavascript(js, null));
        } catch (Exception ignored) { }
    }
}

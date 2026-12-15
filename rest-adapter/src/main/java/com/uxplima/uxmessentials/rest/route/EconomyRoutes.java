package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.action.UxmEconomyActions;
import com.uxplima.uxmessentials.api.action.UxmResult;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmEconomyQuery;
import com.uxplima.uxmessentials.api.view.UxmMoney;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpException;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class EconomyRoutes {

    private static final int TOP_CAP = 100;

    private EconomyRoutes() {}

    public static List<Route> of(UxmEssentialsApi api, ActionsFor actions) {
        return List.of(
                Route.of("GET", PREFIX + "/economy/currencies", Scopes.READ, request -> currencies(api)),
                Route.of("GET", PREFIX + "/economy/top", Scopes.READ, request -> top(api, request)),
                Route.of("GET", PREFIX + "/players/{uuid}/balance", Scopes.READ, request -> balance(api, request)),
                Route.of("GET", PREFIX + "/players/{uuid}/balances", Scopes.READ, request -> balances(api, request)),
                Route.of(
                        "GET", PREFIX + "/players/{uuid}/balance/afford", Scopes.READ, request -> afford(api, request)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/balance/deposit",
                        Scopes.WRITE,
                        request -> move(actions, request, UxmEconomyActions::deposit, UxmEconomyActions::deposit)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/balance/withdraw",
                        Scopes.WRITE,
                        request -> move(actions, request, UxmEconomyActions::withdraw, UxmEconomyActions::withdraw)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/balance/set",
                        Scopes.WRITE,
                        request -> move(actions, request, UxmEconomyActions::set, UxmEconomyActions::set)),
                Route.of("POST", PREFIX + "/economy/transfer", Scopes.WRITE, request -> transfer(actions, request)));
    }

    private static HttpResponse currencies(UxmEssentialsApi api) {
        return Json.ok(Views.strings(economy(api).currencies()));
    }

    private static HttpResponse top(UxmEssentialsApi api, RestRequest request) {
        UxmEconomyQuery economy = economy(api);
        int limit = Reads.limit(request, 10, TOP_CAP);
        Optional<String> currency = request.http().queryParam("currency");
        return Reads.list(
                Reads.await(currency.map(name -> economy.top(name, limit)).orElseGet(() -> economy.top(limit))),
                Views::baltopEntry);
    }

    private static HttpResponse afford(UxmEssentialsApi api, RestRequest request) {
        UxmEconomyQuery economy = economy(api);
        UUID playerId = request.uuidParameter("uuid");
        BigDecimal amount = amount(request);
        Optional<String> currency = request.http().queryParam("currency");

        JsonObject payload = Json.object();
        payload.addProperty("amount", amount);
        currency.ifPresent(name -> payload.addProperty("currency", name));
        payload.addProperty(
                "can-afford",
                Reads.await(currency.map(name -> economy.canAfford(playerId, amount, name))
                        .orElseGet(() -> economy.canAfford(playerId, amount))));
        return Json.ok(payload);
    }

    private static BigDecimal amount(RestRequest request) {
        String raw = request.http()
                .queryParam("amount")
                .orElseThrow(() -> new HttpException(HttpStatus.BAD_REQUEST, "pass the amount as ?amount="));
        try {
            BigDecimal amount = new BigDecimal(raw);
            if (amount.signum() < 0) {
                throw new HttpException(HttpStatus.BAD_REQUEST, "amount must not be negative: " + raw);
            }
            return amount;
        } catch (NumberFormatException notANumber) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "amount is not a number: " + raw);
        }
    }

    private static HttpResponse balance(UxmEssentialsApi api, RestRequest request) {
        UxmEconomyQuery economy = economy(api);
        Optional<String> currency = request.http().queryParam("currency");
        if (currency.isEmpty()) {
            return Json.ok(Views.money(Reads.await(economy.balance(request.uuidParameter("uuid")))));
        }
        Optional<UxmMoney> held = Reads.await(economy.balance(request.uuidParameter("uuid"), currency.get()));
        return Reads.found(held, "currency named " + currency.get(), Views::money);
    }

    private static HttpResponse balances(UxmEssentialsApi api, RestRequest request) {
        return Reads.list(Reads.await(economy(api).balances(request.uuidParameter("uuid"))), Views::money);
    }

    private static HttpResponse move(ActionsFor actions, RestRequest request, Default asDefault, Named asNamed) {
        UxmEconomyActions economy = writes(actions, request);
        UUID playerId = request.uuidParameter("uuid");
        Body body = Body.of(request);
        BigDecimal amount = body.amount("amount");
        Optional<String> currency = body.optionalText("currency");

        return Writes.result(
                currency.map(name -> asNamed.apply(economy, playerId, amount, name))
                        .orElseGet(() -> asDefault.apply(economy, playerId, amount)),
                Views::money);
    }

    private static HttpResponse transfer(ActionsFor actions, RestRequest request) {
        UxmEconomyActions economy = writes(actions, request);
        Body body = Body.of(request);
        UUID from = body.uuid("from");
        UUID to = body.uuid("to");
        BigDecimal amount = body.amount("amount");
        Optional<String> currency = body.optionalText("currency");

        return Writes.outcome(currency.map(name -> economy.transfer(from, to, amount, name))
                .orElseGet(() -> economy.transfer(from, to, amount)));
    }

    private static UxmEconomyQuery economy(UxmEssentialsApi api) {
        return Reads.module(api.economy(), "economy");
    }

    private static UxmEconomyActions writes(ActionsFor actions, RestRequest request) {
        return Reads.module(actions.actingFor(request.caller()).economy(), "economy");
    }

    @FunctionalInterface
    private interface Default {
        CompletableFuture<UxmResult<UxmMoney>> apply(UxmEconomyActions economy, UUID playerId, BigDecimal amount);
    }

    @FunctionalInterface
    private interface Named {
        CompletableFuture<UxmResult<UxmMoney>> apply(
                UxmEconomyActions economy, UUID playerId, BigDecimal amount, String currency);
    }
}

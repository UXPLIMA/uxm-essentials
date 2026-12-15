package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.api.action.UxmNpcActions;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmNpcQuery;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class NpcRoutes {

    private NpcRoutes() {}

    public static List<Route> of(UxmEssentialsApi api, ActionsFor actions) {
        return List.of(
                Route.of("GET", PREFIX + "/npcs", Scopes.READ, request -> list(api, request)),
                Route.of("GET", PREFIX + "/npcs/{name}", Scopes.READ, request -> one(api, request)),
                Route.of("POST", PREFIX + "/npcs", Scopes.WRITE, request -> create(actions, request)),
                Route.of("POST", PREFIX + "/npcs/{name}/move", Scopes.WRITE, request -> move(actions, request)),
                Route.of("POST", PREFIX + "/npcs/{name}/skin", Scopes.WRITE, request -> skin(actions, request)),
                Route.of("POST", PREFIX + "/npcs/{name}/name", Scopes.WRITE, request -> displayName(actions, request)),
                Route.of("POST", PREFIX + "/npcs/{name}/command", Scopes.WRITE, request -> command(actions, request)),
                Route.of("POST", PREFIX + "/npcs/{name}/delete", Scopes.WRITE, request -> delete(actions, request)));
    }

    private static HttpResponse list(UxmEssentialsApi api, RestRequest request) {
        UxmNpcQuery query = Reads.module(api.npc(), "npc");
        return Reads.uuidQuery(request, "owner")
                .map(owner -> Reads.list(Reads.await(query.ownedBy(owner)), Views::npc))
                .orElseGet(() -> Reads.list(Reads.await(query.list()), Views::npc));
    }

    private static HttpResponse one(UxmEssentialsApi api, RestRequest request) {
        UxmNpcQuery query = Reads.module(api.npc(), "npc");
        return Reads.found(Reads.await(query.get(request.parameter("name"))), "npc", Views::npc);
    }

    private static HttpResponse create(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        return Writes.outcome(
                writes(actions, request).create(actor(body), body.text("name"), body.location("location")));
    }

    private static HttpResponse move(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        return Writes.outcome(writes(actions, request).move(actor(body), name(request), body.location("location")));
    }

    private static HttpResponse skin(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        UxmNpcActions writes = writes(actions, request);
        return Writes.outcome(body.optionalText("skin")
                .map(owner -> writes.setSkin(actor(body), name(request), owner))
                .orElseGet(() -> writes.clearSkin(actor(body), name(request))));
    }

    private static HttpResponse displayName(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        UxmNpcActions writes = writes(actions, request);
        String npc = name(request);
        if (body.flag("hidden", false)) {
            return Writes.outcome(writes.hideDisplayName(actor(body), npc));
        }
        return Writes.outcome(body.optionalText("name")
                .map(label -> writes.setDisplayName(actor(body), npc, label))
                .orElseGet(() -> writes.clearDisplayName(actor(body), npc)));
    }

    private static HttpResponse command(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        UxmNpcActions writes = writes(actions, request);
        return Writes.outcome(body.optionalText("command")
                .map(command -> writes.setClickCommand(actor(body), name(request), command))
                .orElseGet(() -> writes.clearClickCommand(actor(body), name(request))));
    }

    private static HttpResponse delete(ActionsFor actions, RestRequest request) {
        return Writes.outcome(writes(actions, request).delete(actor(Body.of(request)), name(request)));
    }

    private static String name(RestRequest request) {
        return request.parameter("name");
    }

    private static UUID actor(Body body) {
        return body.uuid("actor");
    }

    private static UxmNpcActions writes(ActionsFor actions, RestRequest request) {
        return Reads.module(actions.actingFor(request.caller()).npc(), "npc");
    }
}

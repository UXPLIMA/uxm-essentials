package com.uxplima.uxmessentials.rest.bridge;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.api.view.UxmIssuer;
import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmMoney;
import com.uxplima.uxmessentials.rest.view.Views;
import org.jspecify.annotations.Nullable;

public final class EventJson {

    private static final Set<String> NOT_FIELDS = Set.of("getHandlers", "getEventName", "isAsynchronous", "getClass");

    private static final Set<Class<?>> NOT_VALUES = Set.of(Player.class, OfflinePlayer.class);

    private EventJson() {}

    public static JsonObject of(UxmEvent event) {
        JsonObject json = new JsonObject();
        for (Method getter : fieldsOf(event.getClass())) {
            json.add(nameOf(getter), value(read(getter, event)));
        }
        return json;
    }

    public static List<Method> fieldsOf(Class<?> type) {
        List<Method> fields = new ArrayList<>();
        for (Method method : type.getMethods()) {
            if (isField(method)) {
                fields.add(method);
            }
        }
        fields.sort(Comparator.comparing(EventJson::nameOf));
        return fields;
    }

    private static boolean isField(Method method) {
        if (Modifier.isStatic(method.getModifiers()) || method.getParameterCount() > 0) {
            return false;
        }
        if (NOT_FIELDS.contains(method.getName()) || NOT_VALUES.contains(method.getReturnType())) {
            return false;
        }
        return method.getName().startsWith("get") || method.getName().startsWith("is");
    }

    public static String nameOf(Method getter) {
        String name = getter.getName();
        String stem = name.startsWith("get") ? name.substring(3) : name.substring(2);
        String field = EventNames.kebab(stem);
        return getter.getReturnType() == Duration.class ? field + "-seconds" : field;
    }

    public static boolean canRender(Class<?> type) {
        return type.isPrimitive()
                || type.isEnum()
                || type.isRecord()
                || CharSequence.class.isAssignableFrom(type)
                || Number.class.isAssignableFrom(type)
                || Boolean.class.isAssignableFrom(type)
                || Character.class.isAssignableFrom(type)
                || UUID.class.isAssignableFrom(type)
                || Instant.class.isAssignableFrom(type)
                || Duration.class.isAssignableFrom(type)
                || Optional.class.isAssignableFrom(type)
                || Collection.class.isAssignableFrom(type);
    }

    private static @Nullable Object read(Method getter, UxmEvent event) {
        try {
            return getter.invoke(event);
        } catch (IllegalAccessException | InvocationTargetException unreadable) {
            return null;
        }
    }

    private static JsonElement value(@Nullable Object raw) {
        return switch (raw) {
            case null -> JsonNull.INSTANCE;
            case CharSequence text -> new JsonPrimitive(text.toString());
            case Boolean flag -> new JsonPrimitive(flag);
            case Character letter -> new JsonPrimitive(letter.toString());
            case Number number -> new JsonPrimitive(number);
            case UUID id -> new JsonPrimitive(id.toString());
            case Enum<?> constant -> new JsonPrimitive(constant.name());
            case Instant when -> new JsonPrimitive(when.toString());
            case Duration length -> new JsonPrimitive(length.toSeconds());
            case Optional<?> maybe -> value(maybe.orElse(null));
            case UxmLocation location -> Views.location(location);
            case UxmMoney money -> Views.money(money);
            case UxmIssuer issuer -> Views.issuer(issuer);
            case Collection<?> items -> array(items);
            case Record parts -> components(parts);
            default -> JsonNull.INSTANCE;
        };
    }

    private static JsonElement array(Collection<?> items) {
        JsonArray array = new JsonArray();
        items.forEach(item -> array.add(value(item)));
        return array;
    }

    private static JsonElement components(Record parts) {
        JsonObject json = new JsonObject();
        for (RecordComponent component : parts.getClass().getRecordComponents()) {
            json.add(EventNames.kebab(capitalise(component.getName())), value(read(component, parts)));
        }
        return json;
    }

    private static @Nullable Object read(RecordComponent component, Record parts) {
        try {
            return component.getAccessor().invoke(parts);
        } catch (IllegalAccessException | InvocationTargetException unreadable) {
            return null;
        }
    }

    private static String capitalise(String name) {
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}

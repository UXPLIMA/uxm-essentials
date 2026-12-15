package com.uxplima.uxmessentials.rest.http;

@FunctionalInterface
public interface RestHandler {

    HttpResponse handle(RestRequest request);
}

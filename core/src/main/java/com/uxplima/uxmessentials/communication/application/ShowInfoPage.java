package com.uxplima.uxmessentials.communication.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.communication.domain.InfoPage;

public final class ShowInfoPage {

    private ShowInfoPage() {}

    public static InfoPageView view(InfoPage page, int requestedPage) {
        Objects.requireNonNull(page, "page");
        int pageCount = page.pageCount();
        int resolved = clamp(requestedPage, pageCount);
        List<String> slice = slice(page, resolved);
        return new InfoPageView(page.command(), slice, resolved, pageCount);
    }

    private static int clamp(int requested, int pageCount) {
        if (requested < 1) {
            return 1;
        }
        return Math.min(requested, pageCount);
    }

    private static List<String> slice(InfoPage page, int resolvedPage) {
        List<String> lines = page.lines();
        if (lines.isEmpty()) {
            return List.of();
        }
        int from = (resolvedPage - 1) * page.pageSize();
        int to = Math.min(from + page.pageSize(), lines.size());
        return List.copyOf(lines.subList(from, to));
    }
}

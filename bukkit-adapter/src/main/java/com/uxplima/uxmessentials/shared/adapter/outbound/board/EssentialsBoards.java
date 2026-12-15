package com.uxplima.uxmessentials.shared.adapter.outbound.board;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import java.util.logging.Logger;

import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardPresence;
import com.uxplima.uxmlib.board.BoardRecorder;
import com.uxplima.uxmlib.board.BoardSettings;
import com.uxplima.uxmlib.board.BoardStore;
import com.uxplima.uxmlib.board.BoardText;
import com.uxplima.uxmlib.board.Leaderboard;
import com.uxplima.uxmlib.board.SqlBoardStore;
import com.uxplima.uxmlib.board.Standings;
import com.uxplima.uxmlib.storage.sql.Database;

public final class EssentialsBoards {

    public record Built(Leaderboard leaderboard, BoardAnswers answers, BoardPresence presence, Standings standings) {}

    @FunctionalInterface
    public interface Seed {

        Map<UUID, Map<BoardPeriod, Long>> scores(Set<BoardPeriod> periods);
    }

    private final Map<String, Board> boards = new LinkedHashMap<>();
    private final Map<String, LongFunction<String>> shows = new LinkedHashMap<>();
    private final Map<String, HeldSnapshot> held = new LinkedHashMap<>();
    private final Map<String, Seed> seeds = new LinkedHashMap<>();
    private final AtomicReference<BoardRecorder> recorder = new AtomicReference<>();
    private final BoardSkins skins = new BoardSkins();
    private final BoardHeads heads = new BoardHeads();

    public void define(Board board) {
        define(board, Long::toString);
    }

    public void define(Board board, LongFunction<String> show) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(show, "show");
        if (boards.putIfAbsent(board.word(), board) != null) {
            throw new IllegalArgumentException("two modules define the board " + board.word());
        }
        shows.put(board.word(), show);
    }

    public void held(String word, Supplier<Map<UUID, Long>> source, boolean countedToo, LongFunction<String> show) {
        HeldSnapshot snapshot = new HeldSnapshot(source);
        held.put(word, snapshot);
        define(countedToo ? Board.counter(word).withAllTime(snapshot) : Board.snapshot(word, snapshot), show);
    }

    public void seed(String word, Seed seed) {
        Objects.requireNonNull(word, "word");
        Objects.requireNonNull(seed, "seed");
        seeds.put(word, seed);
    }

    public void add(UUID player, String word, long amount) {
        BoardRecorder current = recorder.get();
        Board board = boards.get(word);
        if (current != null && board != null) {
            current.add(player, board, amount);
        }
    }

    public void moved(UUID player, String word, long score) {
        HeldSnapshot snapshot = held.get(word);
        if (snapshot != null) {
            snapshot.set(player, score);
        }
    }

    public Map<String, LongFunction<String>> shows() {
        return Map.copyOf(shows);
    }

    public BoardSkins skins() {
        return skins;
    }

    public BoardHeads heads() {
        return heads;
    }

    public List<String> words() {
        return new ArrayList<>(boards.keySet());
    }

    public Optional<Built> build(
            Database database,
            String boardTable,
            String namesTable,
            Supplier<BoardSettings> settings,
            BoardText text,
            Executor async,
            Function<UUID, String> names,
            Logger logger) {
        if (boards.isEmpty()) {
            return Optional.empty();
        }
        Clock clock = Clock.systemUTC();
        SqlBoardStore store = new SqlBoardStore(database, boardTable, namesTable, logger);
        Leaderboard leaderboard = new Leaderboard(store, List.copyOf(boards.values()), names, settings, clock);
        seeds.forEach((word, seed) -> {
            Board board = boards.get(word);
            if (board != null) {
                int seeded = seed(store, leaderboard, board, seed, clock.millis());
                if (seeded > 0) {
                    logger.info("event=board_seeded board=" + word + " players=" + seeded);
                }
            }
        });
        Standings standings = new Standings(store, leaderboard);
        recorder.set(new BoardRecorder(store, leaderboard, standings, async, clock));
        BoardAnswers answers = new BoardAnswers(
                leaderboard, standings, text, () -> settings.get().emptyHead(), player -> Optional.empty(), skins::of);
        heads.answerFrom(answers);
        return Optional.of(new Built(leaderboard, answers, new BoardPresence(standings, store), standings));
    }

    static int seed(BoardStore store, Leaderboard leaderboard, Board board, Seed seed, long at) {
        Map<BoardPeriod, Long> windows = leaderboard.countedWindows(board);
        boolean started = windows.entrySet().stream()
                .anyMatch(open ->
                        !store.top(board, open.getKey(), open.getValue(), 1).isEmpty());
        if (windows.isEmpty() || started) {
            return 0;
        }
        int seeded = 0;
        for (Map.Entry<UUID, Map<BoardPeriod, Long>> player :
                seed.scores(windows.keySet()).entrySet()) {
            boolean scored = false;
            for (Map.Entry<BoardPeriod, Long> score : player.getValue().entrySet()) {
                Long window = windows.get(score.getKey());
                if (window != null && score.getValue() > 0) {
                    store.add(player.getKey(), board, Map.of(score.getKey(), window), score.getValue(), at);
                    scored = true;
                }
            }
            seeded += scored ? 1 : 0;
        }
        return seeded;
    }

    public void close() {
        recorder.set(null);
    }
}

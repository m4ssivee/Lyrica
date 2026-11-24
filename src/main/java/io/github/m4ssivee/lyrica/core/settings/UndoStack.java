package io.github.m4ssivee.lyrica.core.settings;

import java.util.ArrayDeque;
import java.util.Deque;

public final class UndoStack {
    private static final int LIMIT = 30;
    private final Deque<Look> looks = new ArrayDeque<>();

    public void record(Look before) {
        this.looks.push(before.copy());

        while (this.looks.size() > 30) {
            this.looks.removeLast();
        }
    }

    public Look undo() {
        return this.looks.poll();
    }

    public boolean isEmpty() {
        return this.looks.isEmpty();
    }

    public int size() {
        return this.looks.size();
    }

    public void clear() {
        this.looks.clear();
    }
}

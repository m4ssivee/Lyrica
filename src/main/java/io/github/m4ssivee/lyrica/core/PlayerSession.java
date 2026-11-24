package io.github.m4ssivee.lyrica.core;

public record PlayerSession(String app, String title, String artist, String status) {
    public boolean playing() {
        return "Playing".equalsIgnoreCase(this.status);
    }
}

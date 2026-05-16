package ru.samsung.gamestudio;

public class Target {

    float x;
    float y;
    float radius;
    float lifetime;
    float age;

    Target(float x, float y, float radius, float lifetime) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.lifetime = lifetime;
        this.age = 0f;
    }

    boolean isExpired() {
        return age >= lifetime;
    }

    float timeLeft() {
        return Math.max(0f, lifetime - age);
    }

    float lifetimeProgress() {
        return Math.min(1f, age / lifetime);
    }

    boolean contains(float px, float py) {
        float dx = px - x;
        float dy = py - y;
        return dx * dx + dy * dy <= radius * radius;
    }
}

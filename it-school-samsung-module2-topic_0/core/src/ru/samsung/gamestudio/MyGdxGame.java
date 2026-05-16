package ru.samsung.gamestudio;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

public class MyGdxGame extends ApplicationAdapter {

    private static final float WORLD_WIDTH = 1280f;
    private static final float WORLD_HEIGHT = 720f;

    private static final float INITIAL_RADIUS = 56f;
    private static final float MIN_RADIUS = 18f;
    private static final float RADIUS_SHRINK = 0.92f;

    private static final float INITIAL_LIFETIME = 2.2f;
    private static final float MIN_LIFETIME = 0.45f;
    private static final float LIFETIME_SHRINK = 0.94f;

    private static final int START_LIVES = 3;
    private static final float MARGIN = 48f;

    private enum State {
        MENU, PLAYING, GAME_OVER
    }

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;
    private Viewport viewport;

    private State state;
    private Target target;
    private int score;
    private int lives;
    private int bestScore;
    private float currentRadius;
    private float currentLifetime;
    private float spawnDelay;
    private float spawnTimer;
    private boolean waitingForSpawn;

    @Override
    public void create() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(1.4f);
        layout = new GlyphLayout();
        viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT);
        bestScore = 0;
        goToMenu();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    private final com.badlogic.gdx.math.Vector3 touchPoint = new com.badlogic.gdx.math.Vector3();

    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();
        viewport.apply();
        updateGame(delta);
        draw();
    }

    private void handleInput() {
        if (!Gdx.input.justTouched()) {
            return;
        }

        touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(touchPoint);
        float x = touchPoint.x;
        float y = touchPoint.y;

        switch (state) {
            case MENU:
                startGame();
                break;
            case PLAYING:
                handlePlayingTap(x, y);
                break;
            case GAME_OVER:
                goToMenu();
                break;
            default:
                break;
        }
    }

    private void updateGame(float delta) {
        handleInput();

        if (state != State.PLAYING) {
            return;
        }

        if (waitingForSpawn) {
            spawnTimer -= delta;
            if (spawnTimer <= 0f) {
                spawnTarget();
                waitingForSpawn = false;
            }
            return;
        }

        if (target == null) {
            spawnTarget();
            return;
        }

        target.age += delta;
        if (target.isExpired()) {
            onMiss();
        }
    }

    private void handlePlayingTap(float x, float y) {
        if (target == null || waitingForSpawn) {
            return;
        }

        if (target.contains(x, y)) {
            onHit();
        }
    }

    private void onHit() {
        score++;
        if (score > bestScore) {
            bestScore = score;
        }

        currentRadius = Math.max(MIN_RADIUS, currentRadius * RADIUS_SHRINK);
        currentLifetime = Math.max(MIN_LIFETIME, currentLifetime * LIFETIME_SHRINK);
        spawnDelay = Math.max(0.05f, spawnDelay * 0.97f);

        target = null;
        waitingForSpawn = true;
        spawnTimer = spawnDelay;
    }

    private void onMiss() {
        lives--;
        target = null;

        if (lives <= 0) {
            state = State.GAME_OVER;
            waitingForSpawn = false;
        } else {
            waitingForSpawn = true;
            spawnTimer = 0.4f;
        }
    }

    private void spawnTarget() {
        float r = currentRadius;
        float minX = MARGIN + r;
        float maxX = WORLD_WIDTH - MARGIN - r;
        float minY = MARGIN + r;
        float maxY = WORLD_HEIGHT - MARGIN - r;

        float x = MathUtils.random(minX, maxX);
        float y = MathUtils.random(minY, maxY);

        target = new Target(x, y, r, currentLifetime);
    }

    private void startGame() {
        state = State.PLAYING;
        score = 0;
        lives = START_LIVES;
        currentRadius = INITIAL_RADIUS;
        currentLifetime = INITIAL_LIFETIME;
        spawnDelay = 0.15f;
        target = null;
        waitingForSpawn = false;
        spawnTarget();
    }

    private void goToMenu() {
        state = State.MENU;
        target = null;
        waitingForSpawn = false;
    }

    private void draw() {
        Gdx.gl.glClearColor(0.08f, 0.09f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.setProjectionMatrix(viewport.getCamera().combined);

        drawBackgroundGrid();

        if (state == State.PLAYING && target != null && !waitingForSpawn) {
            drawTarget(target);
        }

        batch.begin();
        drawHud();
        drawCenterMessage();
        batch.end();
    }

    private void drawBackgroundGrid() {
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.14f, 0.16f, 0.22f, 1f);
        for (float x = 0; x <= WORLD_WIDTH; x += 80f) {
            shapes.line(x, 0, x, WORLD_HEIGHT);
        }
        for (float y = 0; y <= WORLD_HEIGHT; y += 80f) {
            shapes.line(0, y, WORLD_WIDTH, y);
        }
        shapes.end();
    }

    private void drawTarget(Target t) {
        float progress = t.lifetimeProgress();
        Color outer = new Color(0.95f, 0.35f, 0.28f, 1f - progress * 0.35f);
        Color mid = new Color(0.98f, 0.82f, 0.22f, 1f);
        Color inner = new Color(0.25f, 0.78f, 0.95f, 1f);

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(outer);
        shapes.circle(t.x, t.y, t.radius);

        shapes.setColor(mid);
        shapes.circle(t.x, t.y, t.radius * 0.68f);

        shapes.setColor(inner);
        shapes.circle(t.x, t.y, t.radius * 0.35f);

        shapes.setColor(0.12f, 0.13f, 0.18f, 0.55f);
        shapes.circle(t.x, t.y, t.radius * 0.12f);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(1f, 1f, 1f, 0.25f);
        shapes.circle(t.x, t.y, t.radius);
        shapes.end();
    }

    private void drawHud() {
        font.setColor(0.92f, 0.94f, 1f, 1f);
        drawText("Score: " + score, MARGIN, WORLD_HEIGHT - MARGIN);
        drawText("Lives: " + lives, MARGIN, WORLD_HEIGHT - MARGIN - 36f);
        drawText("Best: " + bestScore, WORLD_WIDTH - MARGIN, WORLD_HEIGHT - MARGIN, true);

        if (state == State.PLAYING) {
            drawText("Size: " + Math.round(currentRadius), WORLD_WIDTH - MARGIN, WORLD_HEIGHT - MARGIN - 36f, true);
            if (target != null && !waitingForSpawn) {
                drawText(String.format("%.1f s", target.timeLeft()),
                        WORLD_WIDTH / 2f, WORLD_HEIGHT - MARGIN, true, true);
            }
        }
    }

    private void drawCenterMessage() {
        switch (state) {
            case MENU:
                font.setColor(1f, 1f, 1f, 1f);
                drawText("POINT SHOOTER", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f + 60f, true, true);
                font.setColor(0.75f, 0.8f, 0.95f, 1f);
                drawText("Click targets before they disappear", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f + 10f, true, true);
                drawText("Each hit makes targets smaller and faster", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f - 30f, true, true);
                font.setColor(0.45f, 0.95f, 0.65f, 1f);
                drawText("Click to start", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f - 100f, true, true);
                break;
            case GAME_OVER:
                font.setColor(0.95f, 0.4f, 0.4f, 1f);
                drawText("GAME OVER", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f + 50f, true, true);
                font.setColor(1f, 1f, 1f, 1f);
                drawText("Score: " + score, WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f, true, true);
                if (score >= bestScore && score > 0) {
                    font.setColor(0.98f, 0.85f, 0.3f, 1f);
                    drawText("New high score!", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f - 40f, true, true);
                }
                font.setColor(0.75f, 0.8f, 0.95f, 1f);
                drawText("Click to return to menu", WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f - 100f, true, true);
                break;
            default:
                break;
        }
    }

    private void drawText(String text, float x, float y) {
        drawText(text, x, y, false, false);
    }

    private void drawText(String text, float x, float y, boolean rightAlign) {
        drawText(text, x, y, rightAlign, false);
    }

    private void drawText(String text, float x, float y, boolean rightAlign, boolean centerAlign) {
        layout.setText(font, text);
        float drawX = x;
        if (centerAlign) {
            drawX = x - layout.width / 2f;
        } else if (rightAlign) {
            drawX = x - layout.width;
        }
        font.draw(batch, layout, drawX, y);
    }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
    }
}

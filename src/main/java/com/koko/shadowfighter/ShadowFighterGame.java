package com.koko.shadowfighter;

import java.util.HashSet;
import java.util.Set;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class ShadowFighterGame extends Application {
    private static final double WIDTH = 960;
    private static final double HEIGHT = 540;
    private static final double GROUND = 438;
    private final Set<KeyCode> keys = new HashSet<>();
    private final Fighter player = new Fighter(260, Color.web("#28d7e5"));
    private final Fighter opponent = new Fighter(700, Color.web("#ff5268"));
    private boolean attackWasDown;
    private boolean jumpWasDown;
    private String message = "";
    private double messageTimer;

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(WIDTH, HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        StackPane root = new StackPane(canvas);
        Scene scene = new Scene(root, WIDTH, HEIGHT);
        scene.setOnKeyPressed(event -> keys.add(event.getCode()));
        scene.setOnKeyReleased(event -> keys.remove(event.getCode()));
        root.setFocusTraversable(true);
        root.requestFocus();

        new AnimationTimer() {
            private long previous;

            @Override
            public void handle(long now) {
                double dt = previous == 0 ? 0 : Math.min((now - previous) / 1_000_000_000.0, 0.04);
                previous = now;
                update(dt);
                render(gc);
            }
        }.start();

        stage.setTitle("Shadow Fighter — JavaFX");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
        root.requestFocus();
    }

    private void update(double dt) {
        if (player.health <= 0 || opponent.health <= 0) {
            if (keys.contains(KeyCode.R)) resetGame();
            return;
        }

        boolean left = keys.contains(KeyCode.A) || keys.contains(KeyCode.LEFT);
        boolean right = keys.contains(KeyCode.D) || keys.contains(KeyCode.RIGHT);
        player.vx = left == right ? 0 : (right ? 250 : -250);
        if (player.vx != 0) player.facing = player.vx > 0 ? 1 : -1;

        boolean jump = keys.contains(KeyCode.W) || keys.contains(KeyCode.UP);
        if (jump && !jumpWasDown && player.onGround) {
            player.vy = -480;
            player.onGround = false;
        }
        jumpWasDown = jump;

        boolean attack = keys.contains(KeyCode.F) || keys.contains(KeyCode.SPACE);
        if (attack && !attackWasDown && player.attackCooldown <= 0) {
            player.attackTimer = 0.28;
            player.attackCooldown = 0.48;
            if (Math.abs(opponent.x - player.x) < 112 && player.facing == (opponent.x > player.x ? 1 : -1)) {
                opponent.health = Math.max(0, opponent.health - 12);
                showMessage("HIT!");
            }
        }
        attackWasDown = attack;

        // A simple opponent AI that approaches and occasionally attacks.
        double distance = player.x - opponent.x;
        opponent.facing = distance >= 0 ? 1 : -1;
        opponent.vx = Math.abs(distance) > 105 ? Math.signum(distance) * 125 : 0;
        opponent.attackCooldown -= dt;
        if (Math.abs(distance) < 105 && opponent.attackCooldown <= 0) {
            opponent.attackTimer = 0.25;
            opponent.attackCooldown = 1.0;
            player.health = Math.max(0, player.health - 8);
            showMessage("BLOCK? Keep moving!");
        }

        move(player, dt);
        move(opponent, dt);
        player.attackTimer = Math.max(0, player.attackTimer - dt);
        opponent.attackTimer = Math.max(0, opponent.attackTimer - dt);
        player.attackCooldown = Math.max(0, player.attackCooldown - dt);
        opponent.walkTime += dt * (Math.abs(opponent.vx) > 0 ? 9 : 0);
        player.walkTime += dt * (Math.abs(player.vx) > 0 ? 10 : 0);
        if (messageTimer > 0) messageTimer -= dt;
    }

    private void move(Fighter fighter, double dt) {
        fighter.x += fighter.vx * dt;
        fighter.x = Math.max(65, Math.min(WIDTH - 65, fighter.x));
        fighter.y += fighter.vy * dt;
        fighter.vy += 1200 * dt;
        if (fighter.y >= GROUND) {
            fighter.y = GROUND;
            fighter.vy = 0;
            fighter.onGround = true;
        }
    }

    private void render(GraphicsContext gc) {
        gc.setFill(Color.web("#101522"));
        gc.fillRect(0, 0, WIDTH, HEIGHT);
        gc.setFill(Color.web("#202b43"));
        gc.fillOval(85, 55, 190, 190);
        gc.setFill(Color.web("#182238"));
        gc.fillOval(125, 92, 110, 110);
        gc.setFill(Color.web("#172033"));
        for (int i = 0; i < 9; i++) {
            double x = i * 125;
            double h = 70 + (i % 3) * 25;
            gc.fillRect(x, GROUND - h, 75, h);
            gc.setFill(Color.web("#26334d"));
            gc.fillRect(x + 12, GROUND - h + 14, 8, 8);
            gc.fillRect(x + 38, GROUND - h + 14, 8, 8);
            gc.setFill(Color.web("#172033"));
        }
        gc.setFill(Color.web("#343b4e"));
        gc.fillRect(0, GROUND, WIDTH, HEIGHT - GROUND);
        gc.setFill(Color.web("#59647b"));
        gc.fillRect(0, GROUND, WIDTH, 5);

        drawHealthBar(gc, 42, 34, player.health, player.color, "PLAYER");
        drawHealthBar(gc, WIDTH - 342, 34, opponent.health, opponent.color, "SHADOW");
        drawFighter(gc, player);
        drawFighter(gc, opponent);

        gc.setFill(Color.WHITE);
        gc.setFont(javafx.scene.text.Font.font("SansSerif", 14));
        gc.fillText("A / D or ← / →  Move     W / ↑  Jump     F / SPACE  Attack", 255, 512);
        if (messageTimer > 0) {
            gc.setFill(Color.web("#ffe27a"));
            gc.setFont(javafx.scene.text.Font.font("SansSerif", 24));
            gc.fillText(message, WIDTH / 2 - 100, 105);
        }
        if (player.health <= 0 || opponent.health <= 0) {
            gc.setFill(Color.rgb(0, 0, 0, 0.65));
            gc.fillRect(0, 0, WIDTH, HEIGHT);
            gc.setFill(Color.WHITE);
            gc.setFont(javafx.scene.text.Font.font("SansSerif", 38));
            gc.fillText(player.health <= 0 ? "SHADOW WINS" : "YOU WIN!", 355, 245);
            gc.setFont(javafx.scene.text.Font.font("SansSerif", 20));
            gc.fillText("Press R to play again", 375, 285);
        }
    }

    private void drawHealthBar(GraphicsContext gc, double x, double y, double health, Color color, String label) {
        double width = 300;
        gc.setFill(Color.web("#080b12"));
        gc.fillRoundRect(x, y, width, 24, 10, 10);
        gc.setFill(color);
        gc.fillRoundRect(x + 3, y + 3, (width - 6) * health / 100.0, 18, 8, 8);
        gc.setFill(Color.WHITE);
        gc.setFont(javafx.scene.text.Font.font("SansSerif", 12));
        gc.fillText(label, x, y - 7);
    }

    // Draws an animated, image-like fighter from JavaFX vector shapes; no asset files are required.
    private void drawFighter(GraphicsContext gc, Fighter f) {
        double bob = f.onGround && Math.abs(f.vx) > 0 ? Math.sin(f.walkTime) * 4 : 0;
        gc.save();
        gc.translate(f.x, f.y + bob);
        gc.scale(f.facing, 1);
        gc.setFill(Color.rgb(0, 0, 0, 0.35));
        gc.fillOval(-38, -5, 76, 14);

        gc.setStroke(Color.web("#11131b"));
        gc.setLineWidth(15);
        gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        double step = f.onGround ? Math.sin(f.walkTime) * 11 : 0;
        gc.strokeLine(-9, -42, -15 + step, -8);
        gc.strokeLine(9, -42, 15 - step, -8);
        gc.setStroke(f.color.darker());
        gc.setLineWidth(12);
        gc.strokeLine(-15 + step, -8, -20 + step, -2);
        gc.strokeLine(15 - step, -8, 20 - step, -2);

        gc.setFill(Color.web("#161923"));
        gc.fillRoundRect(-21, -92, 42, 55, 15, 15);
        gc.setFill(f.color);
        gc.fillRoundRect(-18, -88, 36, 27, 10, 10);
        gc.setFill(Color.web("#11131b"));
        gc.fillOval(-16, -124, 32, 34);
        gc.setFill(f.color.brighter());
        gc.fillRoundRect(-16, -111, 32, 7, 5, 5);

        gc.setStroke(Color.web("#11131b"));
        gc.setLineWidth(13);
        gc.strokeLine(-18, -80, -31, -54);
        gc.setStroke(f.color);
        gc.setLineWidth(10);
        if (f.attackTimer > 0) {
            gc.strokeLine(18, -80, 52, -75);
            gc.setFill(Color.web("#f4f4f4"));
            gc.fillOval(44, -84, 19, 19);
        } else {
            gc.strokeLine(18, -80, 30, -57);
            gc.setFill(Color.web("#f4f4f4"));
            gc.fillOval(22, -63, 16, 16);
        }
        gc.restore();
    }

    private void showMessage(String text) {
        message = text;
        messageTimer = 0.45;
    }

    private void resetGame() {
        player.health = 100;
        opponent.health = 100;
        player.x = 260;
        opponent.x = 700;
        player.y = opponent.y = GROUND;
        player.vx = opponent.vx = player.vy = opponent.vy = 0;
        message = "";
    }

    private static final class Fighter {
        double x;
        double y = GROUND;
        double vx;
        double vy;
        double health = 100;
        double attackTimer;
        double attackCooldown;
        double walkTime;
        double facing = 1;
        boolean onGround = true;
        final Color color;

        Fighter(double x, Color color) {
            this.x = x;
            this.color = color;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

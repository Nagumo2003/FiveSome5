package fighters;

import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.AlphaComposite;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import util.AssetLoader;
import util.GameMath;

public class Fighter {
    public static final int WIDTH = 180;
    public static final int HEIGHT = 270;
    public static final double GRAVITY = 0.92;
    public static final double FLOOR_Y = 690;

    private final FighterStats stats;
    private final boolean facingRightDefault;
    private boolean facingRight;
    private double x;
    private double y = FLOOR_Y;
    private double vx;
    private double vy;
    private boolean moveLeft;
    private boolean moveRight;
    private boolean crouching;
    private boolean blocking;
    private boolean jumping;
    private boolean wasAttackApplied;
    private ActionType action = ActionType.IDLE;
    private ActionType previousAction = ActionType.IDLE;
    private int actionTimer;
    private int actionDuration;
    private int comboCounter;
    private long comboWindowUntil;
    private long stunUntil;
    private int health;
    private int mana;
    private int roundsWon;
    private boolean aiControlled;
    private BufferedImage sprite;
    private BufferedImage spriteSheet;
    private int sheetFrameWidth = 80;
    private int sheetFrameHeight = 120;
    private int sheetFrames = 4;
    private long lastManaTick;
    private long manaFullGlowUntil;
    private long manaSpentFlashUntil;
    private long specialCooldownUntil;
    private long ultimateCooldownUntil;
    private long actionStartedAt;
    private long transitionUntil;
    private ActionType transitionFrom = ActionType.IDLE;
    private final Map<ActionType, List<BufferedImage>> stateFrames = new EnumMap<>(ActionType.class);

    public Fighter(FighterStats stats, double x, boolean facingRightDefault, String spritePath) {
        this.stats = stats;
        this.x = x;
        this.facingRightDefault = facingRightDefault;
        this.health = stats.maxHealth;
        this.facingRight = facingRightDefault;
        this.mana = Math.max(stats.specialCost, stats.maxMana / 2 + 5);
        this.sprite = AssetLoader.loadImage(spritePath, WIDTH, HEIGHT);
        String safeName = stats.name.toLowerCase().replace(" ", "_");
        String stateRoot = "assets/states/" + safeName;
        String sheetPath = spritePath.replace("/sprites/", "/sheets/").replace(".png", "_sheet.png");
        this.spriteSheet = AssetLoader.loadRawImage(sheetPath);
        if (spriteSheet != null && spriteSheet.getWidth() >= 4) {
            sheetFrames = Math.max(1, spriteSheet.getWidth() / Math.max(1, spriteSheet.getHeight()));
            sheetFrameWidth = Math.max(1, spriteSheet.getWidth() / sheetFrames);
            sheetFrameHeight = spriteSheet.getHeight();
        }
        loadStateFrames(stateRoot);
        this.lastManaTick = System.currentTimeMillis();
        this.manaFullGlowUntil = 0;
        this.manaSpentFlashUntil = 0;
        this.actionStartedAt = System.currentTimeMillis();
        this.transitionUntil = 0;
        this.specialCooldownUntil = 0;
        this.ultimateCooldownUntil = 0;
        this.actionStartedAt = System.currentTimeMillis();
        this.transitionUntil = 0;
    }

    public void resetForRound(double spawnX) {
        resetPositionOnly(spawnX);
        this.health = stats.maxHealth;
        this.mana = Math.max(stats.specialCost, stats.maxMana / 2 + 5);
        this.specialCooldownUntil = 0;
        this.ultimateCooldownUntil = 0;
    }

    public void resetPositionOnly(double spawnX) {
        this.x = spawnX;
        this.y = FLOOR_Y;
        this.vx = 0;
        this.vy = 0;
        this.moveLeft = false;
        this.moveRight = false;
        this.crouching = false;
        this.blocking = false;
        this.jumping = false;
        this.action = ActionType.IDLE;
        this.previousAction = ActionType.IDLE;
        this.actionTimer = 0;
        this.actionDuration = 0;
        this.stunUntil = 0;
        this.wasAttackApplied = false;
        this.comboCounter = 0;
        this.comboWindowUntil = 0;
        this.lastManaTick = System.currentTimeMillis();
        this.manaFullGlowUntil = 0;
        this.manaSpentFlashUntil = 0;
    }

    public void update(long nowMs, int arenaWidth) {
        if (health <= 0) {
            setAction(ActionType.KO, Math.max(actionTimer, 120));
            vx = 0;
        }
        boolean stunned = nowMs < stunUntil;
        if (moveLeft && !moveRight) facingRight = false;
        if (moveRight && !moveLeft) facingRight = true;
        if (stunned) {
            moveLeft = false;
            moveRight = false;
            blocking = false;
            crouching = false;
        }

        if (actionTimer > 0) {
            actionTimer--;
            if (actionTimer == 0 && health > 0) {
                if (y < FLOOR_Y) {
                    setAction(ActionType.JUMP, 0);
                } else if (crouching) {
                    setAction(ActionType.CROUCH, 0);
                } else if (moveLeft || moveRight) {
                    setAction(ActionType.WALK, 0);
                } else {
                    setAction(ActionType.IDLE, 0);
                }
                wasAttackApplied = false;
            }
        }

        if (!stunned && !isLockedInAction()) {
            vx *= 0.82;
            if (Math.abs(vx) < 0.35) vx = 0;
            if (moveLeft) vx -= stats.speed;
            if (moveRight) vx += stats.speed;
            if (vx != 0 && y >= FLOOR_Y && !crouching) {
                setAction(ActionType.WALK, 0);
            } else if (y >= FLOOR_Y && !crouching && !blocking) {
                setAction(ActionType.IDLE, 0);
            }
            if (blocking && y >= FLOOR_Y) setAction(ActionType.BLOCK, 0);
            if (crouching && y >= FLOOR_Y) setAction(ActionType.CROUCH, 0);
        }

        x += vx;
        vy += GRAVITY;
        y += vy;
        if (y >= FLOOR_Y) {
            y = FLOOR_Y;
            vy = 0;
            jumping = false;
            if (action == ActionType.JUMP && actionTimer <= 0) setAction(ActionType.IDLE, 0);
        }

        x = GameMath.clamp(x, 20, arenaWidth - WIDTH - 20);
        if ((x <= 20 || x >= arenaWidth - WIDTH - 20) && Math.abs(vx) > 0.2) vx *= 0.35;
        if (comboWindowUntil < nowMs) comboCounter = 0;

        if (nowMs - lastManaTick >= 200) {
            int ticks = (int) ((nowMs - lastManaTick) / 200);
            restoreMana(ticks);
            lastManaTick += ticks * 200L;
        }
        if (mana >= stats.maxMana) {
            manaFullGlowUntil = Math.max(manaFullGlowUntil, nowMs + 120);
        }
    }

    public boolean canAct(long nowMs) {
        return health > 0 && nowMs >= stunUntil && !isLockedInAction();
    }

    public void jump(long nowMs) {
        if (canAct(nowMs) && !jumping && y >= FLOOR_Y) {
            vy = -14.0;
            jumping = true;
            setAction(ActionType.JUMP, 10);
        }
    }

    public void startMoveLeft(boolean v) { this.moveLeft = v; }
    public void startMoveRight(boolean v) { this.moveRight = v; }
    public void setCrouching(boolean v) { this.crouching = v; }
    public void setBlocking(boolean v) { this.blocking = v; }

    public AttackResult lightAttack(long nowMs) {
        return beginAttack(nowMs, ActionType.LIGHT, stats.lightDamage, 18, 45, 0, 12, 0, 0, 3,
                "Jab", false, false, 0, 0);
    }

    public AttackResult heavyAttack(long nowMs) {
        return beginAttack(nowMs, ActionType.HEAVY, stats.heavyDamage, 24, 55, 0, 20, 0, 0, 4,
                "Heavy Smash", false, false, 0, 0);
    }

    public AttackResult kickAttack(long nowMs) {
        return beginAttack(nowMs, ActionType.KICK, stats.kickDamage, 20, 55, 0, 16, 5, 0, 5,
                "Kick", false, false, 0, 0);
    }

    public AttackResult specialAttack(long nowMs) {
        if (nowMs < specialCooldownUntil) return null;
        AttackResult result = beginAttack(nowMs, ActionType.SPECIAL, stats.specialDamage, 28,
                stats.specialRange, stats.specialStunMs, stats.specialKnockback, stats.specialLift,
                stats.specialCost, 0, stats.specialName, true, false, stats.specialManaRefundOnHit,
                stats.specialCooldownMs);
        if (result != null) specialCooldownUntil = nowMs + stats.specialCooldownMs;
        return result;
    }

    public AttackResult ultimateAttack(long nowMs) {
        if (nowMs < ultimateCooldownUntil) return null;
        AttackResult result = beginAttack(nowMs, ActionType.ULTIMATE, stats.ultimateDamage, 36,
                stats.ultimateRange, stats.ultimateStunMs, stats.ultimateKnockback, stats.ultimateLift,
                stats.ultimateCost, 0, stats.ultimateName, false, true, stats.ultimateManaRefundOnHit,
                stats.ultimateCooldownMs);
        if (result != null) ultimateCooldownUntil = nowMs + stats.ultimateCooldownMs;
        return result;
    }

    private AttackResult beginAttack(long nowMs, ActionType type, int damage, int duration, int range,
                                     int stunMs, int knockbackX, int liftY, int manaCost, int manaGain,
                                     String attackName, boolean specialMove, boolean ultimateMove,
                                     int bonusManaOnHit, int cooldownMs) {
        if (!canAct(nowMs)) return null;
        if (manaCost > 0 && mana < manaCost) return null;
        if (manaCost > 0) {
            mana = Math.max(0, mana - manaCost);
            manaSpentFlashUntil = nowMs + 280;
        }
        if (manaGain > 0) restoreMana(manaGain);
        setAction(type, duration);
        wasAttackApplied = false;
        comboCounter = (comboWindowUntil >= nowMs) ? comboCounter + 1 : 1;
        comboWindowUntil = nowMs + 900;
        int bonus = Math.min(4, Math.max(0, comboCounter - 1)) * 2;
        int comboBoost = Math.min(18, Math.max(0, comboCounter - 1) * 3);
        return new AttackResult(damage + bonus, range, stunMs, knockbackX + comboBoost, liftY, this,
                attackName, specialMove, ultimateMove, bonusManaOnHit);
    }

    public void restoreMana(int amount) {
        if (amount <= 0) return;
        int before = mana;
        mana = Math.min(stats.maxMana, mana + amount);
        if (mana >= stats.maxMana && before < stats.maxMana) {
            manaFullGlowUntil = System.currentTimeMillis() + 650;
        }
    }

    public Rectangle getBodyBox() {
        return new Rectangle((int) x + 24, (int) y + 28, WIDTH - 48, HEIGHT - 34);
    }

    public Rectangle getAttackBox(int range) {
        int attackY = (int) y + 72;
        if (isFacingRight()) {
            return new Rectangle((int) x + WIDTH - 8, attackY, range, 35);
        }
        return new Rectangle((int) x - range + 8, attackY, range, 35);
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    public void faceOpponent(Fighter opponent) {
        if (opponent == null) return;
        facingRight = getCenterX() <= opponent.getCenterX();
    }

    public int getActionProgress() {
        return switch (action) {
            case LIGHT -> 12;
            case HEAVY -> 16;
            case KICK -> 14;
            case SPECIAL -> 18;
            case ULTIMATE -> 24;
            default -> 10;
        };
    }

    public void markAttackApplied() {
        wasAttackApplied = true;
    }

    public void takeHit(int damage, int stunMs, int knockbackX, int liftY, boolean hitFromRight, long nowMs) {
        if (blocking && y >= FLOOR_Y) {
            damage = Math.max(1, damage / 3);
            stunMs = 0;
            knockbackX = Math.max(4, knockbackX / 3);
            liftY = 0;
            restoreMana(3);
        }
        health -= damage;
        int direction = hitFromRight ? 1 : -1;
        vx = direction * knockbackX;
        if (liftY > 0 && y >= FLOOR_Y) {
            vy = -liftY;
            jumping = true;
        }
        if (health <= 0) {
            health = 0;
            setAction(ActionType.KO, 120);
        } else {
            setAction(ActionType.HURT, 14);
            stunUntil = Math.max(stunUntil, nowMs + Math.max(130, stunMs / 3));
        }
        if (stunMs > 0) {
            stunUntil = Math.max(stunUntil, nowMs + stunMs);
        }
    }


    private void setAction(ActionType newAction, int duration) {
        long now = System.currentTimeMillis();
        if (newAction != action) {
            previousAction = action;
            transitionFrom = action;
            transitionUntil = now + 110;
            actionStartedAt = now;
        }
        action = newAction;
        actionTimer = duration;
        actionDuration = Math.max(1, duration);
    }

    public void draw(Graphics2D g2, int groundY) {
        long now = System.currentTimeMillis();
        BufferedImage frame = currentFrame();
        Graphics2D local = (Graphics2D) g2.create();
        long transitionLeft = Math.max(0L, transitionUntil - now);
        int drawY = (int) y;
        if (action == ActionType.KICK) drawY -= 6;
        if (action == ActionType.ULTIMATE) drawY -= 10;

        int bobOffset = animationBobOffset(now);
        drawY += bobOffset;

        if (action == ActionType.SPECIAL || action == ActionType.ULTIMATE || action == ActionType.HEAVY) {
            drawAfterImage(local, frame, drawY, now);
        }

        if (transitionLeft > 0 && transitionFrom != action) {
            BufferedImage previousFrame = frameForAction(transitionFrom, now - 50L, true);
            Composite oldComposite = local.getComposite();
            float alpha = Math.min(0.35f, (float) transitionLeft / 110.0f * 0.35f);
            local.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            AffineTransform oldGhost = local.getTransform();
            applyPoseTransform(local, now - 40L, drawY, transitionFrom);
            drawFrame(local, previousFrame, drawY);
            local.setTransform(oldGhost);
            local.setComposite(oldComposite);
        }

        AffineTransform old = local.getTransform();
        applyPoseTransform(local, now, drawY, action);
        drawFrame(local, frame, drawY);
        local.setTransform(old);

        if (action == ActionType.SPECIAL) {
            local.setColor(new Color(90, 180, 255, 70));
            local.fillOval((int) x - 8, drawY + 25, WIDTH + 16, HEIGHT - 40);
        }
        if (action == ActionType.ULTIMATE) {
            local.setColor(new Color(255, 210, 70, 90));
            local.drawOval((int) x - 14, drawY - 6, WIDTH + 28, HEIGHT + 18);
            local.drawOval((int) x - 24, drawY - 14, WIDTH + 48, HEIGHT + 34);
        }
        local.setColor(new Color(255,255,255,220));
        local.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 22));
        local.drawString(stats.name, (int)x - 2, (int)y - 10 + bobOffset);
        if (action == ActionType.BLOCK) {
            local.setColor(new Color(120, 200, 255, 120));
            Rectangle body = getBodyBox();
            local.fillRect(body.x, body.y + bobOffset, body.width, body.height);
        }
        if (isManaFull()) {
            int pulse = 70 + (int) (40 * Math.abs(Math.sin(System.currentTimeMillis() / 180.0)));
            local.setColor(new Color(70, 180, 255, pulse));
            local.drawOval((int) x - 10, (int) y - 10 + bobOffset, WIDTH + 20, HEIGHT + 20);
            local.drawOval((int) x - 18, (int) y - 18 + bobOffset, WIDTH + 36, HEIGHT + 36);
        } else if (System.currentTimeMillis() < manaSpentFlashUntil) {
            local.setColor(new Color(120, 220, 255, 90));
            local.fillOval((int) x + 8, (int) y + 10 + bobOffset, WIDTH - 16, HEIGHT - 8);
        }
        if (isStunned(System.currentTimeMillis())) {
            local.setColor(new Color(255, 230, 80));
            local.drawString("STUN", (int)x + 26, (int)y - 28 + bobOffset);
        }
        local.setColor(new Color(110, 215, 255));
        local.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 18));
        local.drawString("MP " + mana + "/" + stats.maxMana, (int)x + 10, (int)y + HEIGHT + 18 + bobOffset);
        local.dispose();
    }

    private void drawFrame(Graphics2D local, BufferedImage frame, int drawY) {
        if (isFacingRight()) {
            local.drawImage(frame, (int) x, drawY, WIDTH, HEIGHT, null);
        } else {
            AffineTransform old = local.getTransform();
            local.translate(x + WIDTH, 0);
            local.scale(-1, 1);
            local.drawImage(frame, 0, drawY, WIDTH, HEIGHT, null);
            local.setTransform(old);
        }
    }

    private void drawAfterImage(Graphics2D local, BufferedImage frame, int drawY, long now) {
        int direction = isFacingRight() ? -1 : 1;
        Composite oldComposite = local.getComposite();
        for (int i = 1; i <= 2; i++) {
            float alpha = action == ActionType.ULTIMATE ? (0.22f - i * 0.05f) : (0.16f - i * 0.04f);
            if (alpha <= 0f) continue;
            int offset = direction * i * (action == ActionType.ULTIMATE ? 18 : 12);
            local.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            if (isFacingRight()) {
                local.drawImage(frame, (int) x + offset, drawY, WIDTH, HEIGHT, null);
            } else {
                AffineTransform old = local.getTransform();
                local.translate(x + WIDTH + offset, 0);
                local.scale(-1, 1);
                local.drawImage(frame, 0, drawY, WIDTH, HEIGHT, null);
                local.setTransform(old);
            }
        }
        local.setComposite(oldComposite);
    }

    private void applyPoseTransform(Graphics2D local, long now, int drawY, ActionType poseAction) {
        double sx = 1.0;
        double sy = 1.0;
        double tx = 0.0;
        double ty = 0.0;
        double progress = actionProgress(now);
        switch (poseAction) {
            case IDLE -> ty = Math.sin(now / 170.0) * 2.0;
            case WALK -> {
                ty = Math.sin(now / 95.0) * 4.0;
                sx = 1.0 + Math.abs(Math.sin(now / 95.0)) * 0.03;
            }
            case LIGHT -> {
                sx = 1.0 + progress * 0.05;
                sy = 1.0 - progress * 0.03;
                tx = (isFacingRight() ? 1 : -1) * progress * 8.0;
            }
            case HEAVY -> {
                double windup = progress < 0.45 ? progress / 0.45 : 1.0 - ((progress - 0.45) / 0.55);
                sx = 1.0 + Math.max(0.0, windup) * 0.09;
                sy = 1.0 - Math.max(0.0, windup) * 0.05;
                tx = (isFacingRight() ? 1 : -1) * (progress < 0.45 ? -8.0 : 14.0) * Math.abs(windup);
            }
            case KICK -> {
                sx = 1.0 + progress * 0.08;
                sy = 1.0 - progress * 0.07;
                ty = -progress * 8.0;
                tx = (isFacingRight() ? 1 : -1) * progress * 12.0;
            }
            case SPECIAL -> {
                sx = 1.0 + progress * 0.12;
                sy = 1.0 - progress * 0.06;
                tx = (isFacingRight() ? 1 : -1) * progress * 10.0;
                ty = -Math.sin(progress * Math.PI) * 6.0;
            }
            case ULTIMATE -> {
                double pulse = Math.sin(now / 55.0) * 0.025;
                sx = 1.02 + pulse + progress * 0.10;
                sy = 1.0 - pulse - progress * 0.04;
                tx = (isFacingRight() ? 1 : -1) * progress * 12.0;
                ty = -8.0 * Math.sin(progress * Math.PI);
            }
            case HURT -> {
                sx = 0.96;
                sy = 1.03;
                tx = (isFacingRight() ? -1 : 1) * 6.0;
            }
            case BLOCK -> {
                sx = 0.97;
                sy = 1.02;
                tx = (isFacingRight() ? -1 : 1) * 4.0;
            }
            case CROUCH -> {
                sy = 0.88;
                ty = 22.0;
            }
            case JUMP -> ty = -4.0;
            case KO -> {
                sy = 0.90;
                ty = 20.0;
            }
        }
        local.translate(tx, ty);
        local.translate(x + WIDTH / 2.0, drawY + HEIGHT / 2.0);
        local.scale(sx, sy);
        local.translate(-(x + WIDTH / 2.0), -(drawY + HEIGHT / 2.0));
    }

    private int animationBobOffset(long now) {
        if (action == ActionType.IDLE) return (int) Math.round(Math.sin(now / 170.0) * 2.0);
        if (action == ActionType.WALK) return (int) Math.round(Math.sin(now / 95.0) * 4.0);
        return 0;
    }

    private double actionProgress(long now) {
        if (action == ActionType.IDLE || action == ActionType.WALK || action == ActionType.BLOCK || action == ActionType.CROUCH) {
            return 0.5 + 0.5 * Math.sin((now - actionStartedAt) / 120.0);
        }
        if (actionDuration <= 0) return 0.0;
        double raw = Math.min(1.0, Math.max(0.0, (now - actionStartedAt) / (double) Math.max(1, actionDuration * 16L)));
        return 0.5 - 0.5 * Math.cos(raw * Math.PI);
    }

    private void loadStateFrames(String stateRoot) {
        for (ActionType type : ActionType.values()) {
            List<BufferedImage> loaded = AssetLoader.loadAnimationFrames(stateRoot + "/" + type.name().toLowerCase());
            if (!loaded.isEmpty()) {
                stateFrames.put(type, loaded);
            }
        }
        if (!stateFrames.isEmpty() || spriteSheet == null || sheetFrameWidth <= 0 || sheetFrameHeight <= 0) return;
        int framesAvailable = Math.max(1, Math.min(sheetFrames, spriteSheet.getWidth() / Math.max(1, sheetFrameWidth)));
        seedActionFrames(ActionType.IDLE, sequenceFor(framesAvailable, 0, 1, 0, 2));
        seedActionFrames(ActionType.WALK, sequenceFor(framesAvailable, 0, 1, 2, 3, 2, 1));
        seedActionFrames(ActionType.LIGHT, sequenceFor(framesAvailable, 0, 1, 2, 3, 2, 1));
        seedActionFrames(ActionType.HEAVY, sequenceFor(framesAvailable, 0, 0, 1, 2, 3, 3, 2, 1));
        seedActionFrames(ActionType.KICK, sequenceFor(framesAvailable, 0, 1, 2, 3, 3, 2, 1));
        seedActionFrames(ActionType.SPECIAL, sequenceFor(framesAvailable, 1, 2, 3, 3, 2, 1));
        seedActionFrames(ActionType.ULTIMATE, sequenceFor(framesAvailable, 1, 2, 3, 3, 3, 2, 1, 0));
        seedActionFrames(ActionType.HURT, sequenceFor(framesAvailable, 2, 1, 0, 0));
        seedActionFrames(ActionType.BLOCK, sequenceFor(framesAvailable, 1, 2, 1));
        seedActionFrames(ActionType.CROUCH, sequenceFor(framesAvailable, 0, 1));
        seedActionFrames(ActionType.JUMP, sequenceFor(framesAvailable, 1, 2, 3));
        seedActionFrames(ActionType.KO, sequenceFor(framesAvailable, framesAvailable - 1));
    }

    private void seedActionFrames(ActionType type, int[] sequence) {
        List<BufferedImage> frames = new ArrayList<>();
        for (int index : sequence) {
            frames.add(spriteSheet.getSubimage(index * sheetFrameWidth, 0, sheetFrameWidth, sheetFrameHeight));
        }
        stateFrames.put(type, frames);
    }

    private BufferedImage currentFrame() {
        return frameForAction(action, System.currentTimeMillis(), false);
    }

    private BufferedImage frameForAction(ActionType targetAction, long now, boolean usePreviousPhase) {
        List<BufferedImage> frames = stateFrames.get(targetAction);
        if (frames != null && !frames.isEmpty()) {
            long elapsed = Math.max(0L, now - (usePreviousPhase ? Math.max(0L, actionStartedAt - 70L) : actionStartedAt));
            int index;
            switch (targetAction) {
                case WALK -> index = loopFrame(frames.size(), elapsed, 82);
                case LIGHT -> index = stagedFrame(frames.size(), elapsed, 28);
                case HEAVY -> index = stagedFrame(frames.size(), elapsed, 34);
                case KICK -> index = stagedFrame(frames.size(), elapsed, 30);
                case SPECIAL -> index = stagedFrame(frames.size(), elapsed, 36);
                case ULTIMATE -> index = stagedFrame(frames.size(), elapsed, 44);
                case HURT -> index = stagedFrame(frames.size(), elapsed, 34);
                case BLOCK -> index = holdFrame(frames.size(), elapsed, 80);
                case CROUCH -> index = holdFrame(frames.size(), elapsed, 120);
                case JUMP -> index = holdFrame(frames.size(), elapsed, 90);
                case KO -> index = frames.size() - 1;
                default -> index = loopFrame(frames.size(), elapsed, 165);
            }
            return frames.get(Math.max(0, Math.min(frames.size() - 1, index)));
        }
        if (spriteSheet == null || sheetFrameWidth <= 0 || sheetFrameHeight <= 0) return sprite;
        int framesAvailable = Math.max(1, Math.min(sheetFrames, spriteSheet.getWidth() / Math.max(1, sheetFrameWidth)));
        long elapsed = Math.max(0L, now - (usePreviousPhase ? Math.max(0L, actionStartedAt - 70L) : actionStartedAt));
        int index;
        switch (targetAction) {
            case WALK -> index = loopFrame(sequenceFor(framesAvailable, 0, 1, 2, 3, 2, 1), elapsed, 82, framesAvailable);
            case LIGHT -> index = stagedFrame(sequenceFor(framesAvailable, 0, 1, 2, 3, 2, 1), elapsed, 28, framesAvailable);
            case HEAVY -> index = stagedFrame(sequenceFor(framesAvailable, 0, 0, 1, 2, 3, 3, 2, 1), elapsed, 34, framesAvailable);
            case KICK -> index = stagedFrame(sequenceFor(framesAvailable, 0, 1, 2, 3, 3, 2, 1), elapsed, 30, framesAvailable);
            case SPECIAL -> index = stagedFrame(sequenceFor(framesAvailable, 1, 2, 3, 3, 2, 1), elapsed, 36, framesAvailable);
            case ULTIMATE -> index = stagedFrame(sequenceFor(framesAvailable, 1, 2, 3, 3, 3, 2, 1, 0), elapsed, 44, framesAvailable);
            case HURT -> index = stagedFrame(sequenceFor(framesAvailable, 2, 1, 0, 0), elapsed, 34, framesAvailable);
            case BLOCK -> index = holdFrame(sequenceFor(framesAvailable, 1, 2, 1), elapsed, 80, framesAvailable);
            case CROUCH -> index = holdFrame(sequenceFor(framesAvailable, 0, 1), elapsed, 120, framesAvailable);
            case JUMP -> index = holdFrame(sequenceFor(framesAvailable, 1, 2, 3), elapsed, 90, framesAvailable);
            case KO -> index = safeFrame(framesAvailable - 1, framesAvailable);
            default -> index = loopFrame(sequenceFor(framesAvailable, 0, 1, 0, 2), elapsed, 165, framesAvailable);
        }
        return spriteSheet.getSubimage(index * sheetFrameWidth, 0, sheetFrameWidth, sheetFrameHeight);
    }

    private int[] sequenceFor(int framesAvailable, int... desired) {
        int[] out = new int[desired.length];
        for (int i = 0; i < desired.length; i++) out[i] = safeFrame(desired[i], framesAvailable);
        return out;
    }

    private int loopFrame(int[] sequence, long elapsed, int msPerFrame, int framesAvailable) {
        int idx = (int) ((elapsed / Math.max(1, msPerFrame)) % sequence.length);
        return safeFrame(sequence[idx], framesAvailable);
    }

    private int loopFrame(int frameCount, long elapsed, int msPerFrame) {
        if (frameCount <= 1) return 0;
        return (int) ((elapsed / Math.max(1, msPerFrame)) % frameCount);
    }

    private int stagedFrame(int[] sequence, long elapsed, int msPerFrame, int framesAvailable) {
        int idx = Math.min(sequence.length - 1, Math.max(0, (int) (elapsed / Math.max(1, msPerFrame))));
        return safeFrame(sequence[idx], framesAvailable);
    }

    private int stagedFrame(int frameCount, long elapsed, int msPerFrame) {
        return Math.min(Math.max(0, frameCount - 1), Math.max(0, (int) (elapsed / Math.max(1, msPerFrame))));
    }

    private int holdFrame(int[] sequence, long elapsed, int msPerFrame, int framesAvailable) {
        int idx = Math.min(sequence.length - 1, Math.max(0, (int) (elapsed / Math.max(1, msPerFrame))));
        return safeFrame(sequence[idx], framesAvailable);
    }

    private int holdFrame(int frameCount, long elapsed, int msPerFrame) {
        return Math.min(Math.max(0, frameCount - 1), Math.max(0, (int) (elapsed / Math.max(1, msPerFrame))));
    }

    private int safeFrame(int desired, int framesAvailable) {
        return Math.max(0, Math.min(framesAvailable - 1, desired));
    }

    public void heal(int amount) {
        if (amount <= 0) return;
        health = Math.min(stats.maxHealth, health + amount);
    }

    public void refillMana(int amount) {
        restoreMana(amount);
    }

    public void resetCooldowns() {
        specialCooldownUntil = 0;
        ultimateCooldownUntil = 0;
    }

    public boolean isLockedInAction() {
        return action == ActionType.LIGHT || action == ActionType.HEAVY || action == ActionType.KICK
            || action == ActionType.SPECIAL || action == ActionType.ULTIMATE || action == ActionType.HURT;
    }

    public boolean isAlive() { return health > 0; }
    public boolean isBlocking() { return blocking; }
    public boolean isCrouching() { return crouching; }
    public boolean isStunned(long nowMs) { return nowMs < stunUntil; }
    public String getName() { return stats.name; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return stats.maxHealth; }
    public int getMana() { return mana; }
    public int getMaxMana() { return stats.maxMana; }
    public int getSpecialCost() { return stats.specialCost; }
    public int getUltimateCost() { return stats.ultimateCost; }
    public int getRoundsWon() { return roundsWon; }
    public boolean isManaFull() { return mana >= stats.maxMana; }
    public boolean isSpecialReady() { return mana >= stats.specialCost && System.currentTimeMillis() >= specialCooldownUntil; }
    public boolean isUltimateReady() { return mana >= stats.ultimateCost && System.currentTimeMillis() >= ultimateCooldownUntil; }
    public long getManaFullGlowUntil() { return manaFullGlowUntil; }
    public void addRoundWin() { roundsWon++; }
    public void clearRounds() { roundsWon = 0; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getCenterX() { return x + WIDTH / 2.0; }
    public boolean isAiControlled() { return aiControlled; }
    public void setAiControlled(boolean aiControlled) { this.aiControlled = aiControlled; }
    public int getComboCounter() { return comboCounter; }
    public String getSpecialName() { return stats.specialName; }
    public String getUltimateName() { return stats.ultimateName; }
    public String getSpecialTag() { return stats.specialTag; }
    public String getUltimateTag() { return stats.ultimateTag; }
    public long getSpecialCooldownRemaining(long nowMs) { return Math.max(0, specialCooldownUntil - nowMs); }
    public long getUltimateCooldownRemaining(long nowMs) { return Math.max(0, ultimateCooldownUntil - nowMs); }
}

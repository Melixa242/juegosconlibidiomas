package io.github.some_juego;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;

/**
 * Personaje principal Lex con animaciones via SpriteSheet (TextureAtlas).
 *
 * Atlas esperado (characters/lex.atlas):
 *   lex_idle_0..3     → idle loop
 *   lex_walk_0..5     → walk loop
 *   lex_attack_0..4   → attack (once)
 *   lex_celebrate_0..5→ celebrate (once)
 *   lex_hurt_0..2     → hurt (once)
 */
public class LexCharacter {

    public enum State { IDLE, WALK, ATTACK, CELEBRATE, HURT }

    private TextureAtlas atlas;
    private Animation<TextureRegion> idleAnim, walkAnim, attackAnim, celebrateAnim, hurtAnim;
    private State currentState = State.IDLE;
    private float stateTime = 0f;
    private boolean facingRight = true;

    public Vector2 position = new Vector2(100, 80);
    public static final int W = 96, H = 128;

    public LexCharacter() {
        atlas = new TextureAtlas("characters/lex.atlas");
        idleAnim      = new Animation<>(0.12f, atlas.findRegions("lex_idle"),      Animation.PlayMode.LOOP);
        walkAnim      = new Animation<>(0.08f, atlas.findRegions("lex_walk"),      Animation.PlayMode.LOOP);
        attackAnim    = new Animation<>(0.07f, atlas.findRegions("lex_attack"),    Animation.PlayMode.NORMAL);
        celebrateAnim = new Animation<>(0.10f, atlas.findRegions("lex_celebrate"), Animation.PlayMode.NORMAL);
        hurtAnim      = new Animation<>(0.09f, atlas.findRegions("lex_hurt"),      Animation.PlayMode.NORMAL);
    }

    public void update(float delta) {
        stateTime += delta;
        if (currentState == State.ATTACK    && attackAnim.isAnimationFinished(stateTime))    setState(State.IDLE);
        if (currentState == State.CELEBRATE && celebrateAnim.isAnimationFinished(stateTime)) setState(State.IDLE);
        if (currentState == State.HURT      && hurtAnim.isAnimationFinished(stateTime))      setState(State.IDLE);
    }

    public void render(SpriteBatch batch) {
        TextureRegion frame = getFrame();
        float drawX = facingRight ? position.x : position.x + W;
        batch.draw(frame, drawX, position.y, 0, 0, W, H, facingRight ? 1f : -1f, 1f, 0f);
    }

    private TextureRegion getFrame() {
        switch (currentState) {
            case WALK:      return walkAnim.getKeyFrame(stateTime);
            case ATTACK:    return attackAnim.getKeyFrame(stateTime);
            case CELEBRATE: return celebrateAnim.getKeyFrame(stateTime);
            case HURT:      return hurtAnim.getKeyFrame(stateTime);
            default:        return idleAnim.getKeyFrame(stateTime);
        }
    }

    public void setState(State s) {
        if (currentState != s) { currentState = s; stateTime = 0f; }
    }

    public void setFacingRight(boolean r) { facingRight = r; }
    public void dispose() { atlas.dispose(); }
}

use std::panic::{catch_unwind, AssertUnwindSafe};

use jni::objects::{JClass, JString};
use jni::sys::{jint, jlong, jstring};
use jni::JNIEnv;
use murdoku_core::{
    generate_hint, generate_puzzle, validate_state, Difficulty, Placement, Puzzle, ENGINE_VERSION,
};

fn to_jstring(env: &mut JNIEnv, value: String) -> jstring {
    match env.new_string(value) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn error_json(msg: &str) -> String {
    serde_json::json!({ "error": msg }).to_string()
}

fn get_rust_string(env: &mut JNIEnv, s: &JString) -> Result<String, String> {
    env.get_string(s)
        .map(|js| js.into())
        .map_err(|e| format!("Erreur JNI lecture chaîne: {e}"))
}

#[no_mangle]
pub extern "system" fn Java_com_murdoku_game_engine_MurdokuNative_engineVersion(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    to_jstring(&mut env, ENGINE_VERSION.to_string())
}

#[no_mangle]
pub extern "system" fn Java_com_murdoku_game_engine_MurdokuNative_generatePuzzle(
    mut env: JNIEnv,
    _class: JClass,
    difficulty: jint,
    seed: jlong,
) -> jstring {
    let result = catch_unwind(AssertUnwindSafe(|| {
        let diff = Difficulty::from_code(difficulty);
        let puzzle = generate_puzzle(diff, seed as u64);
        serde_json::to_string(&puzzle).map_err(|e| format!("Erreur sérialisation: {e}"))
    }));

    let payload = match result {
        Ok(Ok(json)) => json,
        Ok(Err(e)) => error_json(&e),
        Err(_) => error_json("Erreur interne lors de la génération du puzzle."),
    };
    to_jstring(&mut env, payload)
}

#[no_mangle]
pub extern "system" fn Java_com_murdoku_game_engine_MurdokuNative_getHint(
    mut env: JNIEnv,
    _class: JClass,
    puzzle_json: JString,
    placements_json: JString,
) -> jstring {
    let p_str = match get_rust_string(&mut env, &puzzle_json) {
        Ok(s) => s,
        Err(e) => return to_jstring(&mut env, error_json(&e)),
    };
    let pl_str = match get_rust_string(&mut env, &placements_json) {
        Ok(s) => s,
        Err(e) => return to_jstring(&mut env, error_json(&e)),
    };

    let result = catch_unwind(AssertUnwindSafe(|| {
        let puzzle: Puzzle =
            serde_json::from_str(&p_str).map_err(|e| format!("Puzzle JSON invalide: {e}"))?;
        let placements: Vec<Placement> =
            serde_json::from_str(&pl_str).map_err(|e| format!("Placements JSON invalides: {e}"))?;
        let hint = generate_hint(&puzzle, &placements);
        serde_json::to_string(&hint).map_err(|e| format!("Erreur sérialisation indice: {e}"))
    }));

    let payload = match result {
        Ok(Ok(json)) => json,
        Ok(Err(e)) => error_json(&e),
        Err(_) => error_json("Erreur interne lors du calcul de l'indice."),
    };
    to_jstring(&mut env, payload)
}

#[no_mangle]
pub extern "system" fn Java_com_murdoku_game_engine_MurdokuNative_validateState(
    mut env: JNIEnv,
    _class: JClass,
    puzzle_json: JString,
    placements_json: JString,
) -> jstring {
    let p_str = match get_rust_string(&mut env, &puzzle_json) {
        Ok(s) => s,
        Err(e) => return to_jstring(&mut env, error_json(&e)),
    };
    let pl_str = match get_rust_string(&mut env, &placements_json) {
        Ok(s) => s,
        Err(e) => return to_jstring(&mut env, error_json(&e)),
    };

    let result = catch_unwind(AssertUnwindSafe(|| {
        let puzzle: Puzzle =
            serde_json::from_str(&p_str).map_err(|e| format!("Puzzle JSON invalide: {e}"))?;
        let placements: Vec<Placement> =
            serde_json::from_str(&pl_str).map_err(|e| format!("Placements JSON invalides: {e}"))?;
        let val = validate_state(&puzzle, &placements);
        serde_json::to_string(&val).map_err(|e| format!("Erreur sérialisation validation: {e}"))
    }));

    let payload = match result {
        Ok(Ok(json)) => json,
        Ok(Err(e)) => error_json(&e),
        Err(_) => error_json("Erreur interne lors de la validation."),
    };
    to_jstring(&mut env, payload)
}

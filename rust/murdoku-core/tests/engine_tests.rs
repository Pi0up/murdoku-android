use std::time::Instant;

use murdoku_core::{
    count_solutions, generate_hint, generate_puzzle, solver::verify_assignment, validate_state,
    Difficulty, Placement,
};

fn check_difficulty_batch(difficulty: Difficulty, count: u64) {
    let start = Instant::now();
    let mut total_clues = 0usize;
    for i in 0..count {
        let seed = 1000 * (difficulty as u64 + 1) + i * 37 + 13;
        let p = generate_puzzle(difficulty, seed);

        assert_eq!(p.size, difficulty.grid_size());
        assert_eq!(p.people.len(), p.size);
        assert!(p.people[p.victim_id].is_victim);
        assert_ne!(p.victim_id, p.murderer_id);

        // Verify solution satisfies every single rule and clue
        assert!(
            verify_assignment(&p, &p.solution),
            "Solution invalide pour {:?} seed={seed}",
            difficulty
        );

        // Verify victim shares room with exactly 1 suspect (the murderer)
        let mut in_victim_room = Vec::new();
        for pl in &p.solution {
            if p.cell(pl.row, pl.col).room_id == p.victim_room_id {
                in_victim_room.push(pl.person_id);
            }
        }
        assert_eq!(
            in_victim_room.len(),
            2,
            "La pièce de la victime doit contenir exactement 2 personnes ({:?} seed={seed})",
            difficulty
        );
        assert!(in_victim_room.contains(&p.victim_id));
        assert!(in_victim_room.contains(&p.murderer_id));

        // Verify strict uniqueness
        let n_sol = count_solutions(&p, 2);
        assert_eq!(
            n_sol, 1,
            "Solution non unique ({n_sol}) pour {:?} seed={seed}",
            difficulty
        );

        total_clues += p.clues.len();
    }
    let elapsed = start.elapsed();
    let avg_ms = elapsed.as_millis() as f64 / count as f64;
    let avg_clues = total_clues as f64 / count as f64;
    println!(
        "{:?}: {count} puzzles OK en {:?} ({avg_ms:.1} ms/puzzle, {avg_clues:.1} indices en moy.)",
        difficulty, elapsed
    );
}

#[test]
fn generate_20_easy() {
    check_difficulty_batch(Difficulty::Easy, 20);
}

#[test]
fn generate_20_medium() {
    check_difficulty_batch(Difficulty::Medium, 20);
}

#[test]
fn generate_20_hard() {
    check_difficulty_batch(Difficulty::Hard, 20);
}

#[test]
fn generate_20_expert() {
    check_difficulty_batch(Difficulty::Expert, 20);
}

#[test]
fn determinism_same_seed() {
    let a = generate_puzzle(Difficulty::Medium, 424242);
    let b = generate_puzzle(Difficulty::Medium, 424242);
    assert_eq!(a, b);
}

#[test]
fn hints_guide_to_full_solution() {
    let p = generate_puzzle(Difficulty::Medium, 777);
    let mut placed: Vec<Placement> = Vec::new();
    for _ in 0..p.size {
        let hint = generate_hint(&p, &placed);
        assert!(
            hint.kind == "deduction" || hint.kind == "reveal",
            "Indice inattendu: {:?}",
            hint
        );
        placed.push(Placement {
            person_id: hint.target_person.unwrap(),
            row: hint.target_row.unwrap(),
            col: hint.target_col.unwrap(),
        });
    }
    let val = validate_state(&p, &placed);
    assert!(val.is_solved, "Validation finale échouée: {:?}", val);
    assert_eq!(val.murderer_id, Some(p.murderer_id));
}

#[test]
fn validation_detects_conflicts_and_errors() {
    let p = generate_puzzle(Difficulty::Easy, 555);
    let first = p.solution[0];
    let second = p.solution[1];

    // Same row conflict
    let conflict_placements = vec![
        first,
        Placement {
            person_id: second.person_id,
            row: first.row,
            col: second.col,
        },
    ];
    let res = validate_state(&p, &conflict_placements);
    assert!(!res.is_valid);
    assert!(!res.is_solved);
    assert!(!res.conflicts.is_empty());

    // Wrong cell hint
    let hint = generate_hint(&p, &conflict_placements);
    assert_eq!(hint.kind, "error");
}

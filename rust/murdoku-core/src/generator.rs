use rand::seq::SliceRandom;
use rand::Rng;
use rand_chacha::ChaCha8Rng;
use rand::SeedableRng;

use crate::floorplan::generate_floorplan;
use crate::french::{format_clue_fr, generate_title_and_intro};
use crate::model::{Clue, ClueKind, Difficulty, Direction, Furniture, Puzzle};
use crate::solver::{
    clue_satisfied, count_solutions_with_masks, propagate, solve_pure_logic, BoardMasks,
};

struct CandidateClue {
    kind: ClueKind,
    weight: f64,
}

fn collect_candidate_clues<R: Rng>(
    rng: &mut R,
    difficulty: Difficulty,
    size: usize,
    num_rooms: usize,
    cells: &[crate::model::Cell],
    pos: &[(usize, usize)],
    room_counts: &[usize],
    victim_id: usize,
) -> Vec<CandidateClue> {
    let temp_puzzle = Puzzle {
        seed: 0,
        difficulty,
        size,
        title: String::new(),
        intro: String::new(),
        rooms: vec![],
        cells: cells.to_vec(),
        people: vec![],
        clues: vec![],
        solution: vec![],
        murderer_id: 0,
        victim_id,
        victim_room_id: 0,
        deduction_tier: 0,
    };

    let mut candidates = Vec::new();
    let allow_row_col = difficulty == Difficulty::Easy;
    let forbid_victim_in_room = matches!(difficulty, Difficulty::Hard | Difficulty::Expert);
    let forbid_victim_furniture = difficulty == Difficulty::Expert;

    for p in 0..size {
        let (r, c) = pos[p];
        let rid = cells[r * size + c].room_id;
        let furn = cells[r * size + c].furniture;

        // InRoom
        if !(forbid_victim_in_room && p == victim_id) {
            let w = match difficulty {
                Difficulty::Easy => 3.4,
                Difficulty::Medium => 1.8,
                Difficulty::Hard => 0.9,
                Difficulty::Expert => 0.35,
            };
            candidates.push(CandidateClue {
                kind: ClueKind::InRoom {
                    person: p,
                    room_id: rid,
                },
                weight: w,
            });
        }

        // NotInRoom (avoid spamming all rooms)
        let mut other_rooms: Vec<usize> = (0..num_rooms).filter(|&or| or != rid).collect();
        other_rooms.shuffle(rng);
        let max_not_in_room = match difficulty {
            Difficulty::Easy => 1,
            Difficulty::Medium => 2,
            Difficulty::Hard => 3,
            Difficulty::Expert => 3,
        };
        for &or in other_rooms.iter().take(max_not_in_room) {
            let w = match difficulty {
                Difficulty::Easy => 0.8,
                Difficulty::Medium => 1.6,
                Difficulty::Hard => 2.1,
                Difficulty::Expert => 2.4,
            };
            candidates.push(CandidateClue {
                kind: ClueKind::NotInRoom {
                    person: p,
                    room_id: or,
                },
                weight: w,
            });
        }

        // OnFurniture (only non-empty furniture is fun/narrative)
        if furn != Furniture::Empty && !(forbid_victim_furniture && p == victim_id) {
            let w = match difficulty {
                Difficulty::Easy => 3.2,
                Difficulty::Medium => 2.0,
                Difficulty::Hard => 1.1,
                Difficulty::Expert => 0.45,
            };
            candidates.push(CandidateClue {
                kind: ClueKind::OnFurniture {
                    person: p,
                    furniture: furn,
                },
                weight: w,
            });
        }

        // NotOnFurniture (only for occupiable non-empty furniture that appears on the board)
        if matches!(difficulty, Difficulty::Medium | Difficulty::Hard | Difficulty::Expert) {
            let mut f_choices: Vec<Furniture> = Furniture::ALL_NON_EMPTY_OCCUPIABLE
                .into_iter()
                .filter(|&f| f != furn && cells.iter().any(|cell| cell.furniture == f))
                .collect();
            f_choices.shuffle(rng);
            for &f in f_choices.iter().take(2) {
                candidates.push(CandidateClue {
                    kind: ClueKind::NotOnFurniture {
                        person: p,
                        furniture: f,
                    },
                    weight: if difficulty == Difficulty::Expert {
                        1.8
                    } else {
                        1.1
                    },
                });
            }
        }

        // BesideFurniture (same room)
        for f in Furniture::ALL_BLOCKING
            .iter()
            .chain(Furniture::ALL_NON_EMPTY_OCCUPIABLE.iter())
        {
            let k = ClueKind::BesideFurniture {
                person: p,
                furniture: *f,
            };
            if clue_satisfied(&temp_puzzle, pos, room_counts, &k) {
                let w = match difficulty {
                    Difficulty::Easy => 2.5,
                    Difficulty::Medium => 2.1,
                    Difficulty::Hard => 1.6,
                    Difficulty::Expert => 1.3,
                };
                candidates.push(CandidateClue { kind: k, weight: w });
            }
        }

        // CompassOfFurniture (same room)
        for f in Furniture::ALL_BLOCKING
            .iter()
            .chain(Furniture::ALL_NON_EMPTY_OCCUPIABLE.iter())
        {
            for dir in Direction::ALL {
                let k = ClueKind::CompassOfFurniture {
                    person: p,
                    dir,
                    furniture: *f,
                };
                if clue_satisfied(&temp_puzzle, pos, room_counts, &k) {
                    let w = match difficulty {
                        Difficulty::Easy => 2.2,
                        Difficulty::Medium => 2.2,
                        Difficulty::Hard => 1.8,
                        Difficulty::Expert => 1.5,
                    };
                    candidates.push(CandidateClue { kind: k, weight: w });
                }
            }
        }

        // AloneInRoom
        if room_counts[rid] == 1 {
            let w = match difficulty {
                Difficulty::Easy => 1.0,
                Difficulty::Medium => 1.8,
                Difficulty::Hard => 2.4,
                Difficulty::Expert => 2.6,
            };
            candidates.push(CandidateClue {
                kind: ClueKind::AloneInRoom { person: p },
                weight: w,
            });
        }

        // InRow / InCol (Easy fallback anchor)
        if allow_row_col {
            candidates.push(CandidateClue {
                kind: ClueKind::InRow { person: p, row: r },
                weight: 0.75,
            });
            candidates.push(CandidateClue {
                kind: ClueKind::InCol { person: p, col: c },
                weight: 0.75,
            });
        }
    }

    // RoomPersonCount
    for rid in 0..num_rooms {
        let w = match difficulty {
            Difficulty::Easy => 0.8,
            Difficulty::Medium => 1.9,
            Difficulty::Hard => 2.5,
            Difficulty::Expert => 2.7,
        };
        candidates.push(CandidateClue {
            kind: ClueKind::RoomPersonCount {
                room_id: rid,
                count: room_counts[rid],
            },
            weight: w,
        });
    }

    // Binary clues between people
    for a in 0..size {
        for b in (a + 1)..size {
            let (ra, ca) = pos[a];
            let (rb, cb) = pos[b];
            let rida = cells[ra * size + ca].room_id;
            let ridb = cells[rb * size + cb].room_id;

            if rida == ridb {
                let w = match difficulty {
                    Difficulty::Easy => 1.8,
                    Difficulty::Medium => 2.1,
                    Difficulty::Hard => 2.6,
                    Difficulty::Expert => 2.8,
                };
                candidates.push(CandidateClue {
                    kind: ClueKind::SameRoom {
                        person_a: a,
                        person_b: b,
                    },
                    weight: w,
                });
            } else if matches!(difficulty, Difficulty::Medium | Difficulty::Hard | Difficulty::Expert)
            {
                let w = match difficulty {
                    Difficulty::Medium => 1.0,
                    Difficulty::Hard => 1.7,
                    Difficulty::Expert => 2.2,
                    _ => 0.5,
                };
                candidates.push(CandidateClue {
                    kind: ClueKind::DifferentRoom {
                        person_a: a,
                        person_b: b,
                    },
                    weight: w,
                });
            }

            if (ra as isize - rb as isize).abs() + (ca as isize - cb as isize).abs() == 1 {
                let w = match difficulty {
                    Difficulty::Easy => 1.6,
                    Difficulty::Medium => 2.0,
                    Difficulty::Hard => 2.7,
                    Difficulty::Expert => 2.9,
                };
                candidates.push(CandidateClue {
                    kind: ClueKind::AdjacentPeople {
                        person_a: a,
                        person_b: b,
                    },
                    weight: w,
                });
            }

            // RelativeDirection (keep row/col direction balanced, skip obvious far-away spam)
            let dir_r = if ra < rb {
                Direction::North
            } else {
                Direction::South
            };
            let dir_c = if ca < cb {
                Direction::West
            } else {
                Direction::East
            };
            let w_rel = match difficulty {
                Difficulty::Easy => 1.1,
                Difficulty::Medium => 1.8,
                Difficulty::Hard => 2.5,
                Difficulty::Expert => 2.8,
            };
            let (pa, pb, d_vert) = if rng.gen_bool(0.5) {
                (a, b, dir_r)
            } else {
                (
                    b,
                    a,
                    if dir_r == Direction::North {
                        Direction::South
                    } else {
                        Direction::North
                    },
                )
            };
            candidates.push(CandidateClue {
                kind: ClueKind::RelativeDirection {
                    person_a: pa,
                    person_b: pb,
                    dir: d_vert,
                },
                weight: w_rel,
            });
            let (pa2, pb2, d_horiz) = if rng.gen_bool(0.5) {
                (a, b, dir_c)
            } else {
                (
                    b,
                    a,
                    if dir_c == Direction::West {
                        Direction::East
                    } else {
                        Direction::West
                    },
                )
            };
            candidates.push(CandidateClue {
                kind: ClueKind::RelativeDirection {
                    person_a: pa2,
                    person_b: pb2,
                    dir: d_horiz,
                },
                weight: w_rel,
            });
        }
    }

    candidates
}

fn domain_sum(domains: &[u64]) -> usize {
    domains.iter().map(|d| d.count_ones() as usize).sum()
}

fn domain_solved(domains: &[u64]) -> bool {
    domains.iter().all(|d| d.count_ones() == 1)
}

fn attempt_generate(difficulty: Difficulty, seed: u64, sub_seed: u64) -> Option<Puzzle> {
    let mut rng = ChaCha8Rng::seed_from_u64(
        seed.wrapping_mul(0x9E37_79B9_7F4A_7C15)
            ^ sub_seed.wrapping_mul(0xBF58_476D_1CE4_E5B9),
    );

    let fp = generate_floorplan(&mut rng, difficulty);
    let size = fp.size;
    let num_rooms = fp.rooms.len();
    let masks = BoardMasks::from_cells(size, num_rooms, &fp.cells);

    let mut pos = vec![(0usize, 0usize); size];
    let mut room_counts = vec![0usize; num_rooms];
    for pl in &fp.solution {
        pos[pl.person_id] = (pl.row, pl.col);
        room_counts[fp.cells[pl.row * size + pl.col].room_id] += 1;
    }

    let mut pool = collect_candidate_clues(
        &mut rng,
        difficulty,
        size,
        num_rooms,
        &fp.cells,
        &pos,
        &room_counts,
        fp.victim_id,
    );
    pool.shuffle(&mut rng);

    let mut chosen: Vec<ClueKind> = Vec::new();
    let mut used = vec![false; pool.len()];
    let mut row_col_used = 0usize;

    let max_clues = size * 3 + 4;
    let mut cur_domains = vec![masks.occupiable_mask; size];
    let mut cur_sum = domain_sum(&cur_domains);

    // Greedy weighted selection maximizing domain reduction after propagation
    for _step in 0..max_clues {
        if domain_solved(&cur_domains) {
            break;
        }
        // Check uniqueness once domain is reasonably tight
        if cur_sum <= size * 2 + 2 && count_solutions_with_masks(&masks, &chosen, 2) == 1 {
            break;
        }

        let sample_limit = pool.len().min(match difficulty {
            Difficulty::Easy => 60,
            Difficulty::Medium => 70,
            Difficulty::Hard => 80,
            Difficulty::Expert => 90,
        });

        let mut best_idx: Option<usize> = None;
        let mut best_score = -1.0f64;
        let mut best_domains: Option<Vec<u64>> = None;
        let mut checked = 0usize;

        // Randomly sample unused candidates for speed and diversity
        let start_offset = rng.gen_range(0..pool.len().max(1));
        for k in 0..pool.len() {
            let idx = (start_offset + k) % pool.len();
            if used[idx] {
                continue;
            }
            let cand = &pool[idx];
            if matches!(cand.kind, ClueKind::InRow { .. } | ClueKind::InCol { .. })
                && row_col_used >= 1
            {
                continue;
            }
            // Prefer not stacking SameRoom / RoomPersonCount duplicates excessively
            if let ClueKind::RoomPersonCount { room_id, .. } = cand.kind {
                if chosen.iter().any(|c| matches!(c, ClueKind::RoomPersonCount { room_id: r, .. } if *r == room_id)) {
                    continue;
                }
            }

            let mut trial = chosen.clone();
            trial.push(cand.kind.clone());
            let mut trial_domains = cur_domains.clone();
            if propagate(&masks, &mut trial_domains, &trial).is_err() {
                continue;
            }
            let new_sum = domain_sum(&trial_domains);
            let reduction = cur_sum.saturating_sub(new_sum);

            let score = if reduction == 0 {
                0.05 * cand.weight
            } else {
                (reduction as f64) * cand.weight + rng.gen_range(0.0..0.35)
            };

            if score > best_score {
                best_score = score;
                best_idx = Some(idx);
                best_domains = Some(trial_domains);
            }

            checked += 1;
            if checked >= sample_limit && best_score > 0.5 {
                break;
            }
        }

        let Some(idx) = best_idx else {
            break;
        };
        if matches!(
            pool[idx].kind,
            ClueKind::InRow { .. } | ClueKind::InCol { .. }
        ) {
            row_col_used += 1;
        }
        used[idx] = true;
        chosen.push(pool[idx].kind.clone());
        cur_domains = best_domains.unwrap();
        cur_sum = domain_sum(&cur_domains);
    }

    // If still ambiguous, try adding remaining candidates strictly reducing solutions or domains
    if count_solutions_with_masks(&masks, &chosen, 2) != 1 {
        let mut remaining: Vec<usize> = (0..pool.len()).filter(|&i| !used[i]).collect();
        remaining.sort_by(|&a, &b| pool[b].weight.partial_cmp(&pool[a].weight).unwrap());
        for idx in remaining {
            if matches!(
                pool[idx].kind,
                ClueKind::InRow { .. } | ClueKind::InCol { .. }
            ) && row_col_used >= 1
            {
                continue;
            }
            let mut trial = chosen.clone();
            trial.push(pool[idx].kind.clone());
            let mut trial_domains = vec![masks.occupiable_mask; size];
            if propagate(&masks, &mut trial_domains, &trial).is_err() {
                continue;
            }
            let new_sum = domain_sum(&trial_domains);
            if new_sum < cur_sum || !trial.last().unwrap().is_unary() {
                chosen.push(pool[idx].kind.clone());
                cur_sum = new_sum;
                if matches!(
                    pool[idx].kind,
                    ClueKind::InRow { .. } | ClueKind::InCol { .. }
                ) {
                    row_col_used += 1;
                }
                if count_solutions_with_masks(&masks, &chosen, 2) == 1 {
                    break;
                }
            }
        }
    }

    if count_solutions_with_masks(&masks, &chosen, 2) != 1 {
        return None;
    }

    // Check Easy pure-logic requirement before pruning
    if difficulty == Difficulty::Easy && solve_pure_logic(&masks, &chosen).is_none() {
        return None;
    }

    // Redundancy pruning (random order so minimal sets stay varied)
    let mut order: Vec<usize> = (0..chosen.len()).collect();
    order.shuffle(&mut rng);
    let mut keep = vec![true; chosen.len()];

    for idx in order {
        keep[idx] = false;
        let subset: Vec<ClueKind> = chosen
            .iter()
            .enumerate()
            .filter_map(|(i, c)| if keep[i] { Some(c.clone()) } else { None })
            .collect();

        let still_ok = if difficulty == Difficulty::Easy {
            solve_pure_logic(&masks, &subset).is_some()
                && count_solutions_with_masks(&masks, &subset, 2) == 1
        } else {
            count_solutions_with_masks(&masks, &subset, 2) == 1
        };

        if !still_ok {
            keep[idx] = true;
        }
    }

    let final_kinds: Vec<ClueKind> = chosen
        .into_iter()
        .enumerate()
        .filter_map(|(i, c)| if keep[i] { Some(c) } else { None })
        .collect();

    // Compute final deduction tier
    let deduction_tier = solve_pure_logic(&masks, &final_kinds).unwrap_or(4);

    // Filter difficulty signature
    match difficulty {
        Difficulty::Easy => {
            if deduction_tier > 2 {
                return None;
            }
        }
        Difficulty::Expert => {
            if deduction_tier < 2 {
                return None;
            }
        }
        _ => {}
    }

    // Sort clues slightly nicely: unary/narrative anchors first on Easy, mixed on higher difficulties
    let mut final_kinds = final_kinds;
    if difficulty == Difficulty::Easy {
        final_kinds.sort_by_key(|k| match k {
            ClueKind::InRoom { .. } => 0,
            ClueKind::OnFurniture { .. } => 1,
            ClueKind::BesideFurniture { .. } | ClueKind::CompassOfFurniture { .. } => 2,
            ClueKind::InRow { .. } | ClueKind::InCol { .. } => 3,
            _ => 4,
        });
    } else {
        final_kinds.shuffle(&mut rng);
    }

    let clues: Vec<Clue> = final_kinds
        .into_iter()
        .enumerate()
        .map(|(id, kind)| {
            let related_persons = kind.related_persons();
            let related_rooms = kind.related_rooms();
            let text = format_clue_fr(&kind, &fp.people, &fp.rooms);
            Clue {
                id,
                kind,
                text,
                related_persons,
                related_rooms,
            }
        })
        .collect();

    let (title, intro) = generate_title_and_intro(seed);

    Some(Puzzle {
        seed,
        difficulty,
        size,
        title,
        intro,
        rooms: fp.rooms,
        cells: fp.cells,
        people: fp.people,
        clues,
        solution: fp.solution,
        murderer_id: fp.murderer_id,
        victim_id: fp.victim_id,
        victim_room_id: fp.victim_room_id,
        deduction_tier,
    })
}

pub fn generate_puzzle(difficulty: Difficulty, seed: u64) -> Puzzle {
    // Primary attempts with strict tier constraints
    for attempt in 0..120u64 {
        if let Some(p) = attempt_generate(difficulty, seed, attempt) {
            return p;
        }
    }

    // Relaxed fallback (still strictly unique solution and valid victim/murderer)
    for attempt in 120..300u64 {
        if let Some(p) = attempt_generate(
            if difficulty == Difficulty::Expert {
                Difficulty::Hard
            } else {
                difficulty
            },
            seed,
            attempt,
        ) {
            let mut p = p;
            p.difficulty = difficulty;
            return p;
        }
    }

    panic!("Impossible de générer un puzzle Murdoku valide pour la graine {seed}");
}

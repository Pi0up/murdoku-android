use rand::seq::SliceRandom;
use rand::Rng;

use crate::french::{build_people, pick_rooms, ROOM_CATALOG};
use crate::model::{Cell, Difficulty, Furniture, Person, Placement, Room};

pub struct GeneratedFloorPlan {
    pub size: usize,
    pub rooms: Vec<Room>,
    pub cells: Vec<Cell>,
    pub people: Vec<Person>,
    pub solution: Vec<Placement>,
    pub victim_id: usize,
    pub murderer_id: usize,
    pub victim_room_id: usize,
}

const DIRS: [(isize, isize); 4] = [(-1, 0), (1, 0), (0, -1), (0, 1)];

fn partition_grid<R: Rng>(rng: &mut R, size: usize, room_count: usize) -> Option<Vec<usize>> {
    let total = size * size;
    let min_room_size = 3;

    for _ in 0..80 {
        let mut assignment = vec![usize::MAX; total];
        let mut sizes = vec![0usize; room_count];
        let mut frontiers: Vec<Vec<usize>> = vec![Vec::new(); room_count];

        // Pick well-spread seeds
        let mut all_cells: Vec<usize> = (0..total).collect();
        all_cells.shuffle(rng);
        let mut seeds: Vec<usize> = Vec::with_capacity(room_count);
        for &cand in &all_cells {
            if seeds.len() == room_count {
                break;
            }
            let r = (cand / size) as isize;
            let c = (cand % size) as isize;
            let far_enough = seeds.iter().all(|&s| {
                let sr = (s / size) as isize;
                let sc = (s % size) as isize;
                (r - sr).abs() + (c - sc).abs() >= 2
            });
            if far_enough || seeds.len() < room_count {
                if far_enough {
                    seeds.push(cand);
                }
            }
        }
        if seeds.len() < room_count {
            for &cand in &all_cells {
                if seeds.len() == room_count {
                    break;
                }
                if !seeds.contains(&cand) {
                    seeds.push(cand);
                }
            }
        }

        for (rid, &seed) in seeds.iter().enumerate() {
            assignment[seed] = rid;
            sizes[rid] = 1;
            let r = (seed / size) as isize;
            let c = (seed % size) as isize;
            for (dr, dc) in DIRS {
                let nr = r + dr;
                let nc = c + dc;
                if nr >= 0 && nr < size as isize && nc >= 0 && nc < size as isize {
                    let nidx = nr as usize * size + nc as usize;
                    if assignment[nidx] == usize::MAX {
                        frontiers[rid].push(nidx);
                    }
                }
            }
        }

        let mut filled = room_count;
        let max_target = (total / room_count) + 3;
        let mut stalls = 0;

        while filled < total && stalls < 50 {
            // Bias slightly toward smaller rooms so rooms stay balanced
            let mut candidates: Vec<usize> = (0..room_count)
                .filter(|&rid| !frontiers[rid].is_empty() && sizes[rid] < max_target)
                .collect();
            if candidates.is_empty() {
                candidates = (0..room_count)
                    .filter(|&rid| !frontiers[rid].is_empty())
                    .collect();
            }
            if candidates.is_empty() {
                break;
            }

            candidates.sort_by_key(|&rid| sizes[rid]);
            let pick_pool = candidates.len().min(3);
            let rid = candidates[rng.gen_range(0..pick_pool)];

            let mut placed = false;
            while !frontiers[rid].is_empty() {
                let pos = rng.gen_range(0..frontiers[rid].len());
                let idx = frontiers[rid].swap_remove(pos);
                if assignment[idx] != usize::MAX {
                    continue;
                }
                assignment[idx] = rid;
                sizes[rid] += 1;
                filled += 1;
                let r = (idx / size) as isize;
                let c = (idx % size) as isize;
                for (dr, dc) in DIRS {
                    let nr = r + dr;
                    let nc = c + dc;
                    if nr >= 0 && nr < size as isize && nc >= 0 && nc < size as isize {
                        let nidx = nr as usize * size + nc as usize;
                        if assignment[nidx] == usize::MAX {
                            frontiers[rid].push(nidx);
                        }
                    }
                }
                placed = true;
                break;
            }
            if placed {
                stalls = 0;
            } else {
                stalls += 1;
            }
        }

        if filled == total && sizes.iter().all(|&s| s >= min_room_size) {
            return Some(assignment);
        }
    }
    None
}

pub fn generate_floorplan<R: Rng>(rng: &mut R, difficulty: Difficulty) -> GeneratedFloorPlan {
    let size = difficulty.grid_size();
    let room_count = difficulty.room_count();

    loop {
        let Some(room_map) = partition_grid(rng, size, room_count) else {
            continue;
        };

        let mut room_sizes = vec![0usize; room_count];
        for &rid in &room_map {
            room_sizes[rid] += 1;
        }

        // Try a few random permutations on this room layout to find one with a room containing exactly 2 people
        let mut chosen_perm: Option<(Vec<usize>, usize, usize, usize)> = None;
        for _ in 0..40 {
            let mut cols: Vec<usize> = (0..size).collect();
            cols.shuffle(rng);

            let mut people_in_room: Vec<Vec<usize>> = vec![Vec::new(); room_count];
            for row in 0..size {
                let col = cols[row];
                let rid = room_map[row * size + col];
                people_in_room[rid].push(row);
            }

            let pair_rooms: Vec<usize> = (0..room_count)
                .filter(|&rid| people_in_room[rid].len() == 2 && room_sizes[rid] >= 3)
                .collect();

            if !pair_rooms.is_empty() {
                let v_room = pair_rooms[rng.gen_range(0..pair_rooms.len())];
                let pair = &people_in_room[v_room];
                let (v_row, m_row) = if rng.gen_bool(0.5) {
                    (pair[0], pair[1])
                } else {
                    (pair[1], pair[0])
                };
                chosen_perm = Some((cols, v_room, v_row, m_row));
                break;
            }
        }

        let Some((cols, victim_room_id, v_row, m_row)) = chosen_perm else {
            continue;
        };

        let people = build_people(size);
        let victim_id = size - 1;

        // Assign rows to person ids: victim gets v_row, murderer gets a random suspect id
        let murderer_id = rng.gen_range(0..victim_id);
        let mut suspect_rows: Vec<usize> = (0..size).filter(|&r| r != v_row && r != m_row).collect();
        suspect_rows.shuffle(rng);

        let mut person_rows = vec![0usize; size];
        person_rows[victim_id] = v_row;
        person_rows[murderer_id] = m_row;
        let mut sr_iter = suspect_rows.into_iter();
        for pid in 0..victim_id {
            if pid != murderer_id {
                person_rows[pid] = sr_iter.next().unwrap();
            }
        }

        let mut occupied = vec![false; size * size];
        let mut solution = Vec::with_capacity(size);
        for pid in 0..size {
            let row = person_rows[pid];
            let col = cols[row];
            occupied[row * size + col] = true;
            solution.push(Placement {
                person_id: pid,
                row,
                col,
            });
        }

        let (rooms, catalog_indices) = pick_rooms(rng, room_count);

        // Populate furniture: occupied cells MUST be occupiable; unoccupied get ~30% blocking + varied occupiable decoys
        let mut cells = Vec::with_capacity(size * size);
        for r in 0..size {
            for c in 0..size {
                let idx = r * size + c;
                let rid = room_map[idx];
                let tpl = &ROOM_CATALOG[catalog_indices[rid]];
                let furniture = if occupied[idx] {
                    if rng.gen_bool(0.24) {
                        Furniture::Empty
                    } else {
                        tpl.occupiable_bias[rng.gen_range(0..tpl.occupiable_bias.len())]
                    }
                } else {
                    let roll: f64 = rng.gen();
                    if roll < 0.30 {
                        tpl.blocking_bias[rng.gen_range(0..tpl.blocking_bias.len())]
                    } else if roll < 0.56 {
                        Furniture::Empty
                    } else {
                        tpl.occupiable_bias[rng.gen_range(0..tpl.occupiable_bias.len())]
                    }
                };
                cells.push(Cell {
                    row: r,
                    col: c,
                    room_id: rid,
                    furniture,
                });
            }
        }

        return GeneratedFloorPlan {
            size,
            rooms,
            cells,
            people,
            solution,
            victim_id,
            murderer_id,
            victim_room_id,
        };
    }
}

use crate::french::coord_label;
use crate::model::{
    Cell, Clue, ClueKind, Direction, Furniture, HintResult, Placement, Puzzle, ValidationResult,
};

pub struct BoardMasks {
    pub size: usize,
    pub num_rooms: usize,
    pub full_mask: u64,
    pub occupiable_mask: u64,
    pub row_mask: [u64; 8],
    pub col_mask: [u64; 8],
    pub row_lt_mask: [u64; 8], // all rows < r
    pub row_gt_mask: [u64; 8], // all rows > r
    pub col_lt_mask: [u64; 8], // all cols < c
    pub col_gt_mask: [u64; 8], // all cols > c
    pub room_mask: Vec<u64>,
    pub furniture_mask: [u64; 11],
    pub beside_furniture_mask: [u64; 11],
    pub compass_furniture_mask: [[u64; 4]; 11],
    pub adj_mask: [u64; 64],
}

#[inline]
pub fn furniture_index(f: Furniture) -> usize {
    match f {
        Furniture::Empty => 0,
        Furniture::Chair => 1,
        Furniture::Carpet => 2,
        Furniture::Bed => 3,
        Furniture::Sofa => 4,
        Furniture::Window => 5,
        Furniture::Table => 6,
        Furniture::Plant => 7,
        Furniture::Bookshelf => 8,
        Furniture::Statue => 9,
        Furniture::Fireplace => 10,
    }
}

#[inline]
pub fn dir_index(d: Direction) -> usize {
    match d {
        Direction::North => 0,
        Direction::South => 1,
        Direction::East => 2,
        Direction::West => 3,
    }
}

impl BoardMasks {
    pub fn from_cells(size: usize, num_rooms: usize, cells: &[Cell]) -> Self {
        let total = size * size;
        let full_mask = if total == 64 {
            u64::MAX
        } else {
            (1u64 << total) - 1
        };

        let mut occupiable_mask = 0u64;
        let mut row_mask = [0u64; 8];
        let mut col_mask = [0u64; 8];
        let mut room_mask = vec![0u64; num_rooms];
        let mut furniture_mask = [0u64; 11];
        let mut beside_furniture_mask = [0u64; 11];
        let mut compass_furniture_mask = [[0u64; 4]; 11];
        let mut adj_mask = [0u64; 64];

        for r in 0..size {
            for c in 0..size {
                let idx = r * size + c;
                let bit = 1u64 << idx;
                let cell = &cells[idx];
                row_mask[r] |= bit;
                col_mask[c] |= bit;
                room_mask[cell.room_id] |= bit;
                furniture_mask[furniture_index(cell.furniture)] |= bit;
                if !cell.furniture.is_blocking() {
                    occupiable_mask |= bit;
                }

                for dir in Direction::ALL {
                    let (dr, dc) = dir.delta();
                    let nr = r as isize + dr;
                    let nc = c as isize + dc;
                    if nr >= 0 && nr < size as isize && nc >= 0 && nc < size as isize {
                        let nidx = nr as usize * size + nc as usize;
                        adj_mask[idx] |= 1u64 << nidx;
                    }
                }
            }
        }

        for r in 0..size {
            for c in 0..size {
                let idx = r * size + c;
                let cell = &cells[idx];
                let fi = furniture_index(cell.furniture);
                for dir in Direction::ALL {
                    let (dr, dc) = dir.delta();
                    let nr = r as isize + dr;
                    let nc = c as isize + dc;
                    if nr >= 0 && nr < size as isize && nc >= 0 && nc < size as isize {
                        let nidx = nr as usize * size + nc as usize;
                        if cells[nidx].room_id == cell.room_id {
                            let nbit = 1u64 << nidx;
                            beside_furniture_mask[fi] |= nbit;
                            compass_furniture_mask[fi][dir_index(dir)] |= nbit;
                        }
                    }
                }
            }
        }

        let mut row_lt_mask = [0u64; 8];
        let mut row_gt_mask = [0u64; 8];
        let mut col_lt_mask = [0u64; 8];
        let mut col_gt_mask = [0u64; 8];
        for i in 0..size {
            for j in 0..i {
                row_lt_mask[i] |= row_mask[j];
                col_lt_mask[i] |= col_mask[j];
            }
            for j in (i + 1)..size {
                row_gt_mask[i] |= row_mask[j];
                col_gt_mask[i] |= col_mask[j];
            }
        }

        BoardMasks {
            size,
            num_rooms,
            full_mask,
            occupiable_mask,
            row_mask,
            col_mask,
            row_lt_mask,
            row_gt_mask,
            col_lt_mask,
            col_gt_mask,
            room_mask,
            furniture_mask,
            beside_furniture_mask,
            compass_furniture_mask,
            adj_mask,
        }
    }

    pub fn unary_mask(&self, kind: &ClueKind) -> Option<(usize, u64)> {
        match *kind {
            ClueKind::InRoom { person, room_id } => Some((person, self.room_mask[room_id])),
            ClueKind::NotInRoom { person, room_id } => {
                Some((person, self.full_mask & !self.room_mask[room_id]))
            }
            ClueKind::OnFurniture { person, furniture } => {
                Some((person, self.furniture_mask[furniture_index(furniture)]))
            }
            ClueKind::NotOnFurniture { person, furniture } => Some((
                person,
                self.full_mask & !self.furniture_mask[furniture_index(furniture)],
            )),
            ClueKind::BesideFurniture { person, furniture } => Some((
                person,
                self.beside_furniture_mask[furniture_index(furniture)],
            )),
            ClueKind::CompassOfFurniture {
                person,
                dir,
                furniture,
            } => Some((
                person,
                self.compass_furniture_mask[furniture_index(furniture)][dir_index(dir)],
            )),
            ClueKind::InRow { person, row } => Some((person, self.row_mask[row])),
            ClueKind::InCol { person, col } => Some((person, self.col_mask[col])),
            _ => None,
        }
    }

    fn min_max_row(&self, domain: u64) -> (usize, usize) {
        let mut min_r = self.size;
        let mut max_r = 0;
        for r in 0..self.size {
            if domain & self.row_mask[r] != 0 {
                if r < min_r {
                    min_r = r;
                }
                max_r = r;
            }
        }
        (min_r, max_r)
    }

    fn min_max_col(&self, domain: u64) -> (usize, usize) {
        let mut min_c = self.size;
        let mut max_c = 0;
        for c in 0..self.size {
            if domain & self.col_mask[c] != 0 {
                if c < min_c {
                    min_c = c;
                }
                max_c = c;
            }
        }
        (min_c, max_c)
    }

    #[inline]
    pub fn cell_room_union(&self, domain: u64) -> u64 {
        let mut mask = 0u64;
        for &rm in &self.room_mask {
            if domain & rm != 0 {
                mask |= rm;
            }
        }
        mask
    }

    #[inline]
    pub fn confirmed_room(&self, domain: u64) -> Option<usize> {
        if domain == 0 {
            return None;
        }
        for (rid, &rm) in self.room_mask.iter().enumerate() {
            if (domain & !rm) == 0 {
                return Some(rid);
            }
        }
        None
    }

    #[inline]
    pub fn adj_union(&self, domain: u64) -> u64 {
        let mut d = domain;
        let mut out = 0u64;
        while d != 0 {
            let idx = d.trailing_zeros() as usize;
            out |= self.adj_mask[idx];
            d &= d - 1;
        }
        out
    }
}

pub fn apply_unary_clues(masks: &BoardMasks, domains: &mut [u64], clues: &[ClueKind]) -> bool {
    for clue in clues {
        if let Some((person, cmask)) = masks.unary_mask(clue) {
            domains[person] &= cmask;
            if domains[person] == 0 {
                return false;
            }
        }
    }
    true
}

/// Propagates constraints to a fixpoint.
/// Returns `Ok(max_tier)` where `1` = unary + naked singles, `2` = hidden singles + binary AC, `3` = room cardinality.
/// Returns `Err(())` on contradiction.
pub fn propagate(masks: &BoardMasks, domains: &mut [u64], clues: &[ClueKind]) -> Result<u8, ()> {
    let n = masks.size;
    let mut max_tier = 1u8;

    // Initial unary pass
    if !apply_unary_clues(masks, domains, clues) {
        return Err(());
    }

    loop {
        let mut changed = false;

        // Tier 1: Naked singles eliminate row & col from all others
        for p in 0..n {
            if domains[p] == 0 {
                return Err(());
            }
            if domains[p].count_ones() == 1 {
                let idx = domains[p].trailing_zeros() as usize;
                let r = idx / n;
                let c = idx % n;
                let excl = !(masks.row_mask[r] | masks.col_mask[c]);
                for q in 0..n {
                    if q != p {
                        let nd = domains[q] & excl;
                        if nd == 0 {
                            return Err(());
                        }
                        if nd != domains[q] {
                            domains[q] = nd;
                            changed = true;
                        }
                    }
                }
            }
        }
        if changed {
            continue;
        }

        // Tier 2a: Hidden singles by row and column
        for r in 0..n {
            let rm = masks.row_mask[r];
            let mut count = 0;
            let mut last_p = 0;
            for p in 0..n {
                if domains[p] & rm != 0 {
                    count += 1;
                    last_p = p;
                }
            }
            if count == 0 {
                return Err(());
            }
            if count == 1 {
                let nd = domains[last_p] & rm;
                if nd != domains[last_p] {
                    domains[last_p] = nd;
                    changed = true;
                    if max_tier < 2 {
                        max_tier = 2;
                    }
                }
            }
        }
        for c in 0..n {
            let cm = masks.col_mask[c];
            let mut count = 0;
            let mut last_p = 0;
            for p in 0..n {
                if domains[p] & cm != 0 {
                    count += 1;
                    last_p = p;
                }
            }
            if count == 0 {
                return Err(());
            }
            if count == 1 {
                let nd = domains[last_p] & cm;
                if nd != domains[last_p] {
                    domains[last_p] = nd;
                    changed = true;
                    if max_tier < 2 {
                        max_tier = 2;
                    }
                }
            }
        }

        // Tier 2b: Binary clue arc-consistency
        for clue in clues {
            match *clue {
                ClueKind::SameRoom { person_a, person_b } => {
                    let ua = masks.cell_room_union(domains[person_a]);
                    let ub = masks.cell_room_union(domains[person_b]);
                    let common = ua & ub;
                    if common == 0 {
                        return Err(());
                    }
                    let na = domains[person_a] & common;
                    let nb = domains[person_b] & common;
                    if na == 0 || nb == 0 {
                        return Err(());
                    }
                    if na != domains[person_a] {
                        domains[person_a] = na;
                        changed = true;
                        if max_tier < 2 {
                            max_tier = 2;
                        }
                    }
                    if nb != domains[person_b] {
                        domains[person_b] = nb;
                        changed = true;
                        if max_tier < 2 {
                            max_tier = 2;
                        }
                    }
                }
                ClueKind::DifferentRoom { person_a, person_b } => {
                    if let Some(ra) = masks.confirmed_room(domains[person_a]) {
                        let nb = domains[person_b] & !masks.room_mask[ra];
                        if nb == 0 {
                            return Err(());
                        }
                        if nb != domains[person_b] {
                            domains[person_b] = nb;
                            changed = true;
                            if max_tier < 2 {
                                max_tier = 2;
                            }
                        }
                    }
                    if let Some(rb) = masks.confirmed_room(domains[person_b]) {
                        let na = domains[person_a] & !masks.room_mask[rb];
                        if na == 0 {
                            return Err(());
                        }
                        if na != domains[person_a] {
                            domains[person_a] = na;
                            changed = true;
                            if max_tier < 2 {
                                max_tier = 2;
                            }
                        }
                    }
                }
                ClueKind::RelativeDirection {
                    person_a,
                    person_b,
                    dir,
                } => {
                    let (na, nb) = match dir {
                        Direction::North => {
                            let (min_ra, _) = masks.min_max_row(domains[person_a]);
                            let (_, max_rb) = masks.min_max_row(domains[person_b]);
                            (
                                domains[person_a] & masks.row_lt_mask[max_rb],
                                domains[person_b] & masks.row_gt_mask[min_ra],
                            )
                        }
                        Direction::South => {
                            let (_, max_ra) = masks.min_max_row(domains[person_a]);
                            let (min_rb, _) = masks.min_max_row(domains[person_b]);
                            (
                                domains[person_a] & masks.row_gt_mask[min_rb],
                                domains[person_b] & masks.row_lt_mask[max_ra],
                            )
                        }
                        Direction::West => {
                            let (min_ca, _) = masks.min_max_col(domains[person_a]);
                            let (_, max_cb) = masks.min_max_col(domains[person_b]);
                            (
                                domains[person_a] & masks.col_lt_mask[max_cb],
                                domains[person_b] & masks.col_gt_mask[min_ca],
                            )
                        }
                        Direction::East => {
                            let (_, max_ca) = masks.min_max_col(domains[person_a]);
                            let (min_cb, _) = masks.min_max_col(domains[person_b]);
                            (
                                domains[person_a] & masks.col_gt_mask[min_cb],
                                domains[person_b] & masks.col_lt_mask[max_ca],
                            )
                        }
                    };
                    if na == 0 || nb == 0 {
                        return Err(());
                    }
                    if na != domains[person_a] {
                        domains[person_a] = na;
                        changed = true;
                        if max_tier < 2 {
                            max_tier = 2;
                        }
                    }
                    if nb != domains[person_b] {
                        domains[person_b] = nb;
                        changed = true;
                        if max_tier < 2 {
                            max_tier = 2;
                        }
                    }
                }
                ClueKind::AdjacentPeople { person_a, person_b } => {
                    let adj_from_a = masks.adj_union(domains[person_a]);
                    let adj_from_b = masks.adj_union(domains[person_b]);
                    let na = domains[person_a] & adj_from_b;
                    let nb = domains[person_b] & adj_from_a;
                    if na == 0 || nb == 0 {
                        return Err(());
                    }
                    if na != domains[person_a] {
                        domains[person_a] = na;
                        changed = true;
                        if max_tier < 2 {
                            max_tier = 2;
                        }
                    }
                    if nb != domains[person_b] {
                        domains[person_b] = nb;
                        changed = true;
                        if max_tier < 2 {
                            max_tier = 2;
                        }
                    }
                }
                _ => {}
            }
        }
        if changed {
            continue;
        }

        // Tier 3: Room cardinality constraints
        for clue in clues {
            match *clue {
                ClueKind::AloneInRoom { person } => {
                    if let Some(rid) = masks.confirmed_room(domains[person]) {
                        let excl = !masks.room_mask[rid];
                        for q in 0..n {
                            if q != person {
                                let nd = domains[q] & excl;
                                if nd == 0 {
                                    return Err(());
                                }
                                if nd != domains[q] {
                                    domains[q] = nd;
                                    changed = true;
                                    max_tier = 3;
                                }
                            }
                        }
                    } else {
                        for rid in 0..masks.num_rooms {
                            let rm = masks.room_mask[rid];
                            if domains[person] & rm == 0 {
                                continue;
                            }
                            let other_confirmed = (0..n)
                                .any(|q| q != person && (domains[q] & !rm) == 0);
                            if other_confirmed {
                                let nd = domains[person] & !rm;
                                if nd == 0 {
                                    return Err(());
                                }
                                domains[person] = nd;
                                changed = true;
                                max_tier = 3;
                            }
                        }
                    }
                }
                ClueKind::RoomPersonCount { room_id, count } => {
                    let rm = masks.room_mask[room_id];
                    let mut confirmed = 0usize;
                    let mut possible = 0usize;
                    for p in 0..n {
                        if (domains[p] & rm) != 0 {
                            possible += 1;
                            if (domains[p] & !rm) == 0 {
                                confirmed += 1;
                            }
                        }
                    }
                    if confirmed > count || possible < count {
                        return Err(());
                    }
                    if confirmed == count {
                        for p in 0..n {
                            if (domains[p] & rm) != 0 && (domains[p] & !rm) != 0 {
                                let nd = domains[p] & !rm;
                                if nd == 0 {
                                    return Err(());
                                }
                                domains[p] = nd;
                                changed = true;
                                max_tier = 3;
                            }
                        }
                    } else if possible == count {
                        for p in 0..n {
                            if (domains[p] & rm) != 0 && (domains[p] & !rm) != 0 {
                                let nd = domains[p] & rm;
                                if nd == 0 {
                                    return Err(());
                                }
                                domains[p] = nd;
                                changed = true;
                                max_tier = 3;
                            }
                        }
                    }
                }
                _ => {}
            }
        }

        if !changed {
            break;
        }
    }

    Ok(max_tier)
}

pub fn solve_pure_logic(masks: &BoardMasks, clues: &[ClueKind]) -> Option<u8> {
    let mut domains = vec![masks.occupiable_mask; masks.size];
    let tier = propagate(masks, &mut domains, clues).ok()?;
    if domains.iter().all(|&d| d.count_ones() == 1) {
        Some(tier)
    } else {
        None
    }
}

const DEFAULT_NODE_BUDGET: usize = 60_000;

pub fn count_solutions_with_masks(
    masks: &BoardMasks,
    clues: &[ClueKind],
    limit: usize,
) -> usize {
    let domains = vec![masks.occupiable_mask; masks.size];
    let mut found = 0usize;
    let mut visited = 0usize;
    backtrack(masks, clues, domains, limit, DEFAULT_NODE_BUDGET, &mut visited, &mut found);
    found
}

fn backtrack(
    masks: &BoardMasks,
    clues: &[ClueKind],
    mut domains: Vec<u64>,
    limit: usize,
    node_budget: usize,
    visited: &mut usize,
    found: &mut usize,
) {
    if *found >= limit {
        return;
    }
    *visited += 1;
    if *visited > node_budget {
        // Budget exceeded: conservatively treat as not proven unique so generator adds constraints
        *found = limit;
        return;
    }
    if propagate(masks, &mut domains, clues).is_err() {
        return;
    }

    // MRV: pick unassigned person with smallest domain > 1
    let mut best_p = None;
    let mut best_count = u32::MAX;
    for (p, &d) in domains.iter().enumerate() {
        let cnt = d.count_ones();
        if cnt == 0 {
            return;
        }
        if cnt > 1 && cnt < best_count {
            best_count = cnt;
            best_p = Some(p);
        }
    }

    let Some(p) = best_p else {
        *found += 1;
        return;
    };

    let mut d = domains[p];
    while d != 0 && *found < limit {
        let bit = d & d.wrapping_neg();
        let mut next = domains.clone();
        next[p] = bit;
        backtrack(masks, clues, next, limit, node_budget, visited, found);
        d ^= bit;
    }
}

pub fn count_solutions(puzzle: &Puzzle, limit: usize) -> usize {
    let masks = BoardMasks::from_cells(puzzle.size, puzzle.rooms.len(), &puzzle.cells);
    let clues: Vec<ClueKind> = puzzle.clues.iter().map(|c| c.kind.clone()).collect();
    count_solutions_with_masks(&masks, &clues, limit)
}

pub fn verify_assignment(puzzle: &Puzzle, placements: &[Placement]) -> bool {
    let n = puzzle.size;
    if placements.len() != n {
        return false;
    }
    let mut seen_p = vec![false; n];
    let mut seen_r = vec![false; n];
    let mut seen_c = vec![false; n];
    let mut pos = vec![(0usize, 0usize); n];
    let mut room_counts = vec![0usize; puzzle.rooms.len()];

    for pl in placements {
        if pl.person_id >= n || pl.row >= n || pl.col >= n {
            return false;
        }
        if seen_p[pl.person_id] || seen_r[pl.row] || seen_c[pl.col] {
            return false;
        }
        let cell = puzzle.cell(pl.row, pl.col);
        if cell.furniture.is_blocking() {
            return false;
        }
        seen_p[pl.person_id] = true;
        seen_r[pl.row] = true;
        seen_c[pl.col] = true;
        pos[pl.person_id] = (pl.row, pl.col);
        room_counts[cell.room_id] += 1;
    }

    for clue in &puzzle.clues {
        if !clue_satisfied(puzzle, &pos, &room_counts, &clue.kind) {
            return false;
        }
    }
    true
}

pub fn clue_satisfied(
    puzzle: &Puzzle,
    pos: &[(usize, usize)],
    room_counts: &[usize],
    kind: &ClueKind,
) -> bool {
    let n = puzzle.size as isize;
    match *kind {
        ClueKind::InRoom { person, room_id } => {
            let (r, c) = pos[person];
            puzzle.cell(r, c).room_id == room_id
        }
        ClueKind::NotInRoom { person, room_id } => {
            let (r, c) = pos[person];
            puzzle.cell(r, c).room_id != room_id
        }
        ClueKind::OnFurniture { person, furniture } => {
            let (r, c) = pos[person];
            puzzle.cell(r, c).furniture == furniture
        }
        ClueKind::NotOnFurniture { person, furniture } => {
            let (r, c) = pos[person];
            puzzle.cell(r, c).furniture != furniture
        }
        ClueKind::BesideFurniture { person, furniture } => {
            let (r, c) = pos[person];
            let rid = puzzle.cell(r, c).room_id;
            Direction::ALL.iter().any(|d| {
                let (dr, dc) = d.delta();
                let nr = r as isize + dr;
                let nc = c as isize + dc;
                if nr >= 0 && nr < n && nc >= 0 && nc < n {
                    let nb = puzzle.cell(nr as usize, nc as usize);
                    nb.room_id == rid && nb.furniture == furniture
                } else {
                    false
                }
            })
        }
        ClueKind::CompassOfFurniture {
            person,
            dir,
            furniture,
        } => {
            // Person is immediately `dir` of furniture => furniture is in opposite direction `-dir`
            let (r, c) = pos[person];
            let rid = puzzle.cell(r, c).room_id;
            let (dr, dc) = dir.delta();
            let fr = r as isize - dr;
            let fc = c as isize - dc;
            if fr >= 0 && fr < n && fc >= 0 && fc < n {
                let fc_cell = puzzle.cell(fr as usize, fc as usize);
                fc_cell.room_id == rid && fc_cell.furniture == furniture
            } else {
                false
            }
        }
        ClueKind::SameRoom { person_a, person_b } => {
            let (ra, ca) = pos[person_a];
            let (rb, cb) = pos[person_b];
            puzzle.cell(ra, ca).room_id == puzzle.cell(rb, cb).room_id
        }
        ClueKind::DifferentRoom { person_a, person_b } => {
            let (ra, ca) = pos[person_a];
            let (rb, cb) = pos[person_b];
            puzzle.cell(ra, ca).room_id != puzzle.cell(rb, cb).room_id
        }
        ClueKind::RelativeDirection {
            person_a,
            person_b,
            dir,
        } => {
            let (ra, ca) = pos[person_a];
            let (rb, cb) = pos[person_b];
            match dir {
                Direction::North => ra < rb,
                Direction::South => ra > rb,
                Direction::West => ca < cb,
                Direction::East => ca > cb,
            }
        }
        ClueKind::AdjacentPeople { person_a, person_b } => {
            let (ra, ca) = pos[person_a];
            let (rb, cb) = pos[person_b];
            (ra as isize - rb as isize).abs() + (ca as isize - cb as isize).abs() == 1
        }
        ClueKind::AloneInRoom { person } => {
            let (r, c) = pos[person];
            let rid = puzzle.cell(r, c).room_id;
            room_counts[rid] == 1
        }
        ClueKind::RoomPersonCount { room_id, count } => room_counts[room_id] == count,
        ClueKind::InRow { person, row } => pos[person].0 == row,
        ClueKind::InCol { person, col } => pos[person].1 == col,
    }
}

pub fn validate_state(puzzle: &Puzzle, placements: &[Placement]) -> ValidationResult {
    let n = puzzle.size;
    let mut conflicts: Vec<String> = Vec::new();
    let mut wrong_cells: Vec<(usize, usize)> = Vec::new();
    let mut row_occ: Vec<Vec<usize>> = vec![Vec::new(); n];
    let mut col_occ: Vec<Vec<usize>> = vec![Vec::new(); n];

    let mut sol_pos = vec![(0usize, 0usize); n];
    for sp in &puzzle.solution {
        sol_pos[sp.person_id] = (sp.row, sp.col);
    }

    for pl in placements {
        if pl.person_id >= n || pl.row >= n || pl.col >= n {
            continue;
        }
        let pname = &puzzle.people[pl.person_id].name;
        if puzzle.cell(pl.row, pl.col).furniture.is_blocking() {
            conflicts.push(format!(
                "{} ne peut pas se trouver sur un meuble bloquant ({}).",
                pname,
                coord_label(pl.row, pl.col)
            ));
            wrong_cells.push((pl.row, pl.col));
        }
        row_occ[pl.row].push(pl.person_id);
        col_occ[pl.col].push(pl.person_id);
        if sol_pos[pl.person_id] != (pl.row, pl.col) {
            wrong_cells.push((pl.row, pl.col));
        }
    }

    for (r, occ) in row_occ.iter().enumerate() {
        if occ.len() > 1 {
            let names: Vec<&str> = occ.iter().map(|&id| puzzle.people[id].name.as_str()).collect();
            conflicts.push(format!(
                "Conflit rangée {} : {} sont sur la même ligne.",
                r + 1,
                names.join(", ")
            ));
        }
    }
    for (c, occ) in col_occ.iter().enumerate() {
        if occ.len() > 1 {
            let names: Vec<&str> = occ.iter().map(|&id| puzzle.people[id].name.as_str()).collect();
            let col_ch = (b'A' + c as u8) as char;
            conflicts.push(format!(
                "Conflit colonne {} : {} sont sur la même colonne.",
                col_ch,
                names.join(", ")
            ));
        }
    }

    wrong_cells.sort();
    wrong_cells.dedup();

    let is_complete = placements.len() == n;
    let is_valid = conflicts.is_empty() && wrong_cells.is_empty();
    let is_solved = is_complete && is_valid;

    ValidationResult {
        is_complete,
        is_valid,
        is_solved,
        conflicts,
        wrong_cells,
        murderer_id: if is_solved {
            Some(puzzle.murderer_id)
        } else {
            None
        },
    }
}

pub fn generate_hint(puzzle: &Puzzle, placements: &[Placement]) -> HintResult {
    let n = puzzle.size;
    let mut sol_pos = vec![(0usize, 0usize); n];
    for sp in &puzzle.solution {
        sol_pos[sp.person_id] = (sp.row, sp.col);
    }

    // 1. Check player placements for blocking / conflicts / errors first
    let mut placed_map: Vec<Option<(usize, usize)>> = vec![None; n];
    for pl in placements {
        if pl.person_id >= n || pl.row >= n || pl.col >= n {
            continue;
        }
        placed_map[pl.person_id] = Some((pl.row, pl.col));
        let pname = &puzzle.people[pl.person_id].name;
        if puzzle.cell(pl.row, pl.col).furniture.is_blocking() {
            return HintResult {
                kind: "error".to_string(),
                message: format!(
                    "{} est placé(e) sur un meuble bloquant en {}. Retirez-le ou déplacez-le.",
                    pname,
                    coord_label(pl.row, pl.col)
                ),
                target_person: Some(pl.person_id),
                target_row: Some(pl.row),
                target_col: Some(pl.col),
                highlight_clue_id: None,
            };
        }
    }

    // Check wrong placements compared to unique solution
    for (pid, opt) in placed_map.iter().enumerate() {
        if let Some((r, c)) = *opt {
            if sol_pos[pid] != (r, c) {
                let pname = &puzzle.people[pid].name;
                let related_clue = puzzle
                    .clues
                    .iter()
                    .find(|cl| cl.related_persons.contains(&pid))
                    .map(|cl| cl.id);
                return HintResult {
                    kind: "error".to_string(),
                    message: format!(
                        "La position de {} en {} ne respecte pas la solution unique. Revérifiez les indices qui le/la concernent.",
                        pname,
                        coord_label(r, c)
                    ),
                    target_person: Some(pid),
                    target_row: Some(r),
                    target_col: Some(c),
                    highlight_clue_id: related_clue,
                };
            }
        }
    }

    if placements.len() == n {
        let v_room = &puzzle.rooms[puzzle.victim_room_id];
        let m_name = &puzzle.people[puzzle.murderer_id].name;
        return HintResult {
            kind: "complete".to_string(),
            message: format!(
                "Tout le monde est bien placé ! Regardez {} : {} est seul(e) avec Victor.",
                v_room.article_in, m_name
            ),
            target_person: Some(puzzle.murderer_id),
            target_row: Some(sol_pos[puzzle.murderer_id].0),
            target_col: Some(sol_pos[puzzle.murderer_id].1),
            highlight_clue_id: None,
        };
    }

    // 2. Run step-by-step propagation from current correct placements
    let masks = BoardMasks::from_cells(n, puzzle.rooms.len(), &puzzle.cells);
    let mut domains = vec![masks.occupiable_mask; n];
    for (pid, opt) in placed_map.iter().enumerate() {
        if let Some((r, c)) = *opt {
            domains[pid] = 1u64 << (r * n + c);
        }
    }

    let clue_kinds: Vec<ClueKind> = puzzle.clues.iter().map(|c| c.kind.clone()).collect();
    let _ = propagate(&masks, &mut domains, &clue_kinds);

    // Find any unplaced person reduced to 1 candidate
    for pid in 0..n {
        if placed_map[pid].is_none() && domains[pid].count_ones() == 1 {
            let idx = domains[pid].trailing_zeros() as usize;
            let r = idx / n;
            let c = idx % n;
            let pname = &puzzle.people[pid].name;
            let room = &puzzle.rooms[puzzle.cell(r, c).room_id];
            let related_clue = puzzle
                .clues
                .iter()
                .find(|cl| cl.related_persons.contains(&pid))
                .map(|cl| cl.id);
            return HintResult {
                kind: "deduction".to_string(),
                message: format!(
                    "Par élimination, {} doit être placé(e) en {} ({}).",
                    pname,
                    coord_label(r, c),
                    room.article_in
                ),
                target_person: Some(pid),
                target_row: Some(r),
                target_col: Some(c),
                highlight_clue_id: related_clue,
            };
        }
    }

    // Fallback: pick most constrained unplaced person and reveal their true cell
    let target_pid = (0..n)
        .filter(|&pid| placed_map[pid].is_none())
        .min_by_key(|&pid| domains[pid].count_ones())
        .unwrap();
    let (r, c) = sol_pos[target_pid];
    let pname = &puzzle.people[target_pid].name;
    let room = &puzzle.rooms[puzzle.cell(r, c).room_id];
    let related_clue = puzzle
        .clues
        .iter()
        .find(|cl| cl.related_persons.contains(&target_pid))
        .map(|cl| cl.id);

    HintResult {
        kind: "reveal".to_string(),
        message: format!(
            "Indice avancé : essayez de placer {} en {} ({}).",
            pname,
            coord_label(r, c),
            room.article_in
        ),
        target_person: Some(target_pid),
        target_row: Some(r),
        target_col: Some(c),
        highlight_clue_id: related_clue,
    }
}

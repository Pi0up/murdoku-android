use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Difficulty {
    Easy,
    Medium,
    Hard,
    Expert,
}

impl Difficulty {
    pub fn from_code(code: i32) -> Self {
        match code {
            0 => Difficulty::Easy,
            1 => Difficulty::Medium,
            2 => Difficulty::Hard,
            _ => Difficulty::Expert,
        }
    }

    pub fn grid_size(self) -> usize {
        match self {
            Difficulty::Easy => 5,
            Difficulty::Medium => 6,
            Difficulty::Hard => 7,
            Difficulty::Expert => 8,
        }
    }

    pub fn room_count(self) -> usize {
        match self {
            Difficulty::Easy => 4,
            Difficulty::Medium => 5,
            Difficulty::Hard => 6,
            Difficulty::Expert => 7,
        }
    }

    pub fn label_fr(self) -> &'static str {
        match self {
            Difficulty::Easy => "Facile",
            Difficulty::Medium => "Moyen",
            Difficulty::Hard => "Difficile",
            Difficulty::Expert => "Expert",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Furniture {
    // Occupiables
    Empty,
    Chair,
    Carpet,
    Bed,
    Sofa,
    Window,
    // Bloquants
    Table,
    Plant,
    Bookshelf,
    Statue,
    Fireplace,
}

impl Furniture {
    pub fn is_blocking(self) -> bool {
        matches!(
            self,
            Furniture::Table
                | Furniture::Plant
                | Furniture::Bookshelf
                | Furniture::Statue
                | Furniture::Fireplace
        )
    }

    pub const ALL_OCCUPIABLE: [Furniture; 6] = [
        Furniture::Empty,
        Furniture::Chair,
        Furniture::Carpet,
        Furniture::Bed,
        Furniture::Sofa,
        Furniture::Window,
    ];

    pub const ALL_NON_EMPTY_OCCUPIABLE: [Furniture; 5] = [
        Furniture::Chair,
        Furniture::Carpet,
        Furniture::Bed,
        Furniture::Sofa,
        Furniture::Window,
    ];

    pub const ALL_BLOCKING: [Furniture; 5] = [
        Furniture::Table,
        Furniture::Plant,
        Furniture::Bookshelf,
        Furniture::Statue,
        Furniture::Fireplace,
    ];
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Gender {
    Masculine,
    Feminine,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Person {
    pub id: usize,
    pub code: String,
    pub name: String,
    pub role: String,
    pub gender: Gender,
    pub is_victim: bool,
    pub color_hex: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Room {
    pub id: usize,
    pub name: String,
    pub article_in: String,
    pub color_index: usize,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct Cell {
    pub row: usize,
    pub col: usize,
    pub room_id: usize,
    pub furniture: Furniture,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Direction {
    North,
    South,
    East,
    West,
}

impl Direction {
    pub const ALL: [Direction; 4] = [
        Direction::North,
        Direction::South,
        Direction::East,
        Direction::West,
    ];

    pub fn delta(self) -> (isize, isize) {
        match self {
            Direction::North => (-1, 0),
            Direction::South => (1, 0),
            Direction::East => (0, 1),
            Direction::West => (0, -1),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(tag = "type", rename_all = "snake_case")]
pub enum ClueKind {
    InRoom {
        person: usize,
        room_id: usize,
    },
    NotInRoom {
        person: usize,
        room_id: usize,
    },
    OnFurniture {
        person: usize,
        furniture: Furniture,
    },
    NotOnFurniture {
        person: usize,
        furniture: Furniture,
    },
    BesideFurniture {
        person: usize,
        furniture: Furniture,
    },
    CompassOfFurniture {
        person: usize,
        dir: Direction,
        furniture: Furniture,
    },
    SameRoom {
        person_a: usize,
        person_b: usize,
    },
    DifferentRoom {
        person_a: usize,
        person_b: usize,
    },
    RelativeDirection {
        person_a: usize,
        person_b: usize,
        dir: Direction,
    },
    AdjacentPeople {
        person_a: usize,
        person_b: usize,
    },
    AloneInRoom {
        person: usize,
    },
    RoomPersonCount {
        room_id: usize,
        count: usize,
    },
    InRow {
        person: usize,
        row: usize,
    },
    InCol {
        person: usize,
        col: usize,
    },
}

impl ClueKind {
    pub fn related_persons(&self) -> Vec<usize> {
        match *self {
            ClueKind::InRoom { person, .. }
            | ClueKind::NotInRoom { person, .. }
            | ClueKind::OnFurniture { person, .. }
            | ClueKind::NotOnFurniture { person, .. }
            | ClueKind::BesideFurniture { person, .. }
            | ClueKind::CompassOfFurniture { person, .. }
            | ClueKind::AloneInRoom { person }
            | ClueKind::InRow { person, .. }
            | ClueKind::InCol { person, .. } => vec![person],
            ClueKind::SameRoom { person_a, person_b }
            | ClueKind::DifferentRoom { person_a, person_b }
            | ClueKind::RelativeDirection {
                person_a, person_b, ..
            }
            | ClueKind::AdjacentPeople { person_a, person_b } => vec![person_a, person_b],
            ClueKind::RoomPersonCount { .. } => vec![],
        }
    }

    pub fn related_rooms(&self) -> Vec<usize> {
        match *self {
            ClueKind::InRoom { room_id, .. }
            | ClueKind::NotInRoom { room_id, .. }
            | ClueKind::RoomPersonCount { room_id, .. } => vec![room_id],
            _ => vec![],
        }
    }

    pub fn is_unary(&self) -> bool {
        matches!(
            self,
            ClueKind::InRoom { .. }
                | ClueKind::NotInRoom { .. }
                | ClueKind::OnFurniture { .. }
                | ClueKind::NotOnFurniture { .. }
                | ClueKind::BesideFurniture { .. }
                | ClueKind::CompassOfFurniture { .. }
                | ClueKind::InRow { .. }
                | ClueKind::InCol { .. }
        )
    }

    pub fn is_direct_victim_room_or_furniture(&self, victim_id: usize) -> bool {
        matches!(
            *self,
            ClueKind::InRoom { person, .. }
                | ClueKind::OnFurniture { person, .. }
                | ClueKind::InRow { person, .. }
                | ClueKind::InCol { person, .. }
                if person == victim_id
        )
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Clue {
    pub id: usize,
    pub kind: ClueKind,
    pub text: String,
    pub related_persons: Vec<usize>,
    pub related_rooms: Vec<usize>,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct Placement {
    pub person_id: usize,
    pub row: usize,
    pub col: usize,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Puzzle {
    pub seed: u64,
    pub difficulty: Difficulty,
    pub size: usize,
    pub title: String,
    pub intro: String,
    pub rooms: Vec<Room>,
    pub cells: Vec<Cell>,
    pub people: Vec<Person>,
    pub clues: Vec<Clue>,
    pub solution: Vec<Placement>,
    pub murderer_id: usize,
    pub victim_id: usize,
    pub victim_room_id: usize,
    pub deduction_tier: u8,
}

impl Puzzle {
    #[inline]
    pub fn cell(&self, row: usize, col: usize) -> &Cell {
        &self.cells[row * self.size + col]
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct HintResult {
    pub kind: String,
    pub message: String,
    pub target_person: Option<usize>,
    pub target_row: Option<usize>,
    pub target_col: Option<usize>,
    pub highlight_clue_id: Option<usize>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ValidationResult {
    pub is_complete: bool,
    pub is_valid: bool,
    pub is_solved: bool,
    pub conflicts: Vec<String>,
    pub wrong_cells: Vec<(usize, usize)>,
    pub murderer_id: Option<usize>,
}

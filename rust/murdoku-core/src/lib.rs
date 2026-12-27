pub mod floorplan;
pub mod french;
pub mod generator;
pub mod model;
pub mod solver;

pub use generator::generate_puzzle;
pub use model::{
    Cell, Clue, ClueKind, Difficulty, Direction, Furniture, Gender, HintResult, Person, Placement,
    Puzzle, Room, ValidationResult,
};
pub use solver::{count_solutions, generate_hint, validate_state};

pub const ENGINE_VERSION: &str = "murdoku-core 0.1.0 (Rust)";

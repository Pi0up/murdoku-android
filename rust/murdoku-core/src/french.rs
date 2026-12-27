use rand::seq::SliceRandom;
use rand::Rng;

use crate::model::{ClueKind, Direction, Furniture, Gender, Person, Room};

struct SuspectSpec {
    code: &'static str,
    name: &'static str,
    role: &'static str,
    gender: Gender,
    color_hex: &'static str,
}

const SUSPECT_CATALOG: [SuspectSpec; 7] = [
    SuspectSpec {
        code: "A",
        name: "Arthur",
        role: "Majordome",
        gender: Gender::Masculine,
        color_hex: "#2B5B84",
    },
    SuspectSpec {
        code: "B",
        name: "Béatrice",
        role: "Comtesse",
        gender: Gender::Feminine,
        color_hex: "#8E3B46",
    },
    SuspectSpec {
        code: "C",
        name: "Charles",
        role: "Docteur",
        gender: Gender::Masculine,
        color_hex: "#2E6F40",
    },
    SuspectSpec {
        code: "D",
        name: "Diane",
        role: "Peintre",
        gender: Gender::Feminine,
        color_hex: "#7A4B94",
    },
    SuspectSpec {
        code: "E",
        name: "Édouard",
        role: "Notaire",
        gender: Gender::Masculine,
        color_hex: "#B4651E",
    },
    SuspectSpec {
        code: "F",
        name: "Fanny",
        role: "Journaliste",
        gender: Gender::Feminine,
        color_hex: "#1F7A8C",
    },
    SuspectSpec {
        code: "G",
        name: "Gaston",
        role: "Chef cuisinier",
        gender: Gender::Masculine,
        color_hex: "#5C544D",
    },
];

pub struct RoomTemplate {
    pub name: &'static str,
    pub article_in: &'static str,
    pub color_index: usize,
    pub occupiable_bias: &'static [Furniture],
    pub blocking_bias: &'static [Furniture],
}

pub const ROOM_CATALOG: [RoomTemplate; 9] = [
    RoomTemplate {
        name: "Salon",
        article_in: "dans le Salon",
        color_index: 0,
        occupiable_bias: &[Furniture::Sofa, Furniture::Carpet, Furniture::Chair, Furniture::Window],
        blocking_bias: &[Furniture::Table, Furniture::Fireplace, Furniture::Plant],
    },
    RoomTemplate {
        name: "Bibliothèque",
        article_in: "dans la Bibliothèque",
        color_index: 1,
        occupiable_bias: &[Furniture::Chair, Furniture::Carpet, Furniture::Window, Furniture::Sofa],
        blocking_bias: &[Furniture::Bookshelf, Furniture::Table, Furniture::Statue],
    },
    RoomTemplate {
        name: "Cuisine",
        article_in: "dans la Cuisine",
        color_index: 2,
        occupiable_bias: &[Furniture::Chair, Furniture::Window, Furniture::Carpet],
        blocking_bias: &[Furniture::Table, Furniture::Plant, Furniture::Fireplace],
    },
    RoomTemplate {
        name: "Bureau",
        article_in: "dans le Bureau",
        color_index: 3,
        occupiable_bias: &[Furniture::Chair, Furniture::Carpet, Furniture::Window],
        blocking_bias: &[Furniture::Table, Furniture::Bookshelf, Furniture::Plant],
    },
    RoomTemplate {
        name: "Chambre",
        article_in: "dans la Chambre",
        color_index: 4,
        occupiable_bias: &[Furniture::Bed, Furniture::Carpet, Furniture::Chair, Furniture::Window],
        blocking_bias: &[Furniture::Table, Furniture::Plant, Furniture::Bookshelf],
    },
    RoomTemplate {
        name: "Galerie",
        article_in: "dans la Galerie",
        color_index: 5,
        occupiable_bias: &[Furniture::Carpet, Furniture::Window, Furniture::Sofa, Furniture::Chair],
        blocking_bias: &[Furniture::Statue, Furniture::Plant, Furniture::Table],
    },
    RoomTemplate {
        name: "Jardin d'hiver",
        article_in: "dans le Jardin d'hiver",
        color_index: 6,
        occupiable_bias: &[Furniture::Chair, Furniture::Window, Furniture::Sofa, Furniture::Carpet],
        blocking_bias: &[Furniture::Plant, Furniture::Statue, Furniture::Table],
    },
    RoomTemplate {
        name: "Atelier",
        article_in: "dans l'Atelier",
        color_index: 0,
        occupiable_bias: &[Furniture::Chair, Furniture::Window, Furniture::Carpet],
        blocking_bias: &[Furniture::Table, Furniture::Statue, Furniture::Bookshelf],
    },
    RoomTemplate {
        name: "Salle à manger",
        article_in: "dans la Salle à manger",
        color_index: 1,
        occupiable_bias: &[Furniture::Chair, Furniture::Carpet, Furniture::Window],
        blocking_bias: &[Furniture::Table, Furniture::Fireplace, Furniture::Plant],
    },
];

const CASE_TITLES: [&str; 12] = [
    "Le Mystère du Manoir Valmont",
    "Silence dans l'Orangerie",
    "Minuit au Château de Brévan",
    "L'Énigme de la Villa Belvédère",
    "Nuit Froide à Saint-Claire",
    "L'Ombre du Grand Escalier",
    "Dernier Acte à la Résidence Moreau",
    "Le Souper de la Saint-Hubert",
    "Secret de la Demeure Lacroix",
    "Drame au Domaine des Cèdres",
    "Le Testament du Marquis",
    "Clair-Obscur à Hauterive",
];

const CASE_INTROS: [&str; 5] = [
    "Victor a été retrouvé sans vie au cœur de la demeure. Chaque personne occupe une rangée et une colonne distinctes. Placez tous les témoins : celui ou celle qui se trouve seul(e) dans la même pièce que Victor est le coupable.",
    "L'orage vient d'éclater lorsque le corps de Victor est découvert. Grâce aux témoignages recueillis, reconstituez la position exacte de chacun. Un seul suspect partageait la pièce de la victime.",
    "Les portes étaient closes de l'intérieur. Aucun suspect ne partage ni rangée, ni colonne, ni meuble bloquant. Déduisez chaque emplacement pour démasquer la personne restée seule avec Victor.",
    "Un crime millimétré secoue la soirée mondaine. Lisez chaque indice au pied de la lettre : une fois la grille complète, l'assassin sera l'unique personne présente dans la pièce de Victor.",
    "La police a figé le plan des lieux. Placez la victime et chaque suspect sur une case occupable, à raison d'une personne par rangée et par colonne, afin d'identifier le meurtrier.",
];

pub fn build_people(count: usize) -> Vec<Person> {
    let suspect_count = count - 1;
    let mut people = Vec::with_capacity(count);
    for (idx, spec) in SUSPECT_CATALOG.iter().take(suspect_count).enumerate() {
        people.push(Person {
            id: idx,
            code: spec.code.to_string(),
            name: spec.name.to_string(),
            role: spec.role.to_string(),
            gender: spec.gender,
            is_victim: false,
            color_hex: spec.color_hex.to_string(),
        });
    }
    people.push(Person {
        id: suspect_count,
        code: "V".to_string(),
        name: "Victor".to_string(),
        role: "Victime".to_string(),
        gender: Gender::Masculine,
        is_victim: true,
        color_hex: "#A61C1C".to_string(),
    });
    people
}

pub fn pick_rooms<R: Rng>(rng: &mut R, room_count: usize) -> (Vec<Room>, Vec<usize>) {
    let mut indices: Vec<usize> = (0..ROOM_CATALOG.len()).collect();
    indices.shuffle(rng);
    indices.truncate(room_count);
    let rooms = indices
        .iter()
        .enumerate()
        .map(|(id, &cat_idx)| {
            let tpl = &ROOM_CATALOG[cat_idx];
            Room {
                id,
                name: tpl.name.to_string(),
                article_in: tpl.article_in.to_string(),
                color_index: id % 7,
            }
        })
        .collect();
    (rooms, indices)
}

pub fn generate_title_and_intro(seed: u64) -> (String, String) {
    let title_idx = (seed as usize) % CASE_TITLES.len();
    let intro_idx = ((seed >> 7) as usize) % CASE_INTROS.len();
    let num = (seed % 900) + 100;
    (
        format!("{} · #{}", CASE_TITLES[title_idx], num),
        CASE_INTROS[intro_idx].to_string(),
    )
}

pub fn furniture_label_on(furniture: Furniture, gender: Gender) -> String {
    let assis = match gender {
        Gender::Masculine => "assis",
        Gender::Feminine => "assise",
    };
    let allonge = match gender {
        Gender::Masculine => "installé",
        Gender::Feminine => "installée",
    };
    let place = match gender {
        Gender::Masculine => "placé",
        Gender::Feminine => "placée",
    };
    match furniture {
        Furniture::Empty => "sur une case vide (sans meuble)".to_string(),
        Furniture::Chair => format!("{assis} sur une chaise"),
        Furniture::Carpet => "debout sur un tapis".to_string(),
        Furniture::Bed => format!("{allonge} sur un lit"),
        Furniture::Sofa => format!("{assis} sur un canapé"),
        Furniture::Window => format!("{place} devant une fenêtre"),
        Furniture::Table => "sur une table".to_string(),
        Furniture::Plant => "sur une plante".to_string(),
        Furniture::Bookshelf => "sur une bibliothèque".to_string(),
        Furniture::Statue => "sur une statue".to_string(),
        Furniture::Fireplace => "sur une cheminée".to_string(),
    }
}

pub fn furniture_name_indef(furniture: Furniture) -> &'static str {
    match furniture {
        Furniture::Empty => "une case vide",
        Furniture::Chair => "une chaise",
        Furniture::Carpet => "un tapis",
        Furniture::Bed => "un lit",
        Furniture::Sofa => "un canapé",
        Furniture::Window => "une fenêtre",
        Furniture::Table => "une table",
        Furniture::Plant => "une plante",
        Furniture::Bookshelf => "une bibliothèque",
        Furniture::Statue => "une statue",
        Furniture::Fireplace => "une cheminée",
    }
}

pub fn furniture_name_de(furniture: Furniture) -> &'static str {
    match furniture {
        Furniture::Empty => "d'une case vide",
        Furniture::Chair => "d'une chaise",
        Furniture::Carpet => "d'un tapis",
        Furniture::Bed => "d'un lit",
        Furniture::Sofa => "d'un canapé",
        Furniture::Window => "d'une fenêtre",
        Furniture::Table => "d'une table",
        Furniture::Plant => "d'une plante",
        Furniture::Bookshelf => "d'une bibliothèque",
        Furniture::Statue => "d'une statue",
        Furniture::Fireplace => "d'une cheminée",
    }
}

pub fn direction_fr_adj(dir: Direction) -> &'static str {
    match dir {
        Direction::North => "au nord",
        Direction::South => "au sud",
        Direction::East => "à l'est",
        Direction::West => "à l'ouest",
    }
}

pub fn direction_fr_hint(dir: Direction) -> &'static str {
    match dir {
        Direction::North => "rangée plus haute",
        Direction::South => "rangée plus basse",
        Direction::East => "colonne à droite",
        Direction::West => "colonne à gauche",
    }
}

pub fn col_letter(col: usize) -> char {
    (b'A' + (col as u8)) as char
}

pub fn coord_label(row: usize, col: usize) -> String {
    format!("{}{}", col_letter(col), row + 1)
}

pub fn format_clue_fr(kind: &ClueKind, people: &[Person], rooms: &[Room]) -> String {
    let p_name = |id: usize| people[id].name.as_str();
    let p_gender = |id: usize| people[id].gender;
    let alone_word = |g: Gender| match g {
        Gender::Masculine => "seul",
        Gender::Feminine => "seule",
    };

    match *kind {
        ClueKind::InRoom { person, room_id } => {
            format!("{} se trouve {}.", p_name(person), rooms[room_id].article_in)
        }
        ClueKind::NotInRoom { person, room_id } => {
            format!(
                "{} ne se trouve pas {}.",
                p_name(person),
                rooms[room_id].article_in
            )
        }
        ClueKind::OnFurniture { person, furniture } => {
            format!(
                "{} est {}.",
                p_name(person),
                furniture_label_on(furniture, p_gender(person))
            )
        }
        ClueKind::NotOnFurniture { person, furniture } => {
            format!(
                "{} n'est pas sur {}.",
                p_name(person),
                furniture_name_indef(furniture)
            )
        }
        ClueKind::BesideFurniture { person, furniture } => {
            format!(
                "{} se tient juste à côté {} (case adjacente, dans la même pièce).",
                p_name(person),
                furniture_name_de(furniture)
            )
        }
        ClueKind::CompassOfFurniture {
            person,
            dir,
            furniture,
        } => {
            format!(
                "{} est immédiatement {} {} (dans la même pièce).",
                p_name(person),
                direction_fr_adj(dir),
                furniture_name_de(furniture)
            )
        }
        ClueKind::SameRoom { person_a, person_b } => {
            format!(
                "{} et {} sont dans la même pièce.",
                p_name(person_a),
                p_name(person_b)
            )
        }
        ClueKind::DifferentRoom { person_a, person_b } => {
            format!(
                "{} et {} ne sont pas dans la même pièce.",
                p_name(person_a),
                p_name(person_b)
            )
        }
        ClueKind::RelativeDirection {
            person_a,
            person_b,
            dir,
        } => {
            format!(
                "{} se trouve plus {} que {} ({}).",
                p_name(person_a),
                direction_fr_adj(dir),
                p_name(person_b),
                direction_fr_hint(dir)
            )
        }
        ClueKind::AdjacentPeople { person_a, person_b } => {
            format!(
                "{} et {} occupent deux cases voisines (orthogonalement adjacentes).",
                p_name(person_a),
                p_name(person_b)
            )
        }
        ClueKind::AloneInRoom { person } => {
            format!(
                "{} est {} dans sa pièce.",
                p_name(person),
                alone_word(p_gender(person))
            )
        }
        ClueKind::RoomPersonCount { room_id, count } => match count {
            0 => format!("Personne ne se trouve {}.", rooms[room_id].article_in),
            1 => format!(
                "Une seule personne se trouve {}.",
                rooms[room_id].article_in
            ),
            n => format!(
                "Exactement {n} personnes se trouvent {}.",
                rooms[room_id].article_in
            ),
        },
        ClueKind::InRow { person, row } => {
            format!("{} se trouve dans la rangée {}.", p_name(person), row + 1)
        }
        ClueKind::InCol { person, col } => {
            format!(
                "{} se trouve dans la colonne {}.",
                p_name(person),
                col_letter(col)
            )
        }
    }
}

use earix_rust_core::{
    filter_sort_search_results, normalize_metadata_batch, normalize_playlist_batch,
    normalize_search_results,
};
use std::hint::black_box;
use std::time::Instant;

fn payload(size: usize) -> String {
    let items = (0..size)
        .map(|index| {
            format!(
                r#"{{"videoId":"video-{index}","title":"Song {index}","artist":"Earix Artist","duration":"3:25"}}"#
            )
        })
        .collect::<Vec<_>>()
        .join(",");
    format!("[{items}]")
}

fn measure(label: &str, input: &str, iterations: usize, operation: impl Fn(String) -> String) {
    let started = Instant::now();
    for _ in 0..iterations {
        black_box(operation(black_box(input.to_owned())));
    }
    let elapsed = started.elapsed();
    println!(
        "{label}: {iterations} iterations, {} items, {:?} total, {:?}/iteration",
        1_000,
        elapsed,
        elapsed / iterations as u32
    );
}

fn main() {
    let input = payload(1_000);
    measure(
        "search normalize/deduplicate",
        &input,
        50,
        normalize_search_results,
    );
    measure(
        "metadata batch normalize",
        &input,
        50,
        normalize_metadata_batch,
    );
    measure(
        "playlist batch deduplicate",
        &input,
        50,
        normalize_playlist_batch,
    );

    let started = Instant::now();
    for _ in 0..50 {
        black_box(filter_sort_search_results(
            black_box(input.clone()),
            black_box("song 9".to_owned()),
            50,
        ));
    }
    let elapsed = started.elapsed();
    println!(
        "search filter/rank: 50 iterations, 1000 items, {:?} total, {:?}/iteration",
        elapsed,
        elapsed / 50
    );
}

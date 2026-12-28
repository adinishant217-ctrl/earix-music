//! Isolated Rust processing core for Earix.
//!
//! This first slice is deliberately limited to pure lyric parsing. It does not perform
//! networking, stream extraction, playback control, queue mutation, or Android service work.
//! Kotlin remains the runtime fallback until the UniFFI bridge is integrated and verified.

use uniffi::Record;

mod processing;
pub use processing::{
    filter_sort_search_results, normalize_metadata_batch, normalize_metadata_json,
    normalize_playlist_batch, normalize_search_results,
};

#[derive(Record, Clone, Debug, PartialEq, Eq)]
pub struct LyricWord {
    pub start_ms: u64,
    pub end_ms: u64,
    pub text: String,
}

#[derive(Record, Clone, Debug, PartialEq, Eq)]
pub struct LyricLine {
    pub start_ms: u64,
    pub end_ms: u64,
    pub text: String,
    pub words: Vec<LyricWord>,
}

/// Parse standard LRC and Enhanced LRC into flat, timestamp-sorted records.
///
/// Standard LRC lines have an empty `words` list. Enhanced LRC lines contain word timings
/// derived only from timestamps actually present in the source; this function never invents
/// word-level timings for ordinary line-synced lyrics.
#[uniffi::export]
pub fn parse_lrc(input: String) -> Vec<LyricLine> {
    let mut parsed: Vec<LyricLine> = Vec::new();

    for raw_line in input.lines() {
        let Some((timestamps, content)) = parse_line_prefix(raw_line) else {
            continue;
        };

        let text = strip_enhanced_timestamps(content);
        if text.trim().is_empty() {
            continue;
        }

        let words = parse_enhanced_words(content);
        for start_ms in timestamps {
            parsed.push(LyricLine {
                start_ms,
                end_ms: 0,
                text: text.clone(),
                words: words.clone(),
            });
        }
    }

    parsed.sort_by_key(|line| line.start_ms);

    for index in 0..parsed.len() {
        let next_start = parsed.get(index + 1).map(|line| line.start_ms);
        let inferred_end = next_start
            .filter(|next| *next > parsed[index].start_ms)
            .unwrap_or_else(|| parsed[index].start_ms.saturating_add(5_000));
        parsed[index].end_ms = inferred_end;

        let line_end = parsed[index].end_ms;
        for word_index in 0..parsed[index].words.len() {
            let next_word_start = parsed[index]
                .words
                .get(word_index + 1)
                .map(|word| word.start_ms);
            parsed[index].words[word_index].end_ms = next_word_start
                .filter(|next| *next > parsed[index].words[word_index].start_ms)
                .unwrap_or(line_end)
                .max(parsed[index].words[word_index].start_ms);
        }
    }

    parsed
}

fn parse_line_prefix(line: &str) -> Option<(Vec<u64>, &str)> {
    let mut timestamps = Vec::new();
    let mut offset = 0;

    while line.get(offset..)?.starts_with('[') {
        let closing = line[offset..].find(']')? + offset;
        let value = &line[offset + 1..closing];
        let Some(timestamp) = parse_timestamp(value) else {
            break;
        };
        timestamps.push(timestamp);
        offset = closing + 1;
    }

    if timestamps.is_empty() {
        None
    } else {
        Some((timestamps, &line[offset..]))
    }
}

fn parse_timestamp(value: &str) -> Option<u64> {
    let (minutes, seconds) = value.split_once(':')?;
    let minutes: u64 = minutes.parse().ok()?;
    let (whole_seconds, fraction) = match seconds.split_once('.') {
        Some((whole, fraction)) => (whole, fraction),
        None => (seconds, ""),
    };
    let whole_seconds: u64 = whole_seconds.parse().ok()?;
    if whole_seconds >= 60 || !fraction.chars().all(|c| c.is_ascii_digit()) {
        return None;
    }

    let fraction_ms = match fraction.len() {
        0 => 0,
        1 => fraction.parse::<u64>().ok()?.saturating_mul(100),
        2 => fraction.parse::<u64>().ok()?.saturating_mul(10),
        _ => fraction[..3.min(fraction.len())].parse::<u64>().ok()?,
    };

    Some(
        minutes
            .saturating_mul(60_000)
            .saturating_add(whole_seconds.saturating_mul(1_000))
            .saturating_add(fraction_ms),
    )
}

fn enhanced_markers(content: &str) -> Vec<(usize, usize, u64)> {
    let mut markers = Vec::new();
    let mut search_from = 0;

    while let Some(relative_open) = content.get(search_from..).and_then(|s| s.find('<')) {
        let open = search_from + relative_open;
        let Some(relative_close) = content.get(open + 1..).and_then(|s| s.find('>')) else {
            break;
        };
        let close = open + 1 + relative_close;
        if let Some(timestamp) = parse_timestamp(&content[open + 1..close]) {
            markers.push((open, close + 1, timestamp));
        }
        search_from = close + 1;
    }

    markers
}

fn strip_enhanced_timestamps(content: &str) -> String {
    let markers = enhanced_markers(content);
    if markers.is_empty() {
        return content.to_owned();
    }

    let mut output = String::with_capacity(content.len());
    let mut cursor = 0;
    for (open, after_close, _) in markers {
        output.push_str(&content[cursor..open]);
        cursor = after_close;
    }
    output.push_str(&content[cursor..]);
    output
}

fn parse_enhanced_words(content: &str) -> Vec<LyricWord> {
    let markers = enhanced_markers(content);
    if markers.is_empty() {
        return Vec::new();
    }

    let mut words = Vec::new();
    for (index, (_, text_start, start_ms)) in markers.iter().enumerate() {
        let text_end = markers
            .get(index + 1)
            .map(|next| next.0)
            .unwrap_or(content.len());
        let text = content[*text_start..text_end].trim();
        if !text.is_empty() {
            words.push(LyricWord {
                start_ms: *start_ms,
                end_ms: 0,
                text: text.to_owned(),
            });
        }
    }
    words
}

/// JSON adapter for Kotlin callers that need to keep platform-neutral lyric models.
#[uniffi::export]
pub fn parse_lrc_json(input: String) -> String {
    let lines = parse_lrc(input);
    serde_json::Value::Array(
        lines
            .into_iter()
            .map(|line| {
                serde_json::json!({
                    "startMs": line.start_ms,
                    "endMs": line.end_ms,
                    "text": line.text,
                    "words": line.words.into_iter().map(|word| {
                        serde_json::json!({
                            "startMs": word.start_ms,
                            "endMs": word.end_ms,
                            "text": word.text,
                        })
                    }).collect::<Vec<_>>(),
                })
            })
            .collect(),
    )
    .to_string()
}

uniffi::setup_scaffolding!();

#[cfg(test)]
mod tests {
    use super::*;


    #[test]
    fn exports_standard_lrc_as_platform_neutral_json() {
        let output = parse_lrc_json("[00:01.20]Line one".to_owned());
        let value: serde_json::Value = serde_json::from_str(&output).unwrap();
        assert_eq!(value[0]["startMs"], 1_200);
        assert_eq!(value[0]["text"], "Line one");
        assert!(value[0]["words"].as_array().unwrap().is_empty());
    }

    #[test]
    fn parses_standard_lrc_without_fabricating_word_timings() {
        let lines = parse_lrc("[00:01.20]First line\n[00:03.450]Second line".to_owned());
        assert_eq!(lines.len(), 2);
        assert_eq!(lines[0].start_ms, 1_200);
        assert_eq!(lines[0].end_ms, 3_450);
        assert_eq!(lines[0].text, "First line");
        assert!(lines[0].words.is_empty());
        assert_eq!(lines[1].start_ms, 3_450);
        assert_eq!(lines[1].end_ms, 8_450);
    }

    #[test]
    fn parses_enhanced_lrc_word_timestamps() {
        let lines = parse_lrc("[00:12.34]<00:12.34>Hel<00:12.60>lo <00:12.90>world".to_owned());
        assert_eq!(lines.len(), 1);
        assert_eq!(lines[0].text, "Hello world");
        assert_eq!(lines[0].words.len(), 3);
        assert_eq!(lines[0].words[0].text, "Hel");
        assert_eq!(lines[0].words[0].start_ms, 12_340);
        assert_eq!(lines[0].words[0].end_ms, 12_600);
        assert_eq!(lines[0].words[2].text, "world");
        assert_eq!(lines[0].words[2].end_ms, lines[0].end_ms);
    }

    #[test]
    fn supports_multiple_line_timestamps_and_sorts_results() {
        let lines = parse_lrc("[00:05.00][00:07.00]Repeated\n[00:02.00]Earlier".to_owned());
        assert_eq!(
            lines.iter().map(|line| line.start_ms).collect::<Vec<_>>(),
            vec![2_000, 5_000, 7_000]
        );
        assert_eq!(lines[1].text, "Repeated");
    }

    #[test]
    fn ignores_metadata_and_malformed_timestamps() {
        let lines =
            parse_lrc("[ar:Artist]\n[ti:Title]\n[xx:bad]ignored\n[00:01.00]Valid".to_owned());
        assert_eq!(lines.len(), 1);
        assert_eq!(lines[0].text, "Valid");
    }
}

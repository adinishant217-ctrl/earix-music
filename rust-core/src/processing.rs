//! Pure, allocation-conscious data processing used by the hybrid migration.
//! JSON keeps the UniFFI surface stable while Kotlin domain models remain authoritative.

use serde_json::Value;
use std::collections::HashSet;

fn compact(value: &str) -> String {
    value.split_whitespace().collect::<Vec<_>>().join(" ")
}

fn text_field<'a>(value: &'a Value, keys: &[&str]) -> Option<&'a str> {
    keys.iter()
        .find_map(|key| value.get(*key).and_then(Value::as_str))
}

fn stable_id(value: &Value) -> Option<String> {
    text_field(
        value,
        &["videoId", "video_id", "browseId", "browse_id", "id"],
    )
    .map(str::trim)
    .filter(|id| !id.is_empty())
    .map(str::to_owned)
}

fn fallback_key(value: &Value) -> String {
    let title = text_field(value, &["title", "name"]).unwrap_or_default();
    let artist = text_field(value, &["artist", "author"]).unwrap_or_default();
    format!(
        "{}|{}",
        compact(title).to_lowercase(),
        compact(artist).to_lowercase()
    )
}

fn deduplicate(items: Vec<Value>) -> Vec<Value> {
    let mut seen = HashSet::with_capacity(items.len());
    items
        .into_iter()
        .filter(|item| {
            let key = stable_id(item).unwrap_or_else(|| fallback_key(item));
            !key.trim_matches('|').is_empty() && seen.insert(key)
        })
        .collect()
}

fn normalized_string_fields(value: &mut Value) {
    match value {
        Value::Object(map) => {
            for (key, child) in map.iter_mut() {
                if matches!(
                    key.as_str(),
                    "title" | "name" | "artist" | "author" | "album" | "description"
                ) {
                    if let Some(text) = child.as_str() {
                        *child = Value::String(compact(text));
                    } else {
                        normalized_string_fields(child);
                    }
                } else {
                    normalized_string_fields(child);
                }
            }
        }
        Value::Array(items) => items.iter_mut().for_each(normalized_string_fields),
        _ => {}
    }
}

fn json_error(message: &str) -> String {
    serde_json::json!({ "error": message }).to_string()
}

/// Normalize and stably deduplicate search result JSON without changing source order.
#[uniffi::export]
pub fn normalize_search_results(input: String) -> String {
    let parsed: Value = match serde_json::from_str(&input) {
        Ok(value) => value,
        Err(_) => return json_error("invalid_json"),
    };
    let items = match parsed {
        Value::Array(items) => items,
        Value::Object(mut object) => {
            match object.remove("items").or_else(|| object.remove("results")) {
                Some(Value::Array(items)) => items,
                _ => return json_error("expected_array_or_items"),
            }
        }
        _ => return json_error("expected_array_or_items"),
    };
    let mut items = deduplicate(items);
    items.iter_mut().for_each(normalized_string_fields);
    Value::Array(items).to_string()
}

/// Filter and sort search results by a case-insensitive title/artist query.
/// Original order is retained for equal scores; limit=0 means no limit.
#[uniffi::export]
pub fn filter_sort_search_results(input: String, query: String, limit: u32) -> String {
    let parsed: Value = match serde_json::from_str(&input) {
        Ok(value) => value,
        Err(_) => return json_error("invalid_json"),
    };
    let items = match parsed.as_array() {
        Some(items) => items.clone(),
        None => return json_error("expected_array"),
    };
    let query = compact(&query).to_lowercase();
    let mut scored: Vec<(usize, u8, Value)> = items
        .into_iter()
        .enumerate()
        .filter_map(|(index, item)| {
            let title = text_field(&item, &["title", "name"])
                .unwrap_or_default()
                .to_lowercase();
            let artist = text_field(&item, &["artist", "author"])
                .unwrap_or_default()
                .to_lowercase();
            let haystack = format!("{title} {artist}");
            if !query.is_empty() && !haystack.contains(&query) {
                return None;
            }
            let score = if !query.is_empty() && title.starts_with(&query) {
                0
            } else if !query.is_empty() && title.contains(&query) {
                1
            } else {
                2
            };
            Some((index, score, item))
        })
        .collect();
    scored.sort_by_key(|(index, score, _)| (*score, *index));
    let mut result: Vec<Value> = scored
        .into_iter()
        .map(|(_, _, mut item)| {
            normalized_string_fields(&mut item);
            item
        })
        .collect();
    if limit > 0 {
        result.truncate(limit as usize);
    }
    Value::Array(result).to_string()
}

/// Normalize a metadata object while preserving unknown provider fields for compatibility.
#[uniffi::export]
pub fn normalize_metadata_json(input: String) -> String {
    let mut value: Value = match serde_json::from_str(&input) {
        Ok(value) => value,
        Err(_) => return json_error("invalid_json"),
    };
    if value.as_object().is_none() {
        return json_error("expected_object");
    }
    normalized_string_fields(&mut value);
    let object = value.as_object_mut().expect("object checked above");
    for key in ["videoId", "video_id", "id"] {
        if let Some(Value::String(id)) = object.get_mut(key) {
            *id = id.trim().to_owned();
        }
    }
    if !object.contains_key("durationSeconds") {
        if let Some(seconds) = object
            .get("duration")
            .and_then(Value::as_str)
            .and_then(parse_duration)
        {
            object.insert("durationSeconds".to_owned(), Value::from(seconds));
        }
    }
    value.to_string()
}

fn parse_duration(value: &str) -> Option<u64> {
    let mut parts = value.trim().split(':').rev();
    let seconds = parts.next()?.parse::<u64>().ok()?;
    let minutes = parts
        .next()
        .map(str::parse::<u64>)
        .transpose()
        .ok()?
        .unwrap_or(0);
    let hours = parts
        .next()
        .map(str::parse::<u64>)
        .transpose()
        .ok()?
        .unwrap_or(0);
    if parts.next().is_some()
        || seconds >= 60 && value.contains(':')
        || minutes >= 60 && value.matches(':').count() > 1
    {
        return None;
    }
    Some(
        hours
            .saturating_mul(3600)
            .saturating_add(minutes.saturating_mul(60))
            .saturating_add(seconds),
    )
}


/// Normalize a batch of metadata objects in one FFI call, preserving unknown provider fields.
#[uniffi::export]
pub fn normalize_metadata_batch(input: String) -> String {
    let mut items: Vec<Value> = match serde_json::from_str(&input) {
        Ok(Value::Array(items)) => items,
        Ok(_) => return json_error("expected_array"),
        Err(_) => return json_error("invalid_json"),
    };
    for value in &mut items {
        if value.as_object().is_none() {
            continue;
        }
        normalized_string_fields(value);
        if let Some(object) = value.as_object_mut() {
            for key in ["videoId", "video_id", "id"] {
                if let Some(Value::String(id)) = object.get_mut(key) {
                    *id = id.trim().to_owned();
                }
            }
            if !object.contains_key("durationSeconds") {
                if let Some(seconds) = object
                    .get("duration")
                    .and_then(Value::as_str)
                    .and_then(parse_duration)
                {
                    object.insert("durationSeconds".to_owned(), Value::from(seconds));
                }
            }
        }
    }
    Value::Array(items).to_string()
}

/// Deduplicate playlist/collection batches by stable media ID, preserving first occurrence.
#[uniffi::export]
pub fn normalize_playlist_batch(input: String) -> String {
    let parsed: Value = match serde_json::from_str(&input) {
        Ok(value) => value,
        Err(_) => return json_error("invalid_json"),
    };
    let items = match parsed.as_array() {
        Some(items) => items.clone(),
        None => return json_error("expected_array"),
    };
    let mut items = deduplicate(items);
    items.iter_mut().for_each(normalized_string_fields);
    Value::Array(items).to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn search_results_are_normalized_and_deduplicated() {
        let output = normalize_search_results(
            r#"[{"videoId":"a","title":"  Song   Name "},{"videoId":"a","title":"duplicate"},{"videoId":"b","title":"Other"}]"#.to_owned(),
        );
        let value: Value = serde_json::from_str(&output).unwrap();
        assert_eq!(value.as_array().unwrap().len(), 2);
        assert_eq!(value[0]["title"], "Song Name");
    }

    #[test]
    fn search_filter_is_stable_and_limits_results() {
        let output = filter_sort_search_results(
            r#"[{"title":"Other"},{"title":"Song B"},{"title":"Song A"}]"#.to_owned(),
            "song".to_owned(),
            1,
        );
        let value: Value = serde_json::from_str(&output).unwrap();
        assert_eq!(value.as_array().unwrap().len(), 1);
        assert_eq!(value[0]["title"], "Song B");
    }

    #[test]
    fn metadata_normalizes_duration_and_preserves_unknown_fields() {
        let output = normalize_metadata_json(
            r#"{"title":"  My   Song ","duration":"3:25","providerExtra":true}"#.to_owned(),
        );
        let value: Value = serde_json::from_str(&output).unwrap();
        assert_eq!(value["title"], "My Song");
        assert_eq!(value["durationSeconds"], 205);
        assert_eq!(value["providerExtra"], true);
    }


    #[test]
    fn metadata_batch_normalizes_multiple_items_in_one_pass() {
        let output = normalize_metadata_batch(
            r#"[{"videoId":" a ","title":"  One   Song ","duration":"3:25"},{"videoId":"b","title":"Two"}]"#.to_owned(),
        );
        let value: Value = serde_json::from_str(&output).unwrap();
        assert_eq!(value[0]["videoId"], "a");
        assert_eq!(value[0]["title"], "One Song");
        assert_eq!(value[0]["durationSeconds"], 205);
        assert_eq!(value[1]["title"], "Two");
    }

    #[test]
    fn playlist_batches_keep_first_duplicate() {
        let output = normalize_playlist_batch(
            r#"[{"videoId":"x","title":" First "},{"videoId":"x","title":"Second"}]"#.to_owned(),
        );
        let value: Value = serde_json::from_str(&output).unwrap();
        assert_eq!(value.as_array().unwrap().len(), 1);
        assert_eq!(value[0]["title"], "First");
    }
}

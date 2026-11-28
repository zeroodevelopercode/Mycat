use serde_json::Value;
use std::collections::BTreeMap;
use std::sync::OnceLock;

pub const DEFAULT_LOCALE: &str = "en-US";
pub const SHIPPED_LOCALES: [&str; 1] = ["en-US"];
const RAW_EN_US: &str = include_str!("../../locales/en-US.json");

struct Catalogs {
    english: BTreeMap<String, String>,
}

fn flatten_json(prefix: &str, val: &Value, out: &mut BTreeMap<String, String>) {
    match val {
        Value::Object(map) => {
            for (key, value) in map {
                if key == "_version" { continue; }
                let next = if prefix.is_empty() { key.clone() } else { format!("{prefix}.{key}") };
                flatten_json(&next, value, out);
            }
        }
        Value::String(value) => { out.insert(prefix.to_string(), value.clone()); }
        _ => {}
    }
}

fn catalogs() -> &'static Catalogs {
    static INSTANCE: OnceLock<Catalogs> = OnceLock::new();
    INSTANCE.get_or_init(|| {
        let value: Value = serde_json::from_str(RAW_EN_US).expect("English locale JSON must be valid");
        let mut english = BTreeMap::new();
        flatten_json("", &value, &mut english);
        Catalogs { english }
    })
}

pub fn resolve_locale_tag(_raw: &str) -> &'static str { DEFAULT_LOCALE }

pub fn detect_system_locale() -> &'static str { DEFAULT_LOCALE }

pub fn normalize_language_setting(_raw: &str) -> String { DEFAULT_LOCALE.to_string() }

pub fn effective_locale(_setting: &str) -> &'static str { DEFAULT_LOCALE }

pub fn t(_locale: &str, key: &str) -> String {
    catalogs().english.get(key).cloned().unwrap_or_else(|| key.to_string())
}

pub fn tf(locale: &str, key: &str, vars: &[(&str, String)]) -> String {
    let mut text = t(locale, key);
    for (name, value) in vars {
        text = text.replace(&format!("{{{name}}}"), value);
    }
    text
}

pub fn platform_click_through_key() -> &'static str {
    if cfg!(target_os = "macos") { "tray.click_through_macos" } else { "tray.click_through_windows" }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn every_locale_resolves_to_english() {
        for locale in ["zh-CN", "zh-TW", "ja-JP", "ko-KR", "de-DE", "en-GB"] {
            assert_eq!(resolve_locale_tag(locale), "en-US");
            assert_eq!(normalize_language_setting(locale), "en-US");
            assert_eq!(effective_locale(locale), "en-US");
        }
    }

    #[test]
    fn english_catalog_is_available() {
        let cats = catalogs();
        assert!(cats.english.len() >= 80, "expected full English desktop catalog");
        assert_eq!(t("en-US", "menu.lang_short"), "Language");
    }
}

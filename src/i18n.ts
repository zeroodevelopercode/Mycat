import enUS from '../locales/en-US.json';

export type ShippedLocale = 'en-US';
export type LanguageSetting = 'auto' | ShippedLocale;

export const SHIPPED_LOCALES: readonly ShippedLocale[] = ['en-US'];

const FLAT_CATALOG: Record<string, string> = {};
function flatten(prefix: string, obj: Record<string, unknown>): void {
  for (const [key, value] of Object.entries(obj)) {
    if (key === '_version') continue;
    const next = prefix ? `${prefix}.${key}` : key;
    if (typeof value === 'string') FLAT_CATALOG[next] = value;
    else if (value && typeof value === 'object' && !Array.isArray(value)) {
      flatten(next, value as Record<string, unknown>);
    }
  }
}
flatten('', enUS as Record<string, unknown>);

export function resolveLocaleTag(_raw?: string | null): ShippedLocale {
  return 'en-US';
}

export function detectBrowserLocale(): ShippedLocale {
  return 'en-US';
}

export function normalizeLanguageSetting(_raw?: string | null): LanguageSetting {
  return 'en-US';
}

let activeLocale: ShippedLocale = 'en-US';

export function isMacPlatform(): boolean {
  return typeof navigator !== 'undefined' && /Mac/i.test(navigator.platform || navigator.userAgent);
}

export function isWindowsPlatform(): boolean {
  return typeof navigator !== 'undefined' && /Win/i.test(navigator.platform || navigator.userAgent);
}

export function setActiveLocale(_setting?: string | null, _backendResolved?: string | null): ShippedLocale {
  activeLocale = 'en-US';
  if (typeof document !== 'undefined') document.documentElement.lang = activeLocale;
  return activeLocale;
}

export function getActiveLocale(): ShippedLocale {
  return activeLocale;
}

export function t(key: string, vars?: Record<string, string | number>): string {
  const raw = FLAT_CATALOG[key] ?? key;
  if (!vars) return raw;
  let out = raw;
  for (const [name, value] of Object.entries(vars)) {
    out = out.replace(new RegExp(`\\\\{${name}\\\\}`, 'g'), String(value));
  }
  return out;
}

export function localizeBreedName(id: string, fallbackName: string, builtin?: boolean): string {
  if (builtin !== false) return FLAT_CATALOG[`breeds.${id}`] ?? fallbackName;
  return fallbackName;
}

export function applyDomTranslations(root: Document | HTMLElement = document): void {
  const isMac = isMacPlatform();
  const resolveKey = (rawKey: string) =>
    rawKey === 'menu.toggle_lock'
      ? isMac
        ? 'menu.toggle_lock_macos'
        : 'menu.toggle_lock_windows'
      : rawKey;

  root.querySelectorAll<HTMLElement>('[data-i18n]').forEach((el) => {
    const rawKey = el.dataset.i18n;
    if (rawKey) el.textContent = t(resolveKey(rawKey));
  });
  root.querySelectorAll<HTMLElement>('[data-i18n-title]').forEach((el) => {
    const rawKey = el.dataset.i18nTitle;
    if (rawKey) el.title = t(resolveKey(rawKey));
  });
}

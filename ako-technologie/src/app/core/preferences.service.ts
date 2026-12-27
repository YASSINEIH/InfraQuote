import { Injectable, computed, effect, signal } from '@angular/core';
import { Language } from './devis.models';
import { TEXT, TextKey } from './i18n';

type Theme = 'light' | 'dark';

function save(key: string, value: string): void {
  try {
    localStorage.setItem(key, value);
  } catch {
    // Storage can be blocked; the choice then lasts for this visit only.
  }
}

/** Language and theme. The initial values are applied before first paint by public/boot.js. */
@Injectable({ providedIn: 'root' })
export class Preferences {
  private readonly root = document.documentElement;
  readonly lang = signal<Language>(this.root.lang === 'ar' ? 'ar' : 'fr');
  readonly theme = signal<Theme>(this.root.dataset['theme'] === 'dark' ? 'dark' : 'light');
  private readonly number = computed(
    () => new Intl.NumberFormat(this.lang() === 'ar' ? 'ar-MA' : 'fr-FR', { maximumFractionDigits: 2 }),
  );

  constructor() {
    effect(() => {
      this.root.lang = this.lang();
      this.root.dir = this.lang() === 'ar' ? 'rtl' : 'ltr';
      this.root.dataset['theme'] = this.theme();
      document.title = this.t('title');
    });
  }

  t(key: string): string {
    const entry = TEXT[key as TextKey];
    return entry ? entry[this.lang() === 'ar' ? 1 : 0] : key;
  }

  format(value: number): string {
    return this.number().format(value);
  }

  toggleLang(): void {
    this.lang.update((l) => (l === 'fr' ? 'ar' : 'fr'));
    save('ako_lang', this.lang());
  }

  toggleTheme(): void {
    this.theme.update((t) => (t === 'light' ? 'dark' : 'light'));
    save('ako_theme', this.theme());
  }
}
